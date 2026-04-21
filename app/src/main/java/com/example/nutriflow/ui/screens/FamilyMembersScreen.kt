package com.example.nutriflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.nutriflow.ui.theme.*

data class FamilyMember(
    val id: String,
    val name: String,
    val avatarUrl: String = "",
    val isCurrentUser: Boolean = false
)

data class PermissionItem(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val isEnabled: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyMembersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    
    // Sample family members data
    val familyMembers = remember {
        listOf(
            FamilyMember("1", "爸爸", "https://lh3.googleusercontent.com/aida-public/AB6AXuBEnrpfpDFUDnp4B8Qeog0jkbgXuMZ9Rf9eyJ2yjzn6ZgD4iQH2xChpg8k2SGQwH9hMU9O_RF70s7xW3db8d6b4Y4zP2m6Mq0xSTfMiQGzasGp2AicJGMq-QW1ExGsJt8hfNeXXET4V44DrntSL7AR0ZP1nzPmP_UQVGvXY8DEoJs_-2rKqHx4wmaPlfP7kXYHdNrOUrT8652aiCcbP-uMR0ca7L8rPD5jtY2N2UqVO6spvgJULl-nkaEE37ZAI1CM7fs9Iuvg5IWKm"),
            FamilyMember("2", "妈妈", "https://lh3.googleusercontent.com/aida-public/AB6AXuDerSoqIKH7oRJMX-uEBJvvGBuirxw2arOJ_9PkHs-S98l3PJlTpyok0ZwKxbDoyn8To44Z5JHPFr3FZgOdwSdChk80kue5XXZlF0jlcG0hwuld6Y6xLrP0d3ryFCiCAdQqYWSg8qLvvNMoOzvq8XSHBJo_fSIx4oI7Yq2KXve1FoYW9-K3pVr3xp36ghLn_KrA5XfH3Snikqggwl9WpkskLKq24aN5Jv898vvM7M-6FAF54nGE_R308YKayKF7maz5X4tPB4MUuwC5"),
            FamilyMember("3", "我", "https://lh3.googleusercontent.com/aida-public/AB6AXuBmW76YPidPbP0Fbr-_Zfu8J5Qk3k3m-rlhdjjEEFUW-7cGvixwDIuTkUCTcR5wjIaA6KWL9XvzhPglIANG4Cx1GyWIYNcJQZsZJZ95HlNiXrFiZ1UngdypAhUFraU4_GaMmBUrpd1tA8xZ1xVKJUvMoVGoqiFXSH5Ijhx0j0Qq38NG_KuycbqIwP3dPXBcY-1tCDZPUCLTTxkSCBXI0UAuLrg3F3UteUUgxAbv_Vy6UPM0-zJuPnqWi5Ahb_EVpKaGiEjPeahs4HTx", isCurrentUser = true)
        )
    }
    
    // Permission states
    var shareInventory by remember { mutableStateOf(true) }
    var manageList by remember { mutableStateOf(true) }
    var expiryReminder by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "家庭成员",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBackIosNew, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            // Section 1: My Family
            Text(
                text = "我的家庭",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Family member avatars
                    familyMembers.forEach { member ->
                        FamilyMemberAvatar(member = member)
                    }
                    
                    // Invite button
                    InviteButton()
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Section 2: Permissions
            Text(
                text = "权限设置",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column {
                    PermissionToggleItem(
                        icon = Icons.Outlined.Inventory2,
                        title = "共享库存查看",
                        subtitle = "允许成员查看冰箱剩余",
                        isEnabled = shareInventory,
                        onToggle = { shareInventory = it }
                    )
                    
                    Divider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    
                    PermissionToggleItem(
                        icon = Icons.Outlined.Checklist,
                        title = "共同管理清单",
                        subtitle = "允许成员添加或删除物品",
                        isEnabled = manageList,
                        onToggle = { manageList = it }
                    )
                    
                    Divider(
                        modifier = Modifier.padding(start = 72.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                    
                    PermissionToggleItem(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "临期提醒",
                        subtitle = "同步接收食物过期通知",
                        isEnabled = expiryReminder,
                        onToggle = { expiryReminder = it }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Helper text
            Text(
                text = "只有家庭管理员可以修改上述权限设置。\n新加入的成员将默认拥有\"查看\"权限。",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun FamilyMemberAvatar(member: FamilyMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .then(
                    if (member.isCurrentUser) {
                        Modifier.border(
                            width = 2.dp,
                            color = Primary,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            if (member.avatarUrl.isNotEmpty()) {
                AsyncImage(
                    model = member.avatarUrl,
                    contentDescription = member.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = Primary
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = member.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (member.isCurrentUser) FontWeight.Bold else FontWeight.Medium,
            color = if (member.isCurrentUser) Primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun InviteButton() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .border(
                    width = 2.dp,
                    color = Primary.copy(alpha = 0.4f),
                    shape = CircleShape
                )
                .clip(CircleShape)
                .background(Primary.copy(alpha = 0.05f))
                .clickable { /* TODO: Show invite dialog */ },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "邀请成员",
                modifier = Modifier.size(32.dp),
                tint = Primary
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "邀请",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
    }
}

@Composable
private fun PermissionToggleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = Primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(20.dp)
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        
        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Primary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun FamilyMembersScreenPreview() {
    NutriFlowTheme {
        FamilyMembersScreen(onNavigateBack = {})
    }
}
