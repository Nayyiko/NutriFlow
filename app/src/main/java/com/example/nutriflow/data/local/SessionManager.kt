package com.example.nutriflow.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.nutriflow.data.model.User
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 用户会话管理器 - 使用DataStore存储用户登录状态
 */
class SessionManager(private val context: Context) {

    private val gson = Gson()

    companion object {
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_session")
        private val KEY_USER = stringPreferencesKey("current_user")
        private val KEY_SESSION_TOKEN = stringPreferencesKey("session_token")
    }

    /**
     * 保存用户会话
     */
    suspend fun saveUser(user: User) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER] = gson.toJson(user)
            prefs[KEY_SESSION_TOKEN] = user.sessionToken
        }
    }

    /**
     * 获取当前用户
     */
    fun getCurrentUser(): Flow<User?> {
        return context.dataStore.data.map { prefs ->
            prefs[KEY_USER]?.let { json ->
                try {
                    gson.fromJson(json, User::class.java)
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    /**
     * 获取会话Token
     */
    fun getSessionToken(): Flow<String?> {
        return context.dataStore.data.map { prefs ->
            prefs[KEY_SESSION_TOKEN]
        }
    }

    /**
     * 检查是否已登录
     */
    fun isLoggedIn(): Flow<Boolean> {
        return context.dataStore.data.map { prefs ->
            prefs[KEY_USER] != null
        }
    }

    /**
     * 清除会话（退出登录）
     */
    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USER)
            prefs.remove(KEY_SESSION_TOKEN)
        }
    }
}
