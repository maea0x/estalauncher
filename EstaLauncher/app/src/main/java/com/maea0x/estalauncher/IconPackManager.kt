package com.maea0x.estalauncher

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

data class InstalledIconPack(
    val packageName: String,
    val label: String
)

class IconPackManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun discoverIconPacks(): List<InstalledIconPack> = withContext(Dispatchers.IO) {
        val candidateIntents = listOf(
            Intent("org.adw.launcher.THEMES"),
            Intent("com.anddoes.launcher.THEMES"),
            Intent("com.teslacoilsw.launcher.THEME"),
            Intent("ginlemon.flowerfree.THEMES")
        )

        val resolved = buildList {
            for (intent in candidateIntents) {
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        intent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                }
                addAll(list)
            }
        }

        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                InstalledIconPack(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    @SuppressLint("DiscouragedApi")
    suspend fun loadComponentMap(iconPackPackage: String): Map<String, String> =
        withContext(Dispatchers.IO) {
            val packResources = runCatching { pm.getResourcesForApplication(iconPackPackage) }
                .getOrNull() ?: return@withContext emptyMap()

            val xmlId = packResources.getIdentifier("appfilter", "xml", iconPackPackage)
            if (xmlId == 0) return@withContext emptyMap()

            val map = HashMap<String, String>()
            runCatching {
                packResources.getXml(xmlId).use { parser ->
                    var eventType = parser.eventType
                    while (eventType != XmlPullParser.END_DOCUMENT) {
                        if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                            val componentAttr = parser.getAttributeValue(null, "component")
                            val drawableAttr = parser.getAttributeValue(null, "drawable")
                            if (!componentAttr.isNullOrBlank() && !drawableAttr.isNullOrBlank()) {
                                val normalized = normalizeComponent(componentAttr)
                                if (normalized != null) {
                                    map[normalized] = drawableAttr.trim()
                                }
                            }
                        }
                        eventType = parser.next()
                    }
                }
            }
            map
        }

    @SuppressLint("DiscouragedApi")
    fun resolveDrawableFromPack(
        iconPackPackage: String,
        componentMap: Map<String, String>,
        packageName: String,
        className: String
    ): Drawable? {
        val key = "$packageName/$className"
        val drawableName = componentMap[key]
            ?: componentMap.entries.firstOrNull { (k, _) -> k.startsWith("$packageName/") }?.value
            ?: return null

        val packResources: Resources = runCatching {
            pm.getResourcesForApplication(iconPackPackage)
        }.getOrNull() ?: return null

        val resId = packResources.getIdentifier(drawableName, "drawable", iconPackPackage)
            .takeIf { it != 0 }
            ?: packResources.getIdentifier(drawableName, "mipmap", iconPackPackage)

        if (resId == 0) return null

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                packResources.getDrawable(resId, null)
            } else {
                @Suppress("DEPRECATION")
                packResources.getDrawable(resId)
            }
        }.getOrNull()
    }

    private fun normalizeComponent(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("ComponentInfo{")
            .removeSuffix("}")
        return cleaned.takeIf { it.contains("/") }
    }
}
