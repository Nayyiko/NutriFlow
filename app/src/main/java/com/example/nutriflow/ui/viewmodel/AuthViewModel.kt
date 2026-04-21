package com.example.nutriflow.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nutriflow.data.local.SessionManager
import com.example.nutriflow.data.model.User
import com.example.nutriflow.data.repository.BmobRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * 用户认证ViewModel
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BmobRepository()
    private val sessionManager = SessionManager(application)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    init {
        checkLoginStatus()
    }

    private fun checkLoginStatus() {
        viewModelScope.launch {
            sessionManager.getCurrentUser().collect { user ->
                _authState.value = if (user != null) {
                    AuthState.Authenticated(user)
                } else {
                    AuthState.Unauthenticated
                }
            }
        }
    }

    /**
     * 用户登录
     */
    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _loginState.value = LoginState.Error("用户名和密码不能为空")
            return
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            repository.login(username, password)
                .onSuccess { user ->
                    sessionManager.saveUser(user)
                    _loginState.value = LoginState.Success(user)
                    _authState.value = AuthState.Authenticated(user)
                }
                .onFailure { error ->
                    _loginState.value = LoginState.Error(error.message ?: "登录失败")
                }
        }
    }

    /**
     * 用户注册
     */
    fun register(username: String, password: String, confirmPassword: String, email: String = "") {
        when {
            username.isBlank() -> {
                _loginState.value = LoginState.Error("用户名不能为空")
                return
            }
            password.length < 6 -> {
                _loginState.value = LoginState.Error("密码至少6位")
                return
            }
            password != confirmPassword -> {
                _loginState.value = LoginState.Error("两次密码输入不一致")
                return
            }
        }

        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            repository.register(username, password, email.ifBlank { null })
                .onSuccess { user ->
                    sessionManager.saveUser(user)
                    _loginState.value = LoginState.Success(user)
                    _authState.value = AuthState.Authenticated(user)
                }
                .onFailure { error ->
                    _loginState.value = LoginState.Error(error.message ?: "注册失败")
                }
        }
    }

    /**
     * 更新用户资料
     */
    fun updateProfile(nickname: String?, avatarPath: String?) {
        val currentState = _authState.value
        if (currentState !is AuthState.Authenticated) return

        viewModelScope.launch {
            try {
                var finalAvatarUrl: String? = null
                
                // 1. 如果提供了本地文件路径，先上传
                if (avatarPath != null) {
                    val uploadResult = repository.uploadAvatar(avatarPath)
                    if (uploadResult.isSuccess) {
                        finalAvatarUrl = uploadResult.getOrNull()
                    } else {
                        // 上传失败则终止，不更新数据库
                        val error = uploadResult.exceptionOrNull()
                        Log.e("AuthViewModel", "头像上传失败，停止更新: ${error?.message}")
                        return@launch
                    }
                }

                // 2. 更新 Bmob 用户表
                repository.updateUser(currentState.user.objectId, nickname, finalAvatarUrl)
                    .onSuccess { updatedUser ->
                        // 更新本地缓存和状态
                        sessionManager.saveUser(updatedUser)
                        _authState.value = AuthState.Authenticated(updatedUser)
                        Log.d("AuthViewModel", "用户资料更新成功")
                    }
                    .onFailure { error ->
                        Log.e("AuthViewModel", "更新用户信息失败: ${error.message}")
                    }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 退出登录
     */
    fun logout() {
        viewModelScope.launch {
            sessionManager.clearSession()
            _authState.value = AuthState.Unauthenticated
            _loginState.value = LoginState.Idle
        }
    }

    fun resetLoginState() {
        _loginState.value = LoginState.Idle
    }
}

sealed class AuthState {
    data object Loading : AuthState()
    data object Unauthenticated : AuthState()
    data class Authenticated(val user: User) : AuthState()
}

sealed class LoginState {
    data object Idle : LoginState()
    data object Loading : LoginState()
    data class Success(val user: User) : LoginState()
    data class Error(val message: String) : LoginState()
}
