package com.emp.qscan

import android.app.Application
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class QScanViewModel(private val app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = QScanRepository(app.getSharedPreferences("qscan", Context.MODE_PRIVATE))

    /** Null when nobody is logged in. */
    var userName by mutableStateOf(repository.userName)
        private set
    var loginError by mutableStateOf<Int?>(null)
        private set
    var loggingIn by mutableStateOf(false)
        private set
    val server: String get() = repository.server

    // Saved because Android kills the app when a one-time camera permission expires, and the worker must be told why the scanner is gone.
    private val scanner = mutableStateOf(saved["scanning"] ?: false)
    var scanning: Boolean
        get() = scanner.value
        private set(value) {
            scanner.value = value
            saved["scanning"] = value
        }

    /** The opened package, or null when none is. */
    var scan by mutableStateOf<Scan?>(null)
        private set
    var showingHistory by mutableStateOf(false)
        private set
    /** Null until the server has sent it. */
    var history by mutableStateOf<List<PastScan>?>(null)
        private set
    var showingTasks by mutableStateOf(false)
        private set
    /** Null until the server has sent it. */
    var tasks by mutableStateOf<List<OpenTask>?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Waiting for the server to open a package, complete a task or send a list. */
    var busy by mutableStateOf(false)
        private set

    /** Code of the package just completed, so the scanner does not reopen it while the phone still points at it. */
    var finished: String? = null
        private set
    private var code: String? = null
    private var request: Job? = null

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
        backToStart()
        userName = null
        viewModelScope.launch { repository.logout() }
    }

    fun openScanner(justFinished: String? = null) {
        finished = justFinished
        error = null
        scanning = true
    }

    fun closeScanner(@StringRes message: Int? = null) {
        scanning = false
        error = message?.let(app::getString)
    }

    fun onCode(raw: String) {
        val id = packageId(raw) ?: return closeScanner(R.string.error_invalid)
        closeScanner()
        code = raw
        ask({ repository.scan(id) }, id) { answer -> answer.value?.let { scan = it } }
    }

    /** Completes the open task, or moves on to the next package when there is none. */
    fun done() {
        val (scanId, pkg) = scan ?: return
        if (pkg.task == null) return nextPackage()
        ask({ repository.complete(scanId, pkg.task.id) }) { answer ->
            if (answer.error == null && answer.value?.pkg?.task == null) nextPackage() else answer.value?.let { scan = it }
        }
    }

    /** Also used to try again after an error. */
    fun openHistory() {
        showingHistory = true
        ask({ repository.history() }) { history = it.value }
    }

    /** Also used to try again after an error. */
    fun openTasks() {
        showingTasks = true
        ask({ repository.tasks() }) { tasks = it.value }
    }

    fun backToStart() {
        request?.cancel()
        busy = false
        scan = null
        showingHistory = false
        history = null
        showingTasks = false
        tasks = null
        error = null
    }

    private fun nextPackage() {
        backToStart()
        openScanner(justFinished = code)
    }

    private fun <T> ask(call: suspend () -> Answer<T>, packageId: String = "", show: (Answer<T>) -> Unit) {
        if (busy) return
        busy = true
        error = null
        request = viewModelScope.launch {
            val answer = call()
            busy = false
            userName = repository.userName
            if (userName == null) {
                loginError = answer.error
                backToStart()
            } else {
                error = answer.error?.let { app.getString(it, packageId) }
                show(answer)
            }
        }
    }
}
