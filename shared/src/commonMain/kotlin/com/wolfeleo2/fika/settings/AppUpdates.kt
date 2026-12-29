package com.wolfeleo2.fika.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [url] is the APK, or the release page when the release has no APK attached. */
class AppRelease(val version: String, val url: String)

/** The installed app and the latest published release. */
interface AppUpdates {
    val installedVersion: String

    /** False when installed from Play, which updates the app itself. */
    val canCheck: Boolean

    /** The latest release, or null when none has been published. */
    suspend fun latest(): Result<AppRelease?>
}

/** Compares `v1.2.0` style versions number by number, so 1.10 is newer than 1.9 and 1.0 equals 1.0.0. */
fun isNewerVersion(candidate: String, installed: String): Boolean {
    fun parts(v: String) = v.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
    val a = parts(candidate)
    val b = parts(installed)
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (diff != 0) return diff > 0
    }
    return false
}

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object Failed : UpdateState
    class Available(val release: AppRelease) : UpdateState
}

class UpdatesViewModel(private val updates: AppUpdates) : ViewModel() {
    val installedVersion: String get() = updates.installedVersion
    val canCheck: Boolean get() = updates.canCheck
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun check() {
        if (_state.value == UpdateState.Checking) return
        _state.value = UpdateState.Checking
        viewModelScope.launch {
            _state.value = updates.latest().fold(
                onSuccess = { release ->
                    if (release != null && isNewerVersion(release.version, installedVersion)) UpdateState.Available(release)
                    else UpdateState.UpToDate
                },
                onFailure = { UpdateState.Failed },
            )
        }
    }
}
