package com.mintdroid.launcher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.mintdroid.launcher.connect.MintConnectBus
import com.mintdroid.launcher.connect.MintScreenShareService
import com.mintdroid.launcher.connect.MintWifiServerService
import com.mintdroid.launcher.model.InstalledApp
import com.mintdroid.launcher.model.MintAccent
import com.mintdroid.launcher.model.MintThemeMode
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.system.AppRepository
import com.mintdroid.launcher.system.SystemStatusManager
import com.mintdroid.launcher.ui.desktop.MintDesktopScreen
import com.mintdroid.launcher.ui.theme.MintDroidTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var installedApps by mutableStateOf<List<InstalledApp>>(emptyList())
    private var systemStatus by mutableStateOf(SystemStatusState())
    private var themeMode by mutableStateOf(MintThemeMode.DARK)
    private var accent by mutableStateOf(MintAccent.MINT_GREEN)

    private val multiPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshSystemStatus()
    }

    private val singlePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshSystemStatus()
    }

    private val manageStorageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSystemStatus()
    }

    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            val svc = Intent(this, MintScreenShareService::class.java).apply {
                putExtra(MintScreenShareService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(MintScreenShareService.EXTRA_DATA_INTENT, data)
            }
            ContextCompat.startForegroundService(this, svc)
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshSystemStatus()
            if (intent?.action == Intent.ACTION_PACKAGE_ADDED ||
                intent?.action == Intent.ACTION_PACKAGE_REMOVED
            ) {
                loadApps()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = getSharedPreferences("mintdroid_prefs", Context.MODE_PRIVATE)
        val savedMode = prefs.getString("theme_mode", MintThemeMode.DARK.name)
        val savedAccent = prefs.getString("theme_accent", MintAccent.MINT_GREEN.name)
        themeMode = MintThemeMode.entries.firstOrNull { it.name == savedMode } ?: MintThemeMode.DARK
        accent = MintAccent.entries.firstOrNull { it.name == savedAccent } ?: MintAccent.MINT_GREEN

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Keep user on Mint desktop
            }
        })

        loadApps()
        refreshSystemStatus()

        setContent {
            MintDroidTheme(themeMode = themeMode, accent = accent) {
                MintDesktopScreen(
                    themeMode = themeMode,
                    accent = accent,
                    onSelectThemeMode = { mode ->
                        themeMode = mode
                        prefs.edit().putString("theme_mode", mode.name).apply()
                    },
                    onSelectAccent = { newAccent ->
                        accent = newAccent
                        prefs.edit().putString("theme_accent", newAccent.name).apply()
                    },
                    installedApps = installedApps,
                    systemStatus = systemStatus,
                    onRefreshStatus = ::refreshSystemStatus,
                    onRefreshApps = ::loadApps,
                    onRequestRuntimePermissions = ::requestAllStandardPermissions,
                    onRequestCameraPermission = { singlePermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onRequestMicPermission = { singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onRequestStoragePermission = ::requestStoragePermission,
                    onStartWifiServer = ::startWifiServer,
                    onStopWifiServer = ::stopWifiServer,
                    onRequestScreenShare = ::requestScreenShareConsent,
                    onStopScreenShare = ::stopScreenShare
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(this, statusReceiver, batteryFilter, ContextCompat.RECEIVER_EXPORTED)

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, statusReceiver, pkgFilter, ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStop() {
        super.onStop()
        runCatching { unregisterReceiver(statusReceiver) }
    }

    override fun onResume() {
        super.onResume()
        refreshSystemStatus()
    }

    private fun loadApps() {
        lifecycleScope.launch {
            val apps = AppRepository.loadInstalledApps(this@MainActivity)
            installedApps = apps
            MintConnectBus.cachedApps = apps
        }
    }

    private fun refreshSystemStatus() {
        systemStatus = SystemStatusManager.collectStatus(this)
    }

    private fun requestAllStandardPermissions() {
        val perms = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
            perms.add(Manifest.permission.NEARBY_WIFI_DEVICES)
            perms.add(Manifest.permission.READ_MEDIA_IMAGES)
            perms.add(Manifest.permission.READ_MEDIA_VIDEO)
            perms.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        multiPermissionLauncher.launch(perms.toTypedArray())
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                manageStorageLauncher.launch(intent)
            }
        } else {
            multiPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun startWifiServer() {
        val intent = Intent(this, MintWifiServerService::class.java)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopWifiServer() {
        val intent = Intent(this, MintWifiServerService::class.java).apply {
            action = MintWifiServerService.ACTION_STOP
        }
        startService(intent)
    }

    private fun requestScreenShareConsent() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(mgr.createScreenCaptureIntent())
    }

    private fun stopScreenShare() {
        val intent = Intent(this, MintScreenShareService::class.java).apply {
            action = MintScreenShareService.ACTION_STOP
        }
        startService(intent)
    }
}
