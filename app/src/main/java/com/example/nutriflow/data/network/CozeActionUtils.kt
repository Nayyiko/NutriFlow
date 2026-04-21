package com.example.nutriflow.data.network

import com.example.nutriflow.data.model.AiRecipe
import com.example.nutriflow.data.local.TemporaryRecipeManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import android.util.Log

data class AppAction(
    val action: String,
    val params: Map<String, Any>? = null
)

object CozeActionParser {
    private val gson = Gson()
    // Pattern: <<<{"action": "...", "params": {...}}>>>
    // Handles whitespace/newlines: <<< { ... } >>>
    private val regex = Regex("<<<\\s*(\\{(?:.|\\s)*?\\})\\s*>>>")

    /**
     * Fallback pattern: look for bare keywords if JSON parsing fails.
     * This makes the agent robust against formatting errors.
     */
    fun parseActions(text: String): List<AppAction> {
        val actions = mutableListOf<AppAction>()

        // 1. Try standard JSON regex
        val matches = regex.findAll(text)
        val regexActions = matches.mapNotNull { matchResult ->
            try {
                val json = matchResult.groupValues[1]
                val type = object : TypeToken<Map<String, Any>>() {}.type
                val map: Map<String, Any> = gson.fromJson(json, type)

                val action = map["action"] as? String
                val params = map["params"] as? Map<String, Any>

                if (action != null) {
                    if (action == "generate_recipe" && params != null) {
                         try {
                              // Re-serialize the map to JSON to robustly parse into AiRecipe
                              // This handles type mismatches better than direct map access
                              val paramsJson = gson.toJson(params)
                              val aiRecipe = gson.fromJson(paramsJson, AiRecipe::class.java)

                              if (aiRecipe != null) {
                                  // Transform into Domain Recipe
                                  val domainRecipe = aiRecipe.toRecipe()

                                  // Inject into Temporary Cache
                                  TemporaryRecipeManager.save(domainRecipe)

                                  // IMPORTANT: Modify the action params to carry ONLY the ID
                                  // This keeps the AppAction light and tells the UI "Go look up this ID"
                                  val newParams = mapOf("recipe_id" to domainRecipe.objectId)

                                  Log.d("CozeAction", "Recipe injected: ${domainRecipe.objectId} - ${domainRecipe.name}")
                                  return@mapNotNull AppAction("open_recipe", newParams) // Rename action to 'open_recipe' for UI handler
                              }
                         } catch (e: Exception) {
                              Log.e("CozeAction", "Failed to parse generated recipe", e)
                         }
                    }
                    AppAction(action, params)
                } else {
                    null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }.toList()

        actions.addAll(regexActions)

        // 2. Fallback: If no actions found, check for keywords
        // This handles cases where AI apologizes for not having data, or forgets the JSON format.
        if (actions.isEmpty()) {
            val lowerText = text.lowercase()

            // Explicit intent keywords
            if (lowerText.contains("check_inventory") ||
                lowerText.contains("查询库存") ||
                lowerText.contains("获取库存")) {
                actions.add(AppAction("check_inventory"))
            }

            // Implicit failure keywords (Self-Correction)
            // If AI says "I can't access data", we force the action on client side
            else if (lowerText.contains("无法") && (lowerText.contains("获取") || lowerText.contains("查看") || lowerText.contains("读取")) &&
                     (lowerText.contains("库存") || lowerText.contains("数据") || lowerText.contains("冰箱"))) {
                 // Example: "无法直接获取您的实时库存数据"
                 actions.add(AppAction("check_inventory"))
            }
        }

        return actions
    }

    fun removeActions(text: String): String {
        return regex.replace(text, "").trim()
    }
}
