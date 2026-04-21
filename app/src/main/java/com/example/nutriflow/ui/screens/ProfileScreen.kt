package com.example.nutriflow.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.nutriflow.data.model.User
import com.example.nutriflow.ui.theme.*
import com.yalantis.ucrop.UCrop
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

@Composable
fun ProfileScreen(
    user: User?,
    onUpdateProfile: (String?, String?) -> Unit,
    onNavigateToPreferences: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onNavigateToNutritionReport: () -> Unit,
    onNavigateToCookingHistory: () -> Unit,
    onNavigateToFamilyMembers: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onLogout: () -> Unit,
    inventoryCount: Int = 0,
    monthlyRecipeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    
    var showEditDialog by remember { mutableStateOf(false) }
    var nicknameText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    
    // UCrop result launcher
    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val resultUri = UCrop.getOutput(result.data ?: return@rememberLauncherForActivityResult)
            resultUri?.let { uri ->
                val filePath = getFilePathFromUri(context, uri)
                onUpdateProfile(null, filePath)
            }
        }
    }
    
    // Photo picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let {
                selectedImageUri = it
                // Launch UCrop
                val destinationUri = Uri.fromFile(
                    File(context.cacheDir, "cropped_avatar_${System.currentTimeMillis()}.jpg")
                )
                
                val uCropIntent = UCrop.of(it, destinationUri)
                    .withAspectRatio(1f, 1f)
                    .withMaxResultSize(512, 512)
                    .withOptions(UCrop.Options().apply {
                        setCircleDimmedLayer(true)
                        setShowCropGrid(false)
                        setShowCropFrame(true)
                        setToolbarTitle("裁剪头像")
                        setToolbarColor(0xFF1A1D1E.toInt())
                        setStatusBarColor(0xFF1A1D1E.toInt())
                        setActiveControlsWidgetColor(0xFF8BC34A.toInt())
                        setToolbarWidgetColor(0xFFFFFFFF.toInt())
                    })
                    .getIntent(context)
                
                cropLauncher.launch(uCropIntent)
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(bottom = 100.dp)
    ) {
        // Profile header
        ProfileHeader(
            user = user,
            onAvatarClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onEditNicknameClick = {
                nicknameText = user?.nickname ?: ""
                showEditDialog = true
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Quick stats
        QuickStatsRow(
            inventoryCount = inventoryCount,
            monthlyRecipeCount = monthlyRecipeCount
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Menu sections
        MenuSection(
            title = "个人设置",
            items = listOf(
                MenuItem(Icons.Outlined.Tune, "膳食偏好", "口味与健康模式", onNavigateToPreferences),
                MenuItem(Icons.Outlined.FamilyRestroom, "家庭成员", "管理家庭账户", onNavigateToFamilyMembers),
                MenuItem(Icons.Outlined.Notifications, "通知设置", "提醒与推送", onNavigateToNotifications)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        MenuSection(
            title = "数据与成就",
            items = listOf(
                MenuItem(Icons.Outlined.EmojiEvents, "我的成就", "查看环保里程碑", onNavigateToAchievements),
                MenuItem(Icons.Outlined.Analytics, "营养报告", "家庭营养分析", onNavigateToNutritionReport),
                MenuItem(Icons.Outlined.History, "使用历史", "食材与菜谱记录", onNavigateToCookingHistory)
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        MenuSection(
            title = "更多",
            items = listOf(
                MenuItem(Icons.Outlined.HelpOutline, "帮助与反馈", "", {}),
                MenuItem(Icons.Outlined.Info, "关于 NutriFlow", "版本 1.0.0", {}),
                MenuItem(Icons.Outlined.Logout, "退出登录", "", onLogout, isDestructive = true)
            )
        )
    }
    
    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("修改昵称") },
            text = {
                OutlinedTextField(
                    value = nicknameText,
                    onValueChange = { nicknameText = it },
                    label = { Text("新昵称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfile(nicknameText, null)
                    showEditDialog = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun ProfileHeader(
    user: User?,
    onAvatarClick: () -> Unit,
    onEditNicknameClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.2f))
                .clickable { onAvatarClick() },
            contentAlignment = Alignment.Center
        ) {
            if (!user?.avatarUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = user?.avatarUrl,
                    contentDescription = "用户头像",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = Primary
                )
            }
            
            // Camera overlay icon
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(24.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = user?.nickname?.takeIf { it.isNotBlank() } ?: user?.username ?: "主厨用户",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onEditNicknameClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "修改昵称",
                    modifier = Modifier.size(20.dp),
                    tint = TextSecondary
                )
            }
        }

        Text(
            text = "膳流 · 智控会员",
            style = MaterialTheme.typography.bodySmall,
            color = Primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun QuickStatsRow(
    inventoryCount: Int = 0,
    monthlyRecipeCount: Int = 0
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickStatCard(
            value = inventoryCount.toString(),
            label = "库存食材",
            icon = Icons.Outlined.Inventory2,
            modifier = Modifier.weight(1f)
        )
        QuickStatCard(
            value = monthlyRecipeCount.toString(),
            label = "本月菜谱",
            icon = Icons.Outlined.MenuBook,
            modifier = Modifier.weight(1f)
        )
        QuickStatCard(
            value = "4.2kg",
            label = "减少浪费",
            icon = Icons.Outlined.Eco,
            modifier = Modifier.weight(1f),
            isHighlighted = true
        )
    }
}

@Composable
private fun QuickStatCard(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) Primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isHighlighted) Primary else TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) Primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

data class MenuItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit,
    val isDestructive: Boolean = false
)

@Composable
private fun MenuSection(
    title: String,
    items: List<MenuItem>
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    MenuItemRow(item = item)
                    if (index < items.lastIndex) {
                        Divider(
                            modifier = Modifier.padding(start = 56.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuItemRow(item: MenuItem) {
    Surface(
        onClick = item.onClick,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = if (item.isDestructive) StatusRed else TextSecondary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (item.isDestructive) StatusRed else MaterialTheme.colorScheme.onSurface
                )
                if (item.subtitle.isNotEmpty()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary.copy(alpha = 0.5f)
            )
        }
    }
}

/**
 * 辅助函数：将 Uri 转换为本地文件路径
 */
private fun getFilePathFromUri(context: android.content.Context, uri: Uri): String? {
    return try {
        val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
        val file = File(context.cacheDir, "temp_avatar_${System.currentTimeMillis()}.jpg")
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    NutriFlowTheme {
        ProfileScreen(
            user = null,
            onUpdateProfile = { _, _ -> },
            onNavigateToPreferences = {},
            onNavigateToAchievements = {},
            onNavigateToNutritionReport = {},
            onNavigateToCookingHistory = {},
            onNavigateToFamilyMembers = {},
            onLogout = {},
            inventoryCount = 32,
            monthlyRecipeCount = 12
        )
    }
}
