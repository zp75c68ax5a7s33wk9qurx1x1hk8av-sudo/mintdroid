package com.mintdroid.launcher.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.mintdroid.launcher.model.SystemStatusState
import com.mintdroid.launcher.model.WifiInfoState
import java.net.Inet4Address
import java.net.NetworkInterface

object SystemStatusManager {

    fun collectStatus(context: Context): SystemStatusState {
        return SystemStatusState(
            wifi = readWifiState(context),
            batteryPercent = readBatteryPercent(context),
            isCharging = isBatteryCharging(context),
            volumePercent = readVolumePercent(context),
            isDefaultHome = isDefaultLauncher(context),
            hasCameraPermission = hasPermission(context, Manifest.permission.CAMERA),
            hasMicPermission = hasPermission(context, Manifest.permission.RECORD_AUDIO),
            hasStoragePermission = hasStorageAccess(context),
            hasLocationPermission = hasWifiLocationAccess(context),
            hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            } else {
                true
            }
        )
    }

    fun hasPermission(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun hasStorageAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            hasPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) &&
                hasPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    fun hasWifiLocationAccess(context: Context): Boolean {
        val fine = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val nearby = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            true
        }
        return fine || nearby
    }

    fun isDefaultLauncher(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun readWifiState(context: Context): WifiInfoState {
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val connMgr = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val isWifiEnabled = wifiMgr?.isWifiEnabled == true

        val activeNetwork = connMgr?.activeNetwork
        val caps = connMgr?.getNetworkCapabilities(activeNetwork)
        val isWifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val ip = getLocalIpv4Address() ?: "0.0.0.0"

        var ssid = if (isWifiConnected) "Wi-Fi Connected" else "Not connected"
        var signalLevel = if (isWifiConnected) 3 else 0

        if (wifiMgr != null && isWifiConnected) {
            @Suppress("DEPRECATION")
            val info = wifiMgr.connectionInfo
            if (info != null) {
                val rawSsid = info.ssid?.trim('"')
                if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                    ssid = rawSsid
                }
                @Suppress("DEPRECATION")
                signalLevel = WifiManager.calculateSignalLevel(info.rssi, 5).coerceIn(0, 4)
            }
        }

        return WifiInfoState(
            isConnected = isWifiConnected || (ip != "0.0.0.0"),
            isWifiEnabled = isWifiEnabled,
            ssid = ssid,
            ipAddress = ip,
            signalLevel = signalLevel
        )
    }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            val candidates = mutableListOf<Pair<String, String>>()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        candidates.add(intf.name to host)
                    }
                }
            }
            // Prefer wlan interfaces first
            candidates.firstOrNull { it.first.startsWith("wlan") }?.second
                ?: candidates.firstOrNull { it.second.startsWith("192.168.") || it.second.startsWith("10.") }?.second
                ?: candidates.firstOrNull()?.second
        }.getOrNull()
    }

    private fun readBatteryPercent(context: Context): Int {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else 100
    }

    private fun isBatteryCharging(context: Context): Boolean {
        val status = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        return plugged != 0
    }

    private fun readVolumePercent(context: Context): Int {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 50
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (current * 100) / max
    }

    fun setVolumePercent(context: Context, percent: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }
}
