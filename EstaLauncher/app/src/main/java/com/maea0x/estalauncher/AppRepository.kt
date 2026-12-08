package com.maea0x.estalauncher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LauncherAppItem(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: ImageBitmap
)

class AppRepository(private val context: Context) {

    suspend fun loadInstalledApps(): List<LauncherAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }

        val selfPackage = context.packageName

        resolveInfos
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != selfPackage }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .mapNotNull { info ->
                val pkg = info.activityInfo.packageName
                val cls = info.activityInfo.name
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null

                val rawIcon = runCatching { info.loadIcon(pm) }.getOrNull()
                val squircleIcon = SquircleIconProcessor.drawableToSquircleBitmap(rawIcon)

                LauncherAppItem(
                    label = label,
                    packageName = pkg,
                    className = cls,
                    icon = squircleIcon
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(app: LauncherAppItem): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false

        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
