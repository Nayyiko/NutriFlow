package com.example.nutriflow.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nutriflow.navigation.Screen
import com.example.nutriflow.ui.viewmodel.ChatMessage
import com.example.nutriflow.ui.viewmodel.CozeChatViewModel
import com.example.nutriflow.data.network.AppAction

@Composable
fun CozeChatDialog(
    onDismiss: () -> Unit,
    navController: androidx.navigation.NavHostController,
    viewModel: CozeChatViewModel = viewModel()
) {
    val context = LocalContext.current

    // Listen for actions
    LaunchedEffect(viewModel) {
        viewModel.actionEvents.collect { appAction ->
            when (appAction.action) {
                "open_recipe" -> {
                    // Navigate to Recipe Detail with the temporary ID
                    // The appAction.params should contain "recipe_id"
                    val recipeId = appAction.params?.get("recipe_id") as? String
                    if (!recipeId.isNullOrBlank()) {
                         navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                    }
                }
                "open_ar" -> {
                    Toast.makeText(context, "正在开启AR烹饪模式", Toast.LENGTH_SHORT).show()
                    onDismiss()
                    // Assuming a route for AR, or just navigate to Recipes for now as placeholder
                    // In real app: navController.navigate("ar_cooking/${appAction.params?.get("recipe_id")}")
                    navController.navigate(Screen.Recipes.route)
                }
                "add_to_cart" -> {
                    Toast.makeText(context, "已添加到购物车", Toast.LENGTH_SHORT).show()
                    // params: items
                }
                else -> {
                    Toast.makeText(context, "未知指令: ${appAction.action}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false) // Full screen like
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(16.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                ChatHeader(onDismiss)

                // Messages
                val messages by viewModel.messages.collectAsState()
                val listState = rememberLazyListState()

                // Auto scroll to bottom
                LaunchedEffect(messages.size) {
                    if (messages.isNotEmpty()) {
                        listState.animateScrollToItem(messages.size - 1)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            ChatBubble(
                                message = message,
                                onActionClick = { action ->
                                    viewModel.performAction(action)
                                }
                            )
                        }
                    }
                }

                // Input Area
                val isLoading by viewModel.isLoading.collectAsState()
                ChatInputArea(
                    onSend = { viewModel.sendMessage(it) },
                    isLoading = isLoading
                )
            }
        }
    }
}

@Composable
fun ChatHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = com.example.nutriflow.ui.theme.Primary
            )
            Spacer(modifier = Modifier.widthIn(8.dp))
            Text(
                text = "NutriCopilot",
                style = MaterialTheme.typography.titleMedium,
                color = com.example.nutriflow.ui.theme.Primary,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = com.example.nutriflow.ui.theme.Primary
            )
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    onActionClick: (AppAction) -> Unit
) {
    val isUser = message.isUser
    val contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    val containerColor = if (isUser)
        MaterialTheme.colorScheme.primaryContainer
    else
        MaterialTheme.colorScheme.secondaryContainer

    val textColor = if (isUser)
        MaterialTheme.colorScheme.onPrimaryContainer
    else
        MaterialTheme.colorScheme.onSecondaryContainer

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Column(
            horizontalAlignment = horizontalAlignment
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = containerColor),
                shape = if (isUser)
                    RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                else
                    RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Text(
                    text = message.text,
                    modifier = Modifier.padding(12.dp),
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Render Action Button if present
            if (!isUser && message.action != null && message.action.action == "add_to_cart") {
                Spacer(modifier = Modifier.height(6.dp))
                val items = message.action.params?.get("items")
                val itemsText = when (items) {
                    is List<*> -> items.joinToString("，")
                    is String -> items
                    else -> "物品"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, com.example.nutriflow.ui.theme.Primary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = com.example.nutriflow.ui.theme.Primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "智能补货建议",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = com.example.nutriflow.ui.theme.Primary
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = itemsText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { onActionClick(message.action) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = com.example.nutriflow.ui.theme.Primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "一键加入购物清单")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatInputArea(
    onSend: (String) -> Unit,
    isLoading: Boolean
) {
    var text by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("输入您的问题...") },
            modifier = Modifier.weight(1f),
            maxLines = 3,
            singleLine = false,
            shape = RoundedCornerShape(24.dp)
        )

        Spacer(modifier = Modifier.widthIn(8.dp))

        Box(
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                IconButton(
                    onClick = {
                        if (text.isNotBlank()) {
                            onSend(text)
                            text = ""
                            keyboardController?.hide()
                        }
                    },
                    enabled = text.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
