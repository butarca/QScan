package com.emp.qscan

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class QScanViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = QScanRepository(app.getSharedPreferences("qscan", Context.MODE_PRIVATE))

    /** Null when nobody is logged in. */
    var userName by mutableStateOf(repository.userName)
        private set
    var loginError by mutableStateOf<Int?>(null)
        private set
    var loggingIn by mutableStateOf(false)
        private set
    val server: String get() = repository.server

    fun login(server: String, username: String, password: String) {
        if (loggingIn) return
        loggingIn = true
        loginError = null
        viewModelScope.launch {
            loginError = repository.login(server, username, password)
            userName = repository.userName
            loggingIn = false
        }
    }

    fun logout() {
        userName = null
        viewModelScope.launch { repository.logout() }
    }
}
