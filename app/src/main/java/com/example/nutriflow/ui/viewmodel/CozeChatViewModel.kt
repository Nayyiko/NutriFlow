package com.example.nutriflow.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.network.AppAction
import com.example.nutriflow.data.network.CozeActionParser
import com.example.nutriflow.data.network.CozeChatRequest
import com.example.nutriflow.data.network.CozeClient
import com.example.nutriflow.data.repository.BmobRepository
import com.example.nutriflow.network.AppUser
import com.example.nutriflow.navigation.Screen
import cn.bmob.v3.BmobUser
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val action: AppAction? = null // Add optional action for UI buttons
)

class CozeChatViewModel : ViewModel() {
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _actionEvents = Channel<AppAction>(Channel.BUFFERED)
    val actionEvents = _actionEvents.receiveAsFlow()

    private var conversationId: String? = null

    private val bmobRepository = BmobRepository()

    init {
        // Optional: Add a welcome message
        _messages.value = listOf(
            ChatMessage(text = "您好！我是您的智能营养助手，有什么可以帮您？", isUser = false)
        )
    }

    fun sendMessage(text: String, isSystemInvisible: Boolean = false) {
        if (text.isBlank()) return

        if (!isSystemInvisible) {
            val userMessage = ChatMessage(text = text, isUser = true)
            _messages.value = _messages.value + userMessage
        }

        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Determine user ID (should be real user ID)
                val currentUser = BmobUser.getCurrentUser(AppUser::class.java)
                val userId = currentUser?.objectId ?: "anonymous"

                val request = CozeChatRequest(
                    botId = CozeClient.BOT_ID,
                    userId = userId, // Use objectId as user identifier for Coze
                    query = text,
                    conversationId = conversationId,
                    stream = false
                )

                val response = CozeClient.apiService.chat(
                    authorization = CozeClient.getAuthorizationHeader(),
                    request = request
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!

                    if (conversationId == null && body.conversationId != null) {
                        conversationId = body.conversationId
                    }

                    val newMessages = body.messages?.filter {
                        it.role == "assistant" && it.type == "answer"
                    }?.map { msg ->
                         Log.d("CozeChat", "Raw AI Message: ${msg.content}")

                         // Parsing actions from content
                         val actions = CozeActionParser.parseActions(msg.content)

                         if (actions.isNotEmpty()) {
                             Log.d("CozeChat", "Parsed Actions: ${actions.map { it.action }}")
                             // Inject a temporary system message to show user we are working
                             // This is a UI-only trick, not saved to chat history
                             _messages.value = _messages.value + ChatMessage(
                                 text = "正在调取您的营养数据...",
                                 isUser = false
                             )
                         }

                         // Clean content for display?
                         // The prompt says "Output Example: ... <<<...>>>"
                         // Maybe we want to keep it or hide it.
                         // For now, let's keep it visible BUT maybe grayed out or just normal.
                         // Or better: The prompt says "JSON directive should follow natural language".
                         // We can strip it if we want cleaner UI.
                         // Let's strip it for the user, but log it.
                         val cleanContent = CozeActionParser.removeActions(msg.content)

                         // Process actions
                         var pendingAction: AppAction? = null

                         actions.forEach { action ->
                             if (action.action == "add_to_cart") {
                                 // For shopping list, we don't execute immediately.
                                 // We attach it to the message for the UI to show a button.
                                 pendingAction = action
                             } else {
                                 // For other actions (like navigation or inventory check), execute immediately
                                 handleAction(action)
                             }
                         }

                         // Can filter out messages that are purely for triggering actions (like "I can't access data")
                         // If we found implicit actions (not regex), and the text is short, we might want to hide it.
                         // For now let's just show it, unless it's very clearly an error message we handled.
                         var shouldShowMessage = true
                         if (actions.isNotEmpty() && !msg.content.contains("<<<")) {
                             // This was likely a keyword fallback trigger.
                             // Check if it's the "I can't..." message
                             if (msg.content.contains("无法") && (msg.content.contains("获取") || msg.content.contains("查看"))) {
                                 shouldShowMessage = false
                                 Log.d("CozeChat", "Hiding error message from user flow due to auto-correction")
                             }
                         }

                         if (shouldShowMessage) {
                             ChatMessage(text = cleanContent, isUser = false, action = pendingAction)
                         } else {
                             null
                         }
                    } ?: emptyList() // The map returns List<ChatMessage?>, need to filter nulls

                    // Need to flatten/filterNotNull because our map block might return null
                    val validMessages = newMessages.filterNotNull()

                    // Track if we found any actions that we handled
                    val hasHandledActions = validMessages.isEmpty() && newMessages.isNotEmpty()

                    if (validMessages.isNotEmpty()) {
                        // Filter out empty messages if stripping actions made them empty
                        val visibleMessages = validMessages.filter { it.text.isNotBlank() }
                        if (visibleMessages.isNotEmpty()) {
                            _messages.value = _messages.value + visibleMessages
                        }
                    } else if (hasHandledActions) {
                        // We handled actions but hid the text message.
                        // Loading state will be managed by handleAction -> sendMessage loop
                    } else {
                         // Fallback checking msg
                         if (body.code != 0) {
                             _messages.value = _messages.value + ChatMessage(text = "Error: ${body.msg}", isUser = false)
                         }
                    }

                } else {
                    _messages.value = _messages.value + ChatMessage(text = "抱歉，连接出现问题 (Code: ${response.code()})", isUser = false)
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage(text = "网络错误: ${e.message}", isUser = false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun performAction(action: AppAction) {
        handleAction(action)
    }

    private fun handleAction(action: AppAction) {
        viewModelScope.launch {
            try {
                Log.d("CozeChat", "Handling action: ${action.action}")
                when (action.action) {
                    "open_recipe" -> {
                        // Handle the generated recipe navigation
                        val recipeId = action.params?.get("recipe_id") as? String
                        if (!recipeId.isNullOrBlank()) {
                            _actionEvents.send(action) // Notify UI to navigate
                        } else {
                            sendMessage("[系统错误] 食谱生成ID缺失，无法跳转。", isSystemInvisible = true)
                        }
                    }
                    "open_ar" -> {
                        // AR 相关的处理逻辑
                        // 这里我们假设 AR 需要的数据已经在 action.params 中
                        val arParams = action.params?.get("ar_data") as? String
                        if (!arParams.isNullOrBlank()) {
                            // 发送到 UI 处理 AR 逻辑
                            _actionEvents.send(action)
                        } else {
                            // 这里我们放宽限制，即使没有 ar_data 也跳转，因为食谱已经生成了
                            _actionEvents.send(action)
                        }
                    }
                    "add_to_cart" -> {
                        // Real Bmob Integration for Shopping List
                        val items = action.params?.get("items")
                        val currentUserId = BmobUser.getCurrentUser(AppUser::class.java)?.objectId

                        if (currentUserId != null) {
                            val itemsList = when (items) {
                                is List<*> -> items.map { it.toString() }
                                is String -> listOf(items)
                                else -> emptyList()
                            }

                            if (itemsList.isNotEmpty()) {
                                _isLoading.value = true
                                var successCount = 0
                                itemsList.forEach { itemName ->
                                    val item = com.example.nutriflow.data.model.ShoppingItem(
                                        name = itemName,
                                        quantity = "1", // Default to 1 unit
                                        category = "AI推荐",
                                        userId = currentUserId,
                                        isAiSuggestion = true,
                                        suggestionReason = "NutriCopilot 助手推荐"
                                    )
                                    val result = bmobRepository.addShoppingItem(item, currentUserId)
                                    if (result.isSuccess) successCount++
                                }

                                val feedback = if (successCount > 0) {
                                    "[系统回调] 已成功将 $successCount 个物品(${itemsList.joinToString()})加入到了Bmob云端购物清单。"
                                } else {
                                    "[系统回调] 添加失败，请检查网络。"
                                }
                                sendMessage(feedback, isSystemInvisible = true)
                                _isLoading.value = false

                                // Notify UI to show toast (optional now since we have button feedback, but good to keep)
                                _actionEvents.send(action)
                            }
                        } else {
                            sendMessage("[系统回调] 用户未登录，无法添加购物清单。", isSystemInvisible = true)
                        }
                    }
                    "check_inventory", "check_ingredient_status" -> {
                        // Fetch real data
                        _isLoading.value = true

                        val currentUser = BmobUser.getCurrentUser(AppUser::class.java)
                        if (currentUser == null) {
                            Log.w("CozeChat", "User not logged in")
                            // Notify AI
                            sendMessage("[系统回调] Action Failed: 用户未登录。请建议用户先去登录。", isSystemInvisible = true)
                            // Notify User visually
                            _messages.value = _messages.value + ChatMessage(
                                text = "系统提示：请先登录以使用库存查询功能。",
                                isUser = false
                            )
                            _isLoading.value = false
                            return@launch
                        }

                        Log.d("CozeChat", "Fetching inventory for user: ${currentUser.objectId}")
                        val result = bmobRepository.getFoodItems(currentUser.objectId)
                        val inventoryData = result.getOrNull()

                        val responseText = if (result.isSuccess && inventoryData != null) {
                            if (action.action == "check_inventory") {
                                val itemsList = inventoryData.joinToString(", ") { item ->
                                    val expiry = item.expiryDate?.let {
                                         SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(it)
                                    } ?: "未知日期"
                                    "${item.name}(${item.quantity}${item.unit}, 到期日:$expiry)"
                            }
                            if (itemsList.isBlank()) "当前库存为空。建议用户添加食材。" else "当前库存：$itemsList"
                        } else {
                                val ingredientName = action.params?.get("ingredient_name") as? String ?: ""
                                val foundItems = inventoryData.filter { it.name.contains(ingredientName, ignoreCase = true) }
                                if (foundItems.isNotEmpty()) {
                                    val details = foundItems.joinToString(", ") { "${it.quantity}${it.unit}" }
                                    "查询结果：$ingredientName 库存充足，现有 $details。"
                                } else {
                                    "查询结果：未找到 $ingredientName。"
                                }
                            }
                        } else {
                            val errorMsg = result.exceptionOrNull()?.message ?: "Unknown error"
                            Log.e("CozeChat", "Inventory fetch failed: $errorMsg")
                            "系统错误：无法获取库存数据 ($errorMsg)。请告知用户稍后重试。"
                        }

                        // Construct a guided prompt for the AI
                        val callbackPrompt = """
                            [系统回调数据]
                            $responseText
                            
                            (指令：以上是您请求的工具调用结果。请忽略上述格式，直接基于这些数据，以自然、亲切的NutriCopilot语气回答用户刚才的问题。如果库存中有临期食材，请重点提醒。)
                        """.trimIndent()

                        Log.d("CozeChat", "Sending callback to AI: $callbackPrompt")
                        // Send callback invisible to user
                        sendMessage(callbackPrompt, isSystemInvisible = true)
                    }
                    else -> {
                        // Forward to UI for navigation or other handling
                        _actionEvents.send(action)
                    }
                }
            } catch (e: Exception) {
                Log.e("CozeChat", "Error handling action", e)
                sendMessage("[系统错误] 执行指令失败: ${e.message}", isSystemInvisible = true)
            } finally {
                // Only reset loading if we are done with the sequence.
                // But sendMessage will set loading to true again.
                // So we can let sendMessage handle it, or just leave it.
                // However, if we don't call sendMessage (e.g. error forwarding), we should ensure loading is off?
                // Actually sendMessage sets loading=true.
            }
        }
    }
}
