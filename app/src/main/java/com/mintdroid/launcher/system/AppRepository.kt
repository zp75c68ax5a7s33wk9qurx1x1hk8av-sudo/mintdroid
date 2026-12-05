package com.mintdroid.launcher.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.mintdroid.launcher.model.AppCategory
import com.mintdroid.launcher.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppRepository {

    suspend fun loadInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seenPackages = HashSet<String>()
        val result = ArrayList<InstalledApp>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            // Never show MintDroid itself inside its own launcher
            if (pkg == context.packageName) continue
            if (!seenPackages.add(pkg)) continue

            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val iconBitmap = runCatching {
                drawableToImageBitmap(ri.loadIcon(pm))
            }.getOrNull()

            val appInfo = ri.activityInfo.applicationInfo
            val category = mapCategory(appInfo, pkg, label)

            result.add(
                InstalledApp(
                    label = label,
                    packageName = pkg,
                    category = category,
                    icon = iconBitmap
                )
            )
        }

        result.sortedBy { it.label.lowercase() }
    }

    private fun mapCategory(appInfo: ApplicationInfo?, pkg: String, label: String): AppCategory {
        if (appInfo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.MULTIMEDIA
                ApplicationInfo.CATEGORY_SOCIAL,
                ApplicationInfo.CATEGORY_NEWS -> return AppCategory.INTERNET
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.ACCESSORIES
                ApplicationInfo.CATEGORY_MAPS -> return AppCategory.INTERNET
            }
        }
        val lower = "$pkg $label".lowercase()
        return when {
            lower.contains("browser") || lower.contains("chrome") || lower.contains("firefox") ||
                lower.contains("mail") || lower.contains("tele") || lower.contains("whatsapp") ||
                lower.contains("zalo") || lower.contains("messenger") || lower.contains("wifi") ||
                lower.contains("youtube") -> AppCategory.INTERNET

            lower.contains("music") || lower.contains("camera") || lower.contains("gallery") ||
                lower.contains("photo") || lower.contains("video") || lower.contains("spotify") ||
                lower.contains("vlc") || lower.contains("player") -> AppCategory.MULTIMEDIA

            lower.contains("settings") || lower.contains("play") || lower.contains("security") ||
                lower.contains("clock") || lower.contains("phone") || lower.contains("dialer") ||
                lower.contains("contacts") || lower.contains("vending") -> AppCategory.SYSTEM

            else -> AppCategory.ACCESSORIES
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int = 96): ImageBitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
