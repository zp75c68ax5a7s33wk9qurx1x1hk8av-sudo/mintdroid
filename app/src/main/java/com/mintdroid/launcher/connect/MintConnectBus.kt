package com.mintdroid.launcher.connect

import com.mintdroid.launcher.model.InstalledApp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom

data class MintConnectState(
    val isServerRunning: Boolean = false,
    val port: Int = 8765,
    val ipAddress: String = "0.0.0.0",
    val pairingPin: String = generatePin(),
    val pairedClients: Int = 0,
    val allowAppLaunchFromWeb: Boolean = true,
    val isScreenSharing: Boolean = false,
    val recentEvents: List<String> = emptyList()
) {
    companion object {
        fun generatePin(): String {
            val rnd = SecureRandom()
            return (100000 + rnd.nextInt(900000)).toString()
        }
    }
}

object MintConnectBus {
    private val _state = MutableStateFlow(MintConnectState())
    val state = _state.asStateFlow()

    private val _toasts = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 16)
    val toasts = _toasts.asSharedFlow()

    private val _launchRequests = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val launchRequests = _launchRequests.asSharedFlow()

    @Volatile
    var latestScreenJpeg: ByteArray? = null

    @Volatile
    var cachedApps: List<InstalledApp> = emptyList()

    fun updateState(transform: (MintConnectState) -> MintConnectState) {
        _state.value = transform(_state.value)
    }

    fun regeneratePin() {
        updateState {
            it.copy(
                pairingPin = MintConnectState.generatePin(),
                pairedClients = 0
            )
        }
    }

    fun logEvent(msg: String) {
        updateState { current ->
            val updated = (listOf(msg) + current.recentEvents).take(25)
            current.copy(recentEvents = updated)
        }
    }

    fun emitToast(title: String, message: String) {
        _toasts.tryEmit(title to message)
    }

    fun emitLaunchApp(packageName: String) {
        _launchRequests.tryEmit(packageName)
    }
}
