package com.example.nutriflow.data.local

import com.example.nutriflow.data.model.Recipe
import java.util.concurrent.ConcurrentHashMap

/**
 * 临时食谱管理器
 * 用于无缝衔接 AI 生成的“短暂”食谱数据，使其能在 UI 层像普通食谱一样被访问。
 * 这个缓存是易失的，APP 重启即丢失，符合“即时生成”的特性。
 */
object TemporaryRecipeManager {

    private val cache = ConcurrentHashMap<String, Recipe>()

    fun save(recipe: Recipe) {
        cache[recipe.objectId] = recipe
    }

    fun get(id: String): Recipe? {
        return cache[id]
    }

    fun contains(id: String): Boolean {
        return cache.containsKey(id)
    }

    fun clear() {
        cache.clear()
    }
}
