package com.example.nutriflow.data.model

import com.google.gson.annotations.SerializedName
import java.util.Date

/**
 * 食材数据模型 - 对应Bmob FoodItem表
 */
data class FoodItem(
    val objectId: String = "",
    val name: String = "",
    val quantity: String = "",
    val unit: String = "",
    val category: FoodCategory = FoodCategory.OTHER,
    val expiryDate: Date? = null,
    val daysUntilExpiry: Int = 0,
    val imageUrl: String = "",
    val addedDate: Date = Date(),
    val userId: String = "",
    val location: String = "" // 存放位置
) {
    val isExpiringSoon: Boolean
        get() = daysUntilExpiry in 1..3

    val isExpired: Boolean
        get() = daysUntilExpiry <= 0

    val expiryStatus: ExpiryStatus
        get() = when {
            daysUntilExpiry <= 0 -> ExpiryStatus.EXPIRED
            daysUntilExpiry <= 1 -> ExpiryStatus.CRITICAL
            daysUntilExpiry <= 3 -> ExpiryStatus.WARNING
            else -> ExpiryStatus.FRESH
        }
}

enum class FoodCategory(val displayName: String, val icon: String) {
    @SerializedName("vegetable") VEGETABLE("蔬菜", "eco"),
    @SerializedName("meat_egg") MEAT_EGG("肉蛋", "kebab_dining"),
    @SerializedName("seafood") SEAFOOD("海鲜", "set_meal"),
    @SerializedName("dairy") DAIRY("乳制品", "egg"),
    @SerializedName("protein") PROTEIN("蛋白质", "egg_alt"),
    @SerializedName("fruit") FRUIT("水果", "nutrition"),
    @SerializedName("grain") GRAIN("谷物", "grain"),
    @SerializedName("condiment") CONDIMENT("调料", "local_dining"),
    @SerializedName("dessert") DESSERT("甜品", "cake"),
    @SerializedName("beverage") BEVERAGE("饮品", "local_cafe"),
    @SerializedName("seasoning") SEASONING("调味料", "restaurant"),
    @SerializedName("other") OTHER("其他", "category")
}

enum class ExpiryStatus {
    FRESH,      // 新鲜 (>3天)
    WARNING,    // 警告 (2-3天)
    CRITICAL,   // 紧急 (1天)
    EXPIRED     // 已过期
}
