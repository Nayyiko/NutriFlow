package com.example.nutriflow.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object IntentUtils {

    fun searchOnEcommerce(context: Context, keyword: String) {
        if (keyword.isBlank()) {
            Toast.makeText(context, "请选择要购买的商品", Toast.LENGTH_SHORT).show()
            return
        }

        val encodedKeyword = URLEncoder.encode(keyword, "UTF-8")

        // 尝试跳转淘宝
        val taobaoUri = Uri.parse("taobao://s.taobao.com/search?q=$encodedKeyword")
        val taobaoIntent = Intent(Intent.ACTION_VIEW, taobaoUri)
        taobaoIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        // 尝试跳转京东
        val jdUri = Uri.parse("openapp.jdmobile://virtual?params={\"category\":\"jump\",\"des\":\"productList\",\"keyWord\":\"$encodedKeyword\",\"from\":\"search\",\"config\":{\"params\":\"{\\\"keyWord\\\":\\\"$encodedKeyword\\\"}\"}}")
        val jdIntent = Intent(Intent.ACTION_VIEW, jdUri)
        jdIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        // 网页兜底
        val webUri = Uri.parse("https://s.taobao.com/search?q=$encodedKeyword")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri)
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            // 优先淘宝
            context.startActivity(taobaoIntent)
        } catch (e: Exception) {
            try {
                // 其次京东
                context.startActivity(jdIntent)
            } catch (e2: Exception) {
                // 最后浏览器
                context.startActivity(webIntent)
            }
        }
    }
}
