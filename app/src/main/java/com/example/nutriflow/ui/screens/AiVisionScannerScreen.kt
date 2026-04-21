package com.example.nutriflow.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview as ComposePreview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nutriflow.data.model.FoodCategory
import com.example.nutriflow.data.model.FoodItem
import com.example.nutriflow.network.BaiduAiHelper
import com.example.nutriflow.network.QwenHelper
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.PantryViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

data class FoodDetection(
    val name: String,
    val confidence: Float,
    val category: String = "", // AI返回的中文分类
    val ymin: Float = 0f,
    val xmin: Float = 0f,
    val ymax: Float = 0f,
    val xmax: Float = 0f,
    // Keep these for backward compatibility during parsing
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 0f,
    val height: Float = 0f
)

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiVisionScannerScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPantry: () -> Unit,
    onNavigateToRecipeDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    pantryViewModel: PantryViewModel = viewModel()
) {
    val context = LocalContext.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    var detections by remember { mutableStateOf<List<FoodDetection>>(emptyList()) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var triggerManualCapture by remember { mutableStateOf(false) }
    var showShutterEffect by remember { mutableStateOf(false) }
    var showIngredientsDialog by remember { mutableStateOf(false) }
    var showCaptureReview by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()
    var lastAnalysisTime by remember { mutableLongStateOf(0L) }
    var sourceImageSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    
    // AI Provider toggle: true = Baidu, false = Qwen
    var useBaiduAi by remember { mutableStateOf(false) }
    val aiProviderName = remember(useBaiduAi) { if (useBaiduAi) "百度AI" else "通义千问" }
    
    // Helper function to analyze image using selected AI provider
    suspend fun analyzeImage(base64: String): List<FoodDetection> {
        return if (useBaiduAi) {
            val ingredients = BaiduAiHelper.detectIngredients(base64)
            ingredients.mapIndexed { index, (name, confidence) ->
                val x = 0.1f + (index % 3) * 0.3f
                val y = 0.2f + (index / 3) * 0.25f
                val w = 0.25f
                val h = 0.2f
                // 使用名称映射获取分类
                val category = mapFoodCategoryByName(name)
                FoodDetection(
                    name = name,
                    confidence = confidence,
                    category = category.displayName, // 使用中文名称
                    xmin = x,
                    ymin = y,
                    xmax = x + w,
                    ymax = y + h
                )
            }
        } else {
            val result = QwenHelper.detectFoodIngredients(base64)
            if (result != null) {
                try {
                    val jsonMatch = Regex("\\[.*\\]", RegexOption.DOT_MATCHES_ALL).find(result)
                    val jsonStr = jsonMatch?.value ?: result

                    val listType = object : TypeToken<List<FoodDetection>>() {}.type
                    val parsed: List<FoodDetection> = Gson().fromJson(jsonStr, listType)

                    parsed.map { det ->
                        val factor = if (det.xmin > 1.1f || det.ymin > 1.1f || det.xmax > 1.1f || det.ymax > 1.1f) 1000f else 1f

                        // 如果AI没有返回分类，使用名称作为备选
                        val category = if (det.category.isEmpty()) {
                            mapFoodCategoryByName(det.name).displayName
                        } else {
                            det.category
                        }

                        if (det.xmax > 0 || det.ymax > 0) {
                            det.copy(
                                xmin = det.xmin / factor,
                                ymin = det.ymin / factor,
                                xmax = det.xmax / factor,
                                ymax = det.ymax / factor,
                                category = category
                            )
                        } else {
                            val xf = if (det.x > 1.1f) det.x / 1000f else det.x
                            val yf = if (det.y > 1.1f) det.y / 1000f else det.y
                            val wf = if (det.width > 1.1f) det.width / 1000f else det.width
                            val hf = if (det.height > 1.1f) det.height / 1000f else det.height
                            det.copy(
                                xmin = xf,
                                ymin = yf,
                                xmax = xf + wf,
                                ymax = yf + hf,
                                category = category
                            )
                        }
                    }
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
    }
    
    // Helper for clearing capture state
    fun resetCaptureReview() {
        capturedBitmap = null
        showCaptureReview = false
        detections = emptyList()
    }

    // Add-to-inventory action used by both buttons
    fun addDetectionsToInventory() {
        if (detections.isNotEmpty()) {
            detections.forEach { detection ->
                val category = if (detection.category.isNotEmpty()) {
                    mapAiCategoryToFoodCategory(detection.category)
                } else {
                    mapFoodCategoryByName(detection.name)
                }

                pantryViewModel.addFoodItem(
                    FoodItem(
                        name = detection.name,
                        quantity = "1",
                        unit = "件",
                        category = category,
                        daysUntilExpiry = 7
                    )
                )
            }
            Toast.makeText(context, "已将 ${detections.size} 个食材加入库存", Toast.LENGTH_SHORT).show()
            resetCaptureReview()
            onNavigateToPantry()
        } else {
            Toast.makeText(context, "请先拍照识别食材", Toast.LENGTH_SHORT).show()
        }
    }

    // Gallery picker
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (bitmap != null && !isAnalyzing) {
                    isAnalyzing = true
                    Toast.makeText(context, "正在使用${aiProviderName}分析...", Toast.LENGTH_SHORT).show()

                    scope.launch {
                        try {
                            val base64 = bitmapToBase64(bitmap)
                            detections = analyzeImage(base64)
                            capturedBitmap = bitmap
                            showCaptureReview = true

                            if (detections.isNotEmpty()) {
                                Toast.makeText(context, "识别到 ${detections.size} 个食材", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "未识别到食材，请尝试其他图片", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "识别失败: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            isAnalyzing = false
                        }
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "读取图片失败: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }
    
    LaunchedEffect(showShutterEffect) {
        if (showShutterEffect) {
            delay(150)
            showShutterEffect = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        if (cameraPermissionState.status.isGranted) {
            CameraPreviewWithAnalysis(
                modifier = Modifier.fillMaxSize(),
                onImageCaptured = { bitmap ->
                    val currentTime = System.currentTimeMillis()
                    val shouldAnalyze = !showCaptureReview && (triggerManualCapture || (!isAnalyzing && currentTime - lastAnalysisTime > 8000))

                    if (shouldAnalyze && !isAnalyzing) {
                        if (triggerManualCapture) triggerManualCapture = false
                        lastAnalysisTime = currentTime
                        isAnalyzing = true
                        scope.launch {
                            try {
                                val base64 = bitmapToBase64(bitmap)
                                sourceImageSize = androidx.compose.ui.unit.IntSize(bitmap.width, bitmap.height)
                                detections = analyzeImage(base64)

                                // Only lock the preview for manual capture
                                if (showShutterEffect) {
                                    capturedBitmap = bitmap
                                    showCaptureReview = true
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            } finally {
                                isAnalyzing = false
                            }
                        }
                    }
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundDark),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.White.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "需要相机权限",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White
                    )
                    Button(
                        onClick = { cameraPermissionState.launchPermissionRequest() },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text("授予权限", color = Color.Black)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
        )

        // 动态扫描线
        val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
        val scanLineOffset by infiniteTransition.animateFloat(
            initialValue = -100f,
            targetValue = 100f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scan_line_offset"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .align(Alignment.Center)
                .offset(y = scanLineOffset.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Primary.copy(alpha = 0.4f),
                            Primary,
                            Primary.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )

        if (detections.isNotEmpty()) {
            DetectionOverlayReal(
                detections = detections,
                sourceWidth = sourceImageSize.width,
                sourceHeight = sourceImageSize.height,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showShutterEffect) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.7f))
            )
        }

        ScannerHeader(
            onNavigateBack = onNavigateBack,
            isAnalyzing = isAnalyzing,
            aiProvider = aiProviderName,
            onToggleAi = { useBaiduAi = !useBaiduAi },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        ScannerBottomControls(
            onCapture = { 
                if (!isAnalyzing) {
                    showShutterEffect = true
                    triggerManualCapture = true
                    Toast.makeText(context, "正在使用${aiProviderName}分析...", Toast.LENGTH_SHORT).show()
                }
            },
            onGallery = { galleryLauncher.launch("image/*") },
            onAddToInventory = {
                addDetectionsToInventory()
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (showCaptureReview && capturedBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f))
            ) {
                Image(
                    bitmap = capturedBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { resetCaptureReview() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("取消")
                    }

                    Button(
                        onClick = { addDetectionsToInventory() },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("确认加入", color = Color.Black)
                    }
                }
            }
        }

        if (detections.isNotEmpty()) {
            RecipeMatchPopup(
                matchCount = detections.size,
                onClick = { showIngredientsDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 240.dp)
            )
        }

        if (showIngredientsDialog) {
            IngredientsEditDialog(
                initialIngredients = detections,
                onDismiss = { showIngredientsDialog = false },
                onConfirm = { updated ->
                    detections = updated
                    showIngredientsDialog = false
                }
            )
        }
    }
}

@Composable
private fun IngredientsEditDialog(
    initialIngredients: List<FoodDetection>,
    onDismiss: () -> Unit,
    onConfirm: (List<FoodDetection>) -> Unit
) {
    var ingredients by remember { mutableStateOf(initialIngredients) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = BackgroundDarker)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "核对食材",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(ingredients) { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextField(
                                value = item.name,
                                onValueChange = { newName ->
                                    val newList = ingredients.toMutableList()
                                    newList[index] = item.copy(name = newName)
                                    ingredients = newList
                                },
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = Primary
                                ),
                                textStyle = MaterialTheme.typography.bodyLarge,
                                singleLine = true
                            )
                            
                            IconButton(onClick = {
                                val newList = ingredients.toMutableList()
                                newList.removeAt(index)
                                ingredients = newList
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "删除",
                                    tint = StatusRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                
                if (ingredients.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("未识别到食材", color = Color.White.copy(alpha = 0.5f))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Text("取消")
                    }
                    Button(
                        onClick = { onConfirm(ingredients) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text("确认", color = Color.Black)
                    }
                }
            }
        }
    }
}

/**
 * 将AI返回的中文分类映射到FoodCategory枚举
 */
private fun mapAiCategoryToFoodCategory(aiCategory: String): FoodCategory {
    return when (aiCategory) {
        "蔬菜" -> FoodCategory.VEGETABLE
        "水果" -> FoodCategory.FRUIT
        "肉蛋" -> FoodCategory.MEAT_EGG
        "海鲜" -> FoodCategory.SEAFOOD
        "乳制品" -> FoodCategory.DAIRY
        "谷物" -> FoodCategory.GRAIN
        "调料" -> FoodCategory.CONDIMENT
        "调味料" -> FoodCategory.SEASONING
        "甜品" -> FoodCategory.DESSERT
        "饮品" -> FoodCategory.BEVERAGE
        "蛋白质" -> FoodCategory.PROTEIN
        else -> {
            // 如果AI没有返回分类或返回了未知分类，使用名称作为备选方案
            FoodCategory.OTHER
        }
    }
}

/**
 * 备用分类函数：根据食材名称猜测分类（仅当AI未返回分类时使用）
 */
private fun mapFoodCategoryByName(name: String): FoodCategory {
    return when {
        name.contains("菜") || name.contains("菇") || name.contains("椒") ||
        name.contains("瓜") || name.contains("豆") || name.contains("葱") ||
        name.contains("蒜") || name.contains("姜") || name.contains("萝卜") ||
        name.contains("白菜") || name.contains("菠菜") || name.contains("芹菜") ||
        name.contains("生菜") || name.contains("芥兰") -> FoodCategory.VEGETABLE

        name.contains("肉") || name.contains("鸡") || name.contains("鸭") ||
        name.contains("鹅") || name.contains("猪") || name.contains("牛") ||
        name.contains("羊") || name.contains("腊肠") -> FoodCategory.MEAT_EGG

        name.contains("鱼") || name.contains("虾") || name.contains("蟹") ||
        name.contains("贝") || name.contains("鱿") || name.contains("参") -> FoodCategory.SEAFOOD

        name.contains("蛋") || name.contains("奶") || name.contains("乳") ||
        name.contains("酪") || name.contains("奶油") -> FoodCategory.DAIRY

        name.contains("果") && !name.contains("番茄") -> FoodCategory.FRUIT

        name.contains("米") || name.contains("面") || name.contains("粮") ||
        name.contains("麦") || name.contains("粥") -> FoodCategory.GRAIN

        name.contains("油") || name.contains("盐") || name.contains("酱") ||
        name.contains("醋") || name.contains("糖") || name.contains("香料") -> FoodCategory.CONDIMENT

        else -> FoodCategory.OTHER
    }
}

@Composable
private fun CameraPreviewWithAnalysis(
    modifier: Modifier = Modifier,
    onImageCaptured: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        },
        modifier = modifier,
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also {
                        it.setAnalyzer(executor) { imageProxy ->
                            processImage(imageProxy, onImageCaptured)
                        }
                    }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}

private fun processImage(imageProxy: ImageProxy, onImageCaptured: (Bitmap) -> Unit) {
    try {
        val bitmap = imageProxy.toBitmap()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        if (rotationDegrees != 0) {
            val matrix = Matrix()
            matrix.postRotate(rotationDegrees.toFloat())
            val rotatedBitmap = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )
            onImageCaptured(rotatedBitmap)
        } else {
            onImageCaptured(bitmap)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    } finally {
        imageProxy.close()
    }
}

private fun bitmapToBase64(bitmap: Bitmap): String {
    val maxSide = 1024
    val scale = if (bitmap.width > bitmap.height) {
        maxSide.toFloat() / bitmap.width
    } else {
        maxSide.toFloat() / bitmap.height
    }
    
    val width = (bitmap.width * scale).toInt()
    val height = (bitmap.height * scale).toInt()
    
    val resized = Bitmap.createScaledBitmap(bitmap, width, height, true)
    val outputStream = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
    val byteArray = outputStream.toByteArray()
    return Base64.encodeToString(byteArray, Base64.NO_WRAP)
}

@Composable
private fun DetectionOverlayReal(
    detections: List<FoodDetection>,
    sourceWidth: Int,
    sourceHeight: Int,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val screenWidth = this.maxWidth
        val screenHeight = this.maxHeight

        val density = LocalDensity.current
        val screenWidthPx = with(density) { screenWidth.toPx() }
        val screenHeightPx = with(density) { screenHeight.toPx() }

        // CameraX PreviewView uses "center crop" (fill max with equal scaling)
        // Calculate scale to fill the entire screen
        val scale = if (sourceWidth > 0 && sourceHeight > 0) {
            maxOf(screenWidthPx / sourceWidth, screenHeightPx / sourceHeight)
        } else {
            1f
        }

        val scaledWidth = sourceWidth * scale
        val scaledHeight = sourceHeight * scale

        // Calculate centering offset
        val offsetX = (screenWidthPx - scaledWidth) / 2f
        val offsetY = (screenHeightPx - scaledHeight) / 2f

        detections.forEach { detection ->
            // AI returns normalized coordinates (0-1), convert to pixel coordinates
            val imgLeft = detection.xmin * sourceWidth
            val imgTop = detection.ymin * sourceHeight
            val imgRight = detection.xmax * sourceWidth
            val imgBottom = detection.ymax * sourceHeight

            // Apply scale and offset
            val leftPx = imgLeft * scale + offsetX
            val topPx = imgTop * scale + offsetY
            val rightPx = imgRight * scale + offsetX
            val bottomPx = imgBottom * scale + offsetY

            val leftDp = with(density) { leftPx.toDp() }
            val topDp = with(density) { topPx.toDp() }
            val widthDp = with(density) { (rightPx - leftPx).toDp() }.coerceAtLeast(0.dp)
            val heightDp = with(density) { (bottomPx - topPx).toDp() }.coerceAtLeast(0.dp)

            if (widthDp > 0.dp && heightDp > 0.dp) {
                DetectionBox(
                    label = "${detection.name} ${(detection.confidence * 100).toInt()}%",
                    isConfirmed = detection.confidence > 0.8f,
                    modifier = Modifier
                        .offset(x = leftDp, y = topDp)
                        .size(widthDp, heightDp)
                )
            }
        }
    }
}

@Composable
private fun DetectionBox(
    label: String,
    isConfirmed: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .border(
                width = 2.dp,
                color = if (isConfirmed) Primary else Primary.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        // Corner indicators
        Box(
            modifier = Modifier
                .size(16.dp)
                .align(Alignment.TopStart)
                .offset(x = (-1).dp, y = (-1).dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White)
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }

        Box(
            modifier = Modifier
                .size(16.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 1.dp, y = 1.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.BottomCenter)
                    .background(Color.White)
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .align(Alignment.CenterEnd)
                    .background(Color.White)
            )
        }

        // Label - Using wrapContentSize and offset to avoid clipping
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = (-32).dp)
                .wrapContentSize(unbounded = true),
            shape = RoundedCornerShape(8.dp),
            color = if (isConfirmed) Primary else Primary.copy(alpha = 0.8f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    softWrap = false
                )
                if (isConfirmed) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerHeader(
    onNavigateBack: () -> Unit,
    isAnalyzing: Boolean,
    aiProvider: String,
    onToggleAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Black.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isAnalyzing) "AI 分析中..." else "AI 识别中...",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(if (isAnalyzing) StatusOrange else Primary, CircleShape)
                    )
                    Text(
                        text = aiProvider,
                        style = MaterialTheme.typography.bodySmall,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                onClick = onToggleAi,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = "切换AI",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerBottomControls(
    onCapture: () -> Unit,
    onGallery: () -> Unit,
    onAddToInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = Color.Black.copy(alpha = 0.8f)
    ) {
        Column(
            modifier = Modifier
                .padding(top = 24.dp, bottom = 32.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = onGallery,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = Color.White.copy(alpha = 0.1f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = "相册",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "相册",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color.White, CircleShape)
                        .border(4.dp, Primary.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onCapture,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    color = Color.Black.copy(alpha = 0.05f),
                                    shape = CircleShape
                                )
                                .border(2.dp, Color.Black.copy(alpha = 0.2f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "拍照",
                                modifier = Modifier.size(32.dp),
                                tint = Color.Black
                            )
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FloatingActionButton(
                        onClick = onAddToInventory,
                        containerColor = Primary,
                        contentColor = Color.Black,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "一键入库"
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "一键入库",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeMatchPopup(
    matchCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
        color = Color.White,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        color = Primary.copy(alpha = 0.2f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Kitchen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = PrimaryDark
                )
            }

            Column {
                Text(
                    text = "发现 $matchCount 种",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = "食材",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Black.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@ComposePreview(showBackground = true)
@Composable
fun AiVisionScannerScreenPreview() {
    NutriFlowTheme {
        AiVisionScannerScreen(
            onNavigateBack = {},
            onNavigateToPantry = {},
            onNavigateToRecipeDetail = {}
        )
    }
}
