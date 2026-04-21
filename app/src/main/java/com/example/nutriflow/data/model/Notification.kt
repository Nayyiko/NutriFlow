package com.example.nutriflow.data.model

import java.util.Date

/**
 * 通知数据模型
 */
data class Notification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val timestamp: Date,
    val isRead: Boolean = false,
    val relatedItemId: String? = null, // 关联的食材或食谱ID
    val actionType: NotificationActionType? = null
)

enum class NotificationType {
    EXPIRY_WARNING,        // 食材即将过期
    EXPIRY_URGENT,         // 食材紧急过期
    RECIPE_SUGGESTION,     // 食谱推荐
    ACHIEVEMENT_UNLOCKED,  // 成就解锁
    WASTE_REDUCTION_TIP,   // 减少浪费提示
    SYSTEM                 // 系统通知
}

enum class NotificationActionType {
    VIEW_ITEM,            // 查看食材
    VIEW_RECIPE,          // 查看食谱
    VIEW_ACHIEVEMENT,     // 查看成就
    NONE                  // 无操作
}

/**
 * 生成通知示例数据
 */
object NotificationSamples {
    fun getSampleNotifications(): List<Notification> {
        val now = Date()
        return listOf(
            Notification(
                id = "1",
                type = NotificationType.EXPIRY_URGENT,
                title = "紧急提醒",
                message = "您的鲜牛奶将在今天过期，请尽快使用！",
                timestamp = Date(now.time - 1000 * 60 * 30), // 30分钟前
                isRead = false,
                relatedItemId = "milk_001",
                actionType = NotificationActionType.VIEW_ITEM
            ),
            Notification(
                id = "2",
                type = NotificationType.RECIPE_SUGGESTION,
                title = "AI 食谱推荐",
                message = "基于您即将过期的食材，为您推荐\"奶油菠菜意面\"",
                timestamp = Date(now.time - 1000 * 60 * 60 * 2), // 2小时前
                isRead = false,
                relatedItemId = "recipe_001",
                actionType = NotificationActionType.VIEW_RECIPE
            ),
            Notification(
                id = "3",
                type = NotificationType.EXPIRY_WARNING,
                title = "食材提醒",
                message = "菠菜将在2天后过期",
                timestamp = Date(now.time - 1000 * 60 * 60 * 5), // 5小时前
                isRead = true,
                relatedItemId = "spinach_001",
                actionType = NotificationActionType.VIEW_ITEM
            ),
            Notification(
                id = "4",
                type = NotificationType.ACHIEVEMENT_UNLOCKED,
                title = "🎉 成就解锁",
                message = "恭喜！您已连续7天零浪费，获得\"环保达人\"徽章",
                timestamp = Date(now.time - 1000 * 60 * 60 * 24), // 1天前
                isRead = true,
                actionType = NotificationActionType.VIEW_ACHIEVEMENT
            ),
            Notification(
                id = "5",
                type = NotificationType.WASTE_REDUCTION_TIP,
                title = "节约小贴士",
                message = "本周您成功减少了1.2kg食物浪费，节省约¥24.5",
                timestamp = Date(now.time - 1000 * 60 * 60 * 48), // 2天前
                isRead = true,
                actionType = NotificationActionType.NONE
            )
        )
    }
}
