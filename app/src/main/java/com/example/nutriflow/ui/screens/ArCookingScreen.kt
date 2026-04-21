package com.example.nutriflow.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nutriflow.data.model.CookingStep
import com.example.nutriflow.data.model.Recipe
import com.example.nutriflow.ui.components.CameraPreview
import com.example.nutriflow.ui.theme.*
import com.example.nutriflow.ui.viewmodel.RecipeViewModel
import kotlinx.coroutines.delay

@Composable
fun ArCookingScreen(
    recipeId: String,
    userId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(recipeId) {
        viewModel.loadRecipe(recipeId)
    }

    when (val state = uiState) {
        is RecipeViewModel.RecipeUiState.Idle,
        is RecipeViewModel.RecipeUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Primary)
            }
        }
        is RecipeViewModel.RecipeUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = "加载失败: ${state.message}", color = Color.White)
            }
        }
        is RecipeViewModel.RecipeUiState.Success -> {
            ArCookingContent(
                recipe = state.recipe,
                onNavigateBack = onNavigateBack,
                onComplete = {
                    viewModel.addToHistory(state.recipe, userId)
                },
                modifier = modifier
            )
        }
        is RecipeViewModel.RecipeUiState.PublishSuccess -> {
            // This state shouldn't be reached in this screen, but we need it for exhaustiveness
        }
    }
}

@Composable
fun ArCookingContent(
    recipe: Recipe,
    onNavigateBack: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cookingSteps = recipe.steps.ifEmpty {
        listOf(CookingStep(1, "暂无详细步骤，请自由发挥", "", 30))
    }

    var currentStepIndex by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(cookingSteps[0].duration) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showTimerFinishedDialog by remember { mutableStateOf(false) }

    val currentStep = cookingSteps[currentStepIndex]
    val totalSteps = cookingSteps.size
    val progress = ((currentStepIndex + 1).toFloat() / totalSteps) * 100

    // Reset timer when step changes
    LaunchedEffect(currentStepIndex) {
        remainingSeconds = cookingSteps[currentStepIndex].duration
        isTimerRunning = false
    }

    // Timer effect
    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning && remainingSeconds > 0) {
            delay(1000)
            remainingSeconds--
            if (remainingSeconds == 0) {
                isTimerRunning = false
                vibrateDevice(context)
                showTimerFinishedDialog = true
            }
        }
    }

    // Timer progress for ring animation
    val timerProgress = if (currentStep.duration > 0) {
        (currentStep.duration - remainingSeconds).toFloat() / currentStep.duration
    } else 0f

    // Timer Finished Dialog
    if (showTimerFinishedDialog) {
        AlertDialog(
            onDismissRequest = { showTimerFinishedDialog = false },
            title = { Text("计时结束", fontWeight = FontWeight.Bold) },
            text = { Text("当前步骤的烹饪时间已到，需要再加点时间吗？") },
            confirmButton = {
                TextButton(onClick = { 
                    remainingSeconds += 30
                    isTimerRunning = true
                    showTimerFinishedDialog = false 
                }) {
                    Text("再加30秒", color = Primary)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { 
                        remainingSeconds += 300
                        isTimerRunning = true
                        showTimerFinishedDialog = false 
                    }) {
                        Text("再加5分钟", color = Primary)
                    }
                    TextButton(onClick = { showTimerFinishedDialog = false }) {
                        Text("知道了", color = Color.White.copy(alpha = 0.6f))
                    }
                }
            },
            containerColor = Color(0xFF1E3A28),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.8f)
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { /* Prevent dismiss */ },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text("太棒了！", color = Color.Black)
                }
            },
            title = { Text("烹饪完成！", fontWeight = FontWeight.Bold) },
            text = { Text("恭喜你完成了一道美味的${recipe.name}！快去享受你的成果吧。") },
            containerColor = Color(0xFF1E3A28),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.8f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent) // Make background transparent for AR
    ) {
        // AR Layer: Camera Preview
        CameraPreview(modifier = Modifier.fillMaxSize())

        // Overlay Layer
        // Dark overlay to ensure text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.3f))
        )

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Close button
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.White
                    )
                }

                // Step counter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NutriFlow 烹饪助手",
                        style = MaterialTheme.typography.labelSmall,
                        color = Primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "步骤 ${currentStepIndex + 1}/$totalSteps",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(modifier = Modifier.size(40.dp))
            }

            // Main content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Step description
                Text(
                    text = currentStep.description,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 36.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 40.dp)
                )

                // Timer ring (Clickable to start/pause)
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            if (remainingSeconds > 0) {
                                isTimerRunning = !isTimerRunning
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Animated glow effect when running
                    val infiniteTransition = rememberInfiniteTransition(label = "timerGlow")
                    val glowAlpha by infiniteTransition.animateFloat(
                        initialValue = 0.1f,
                        targetValue = if (isTimerRunning) 0.3f else 0.1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "glowAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .background(
                                color = Primary.copy(alpha = glowAlpha),
                                shape = CircleShape
                            )
                    )

                    // Timer ring canvas
                    Canvas(modifier = Modifier.size(200.dp)) {
                        val strokeWidth = 12.dp.toPx()
                        val radius = (size.minDimension - strokeWidth) / 2

                        // Background ring
                        drawCircle(
                            color = Primary.copy(alpha = 0.1f),
                            radius = radius,
                            style = Stroke(width = strokeWidth)
                        )

                        // Progress ring
                        drawArc(
                            color = Primary,
                            startAngle = -90f,
                            sweepAngle = 360f * timerProgress,
                            useCenter = false,
                            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    // Timer text
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format("%02d", remainingSeconds),
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Default
                        )
                        Text(
                            text = if (isTimerRunning) "进行中..." else if (remainingSeconds == 0) "已完成" else "点击开始",
                            style = MaterialTheme.typography.labelMedium,
                            color = Primary,
                            letterSpacing = 2.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                // Minutes and seconds display
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TimeDisplayBox(
                        value = String.format("%02d", remainingSeconds / 60),
                        label = "分",
                        isActive = remainingSeconds >= 60
                    )
                    TimeDisplayBox(
                        value = String.format("%02d", remainingSeconds % 60),
                        label = "秒",
                        isActive = true
                    )
                }
            }

            // Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
                    .navigationBarsPadding()
            ) {
                // Progress bar section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "总体进度",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "${progress.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(3.dp)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress / 100f)
                            .background(
                                color = Primary,
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Previous button
                    Button(
                        onClick = {
                            if (currentStepIndex > 0) {
                                currentStepIndex--
                            }
                        },
                        enabled = currentStepIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.05f),
                            disabledContentColor = Color.White.copy(alpha = 0.3f)
                        )
                    ) {
                        Text(
                            text = "上一步",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Next button
                    Button(
                        onClick = {
                            if (currentStepIndex < totalSteps - 1) {
                                currentStepIndex++
                            } else {
                                onComplete()
                                showSuccessDialog = true
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary,
                            contentColor = Color(0xFF102216)
                        )
                    ) {
                        Text(
                            text = if (currentStepIndex < totalSteps - 1) "完成，下一步" else "完成烹饪",
                            fontWeight = FontWeight.Bold
                        )
                        if (currentStepIndex < totalSteps - 1) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeDisplayBox(
    value: String,
    label: String,
    isActive: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(80.dp)
                .height(48.dp)
                .background(
                    color = if (isActive) Primary.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (isActive) Primary else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) Primary else Color.White.copy(alpha = 0.4f),
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )
    }
}

private fun vibrateDevice(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        vibrator?.let {
            if (it.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(500)
                }
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
