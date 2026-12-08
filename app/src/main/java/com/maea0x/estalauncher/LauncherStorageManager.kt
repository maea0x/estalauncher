package com.maea0x.estalauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedFolderData(
    val id: String,
    val title: String,
    val packageNames: List<String>
)

data class SavedLauncherLayout(
    val prefs: LauncherUiPreferences = LauncherUiPreferences(),
    val dockPackages: List<String> = emptyList(),
    val folder: SavedFolderData? = null,
    val widgetIds: List<Int> = emptyList()
)

class LauncherStorageManager(context: Context) {

    private val sharedPrefs =
        context.getSharedPreferences("esta_launcher_layout", Context.MODE_PRIVATE)

    fun saveLayout(layout: SavedLauncherLayout) {
        val root = JSONObject().apply {
            put("gridColumns", layout.prefs.gridColumns)
            put("iconSizeDp", layout.prefs.iconSizeDp)
            put("iconPackPackage", layout.prefs.iconPackPackage ?: JSONObject.NULL)
            put("themeMode", layout.prefs.themeMode.name)
            put("accentColorHex", layout.prefs.accentColorHex)
            put("dockPackages", JSONArray(layout.dockPackages))
            put("widgetIds", JSONArray(layout.widgetIds))

            if (layout.folder != null) {
                put(
                    "folder",
                    JSONObject().apply {
                        put("id", layout.folder.id)
                        put("title", layout.folder.title)
                        put("packageNames", JSONArray(layout.folder.packageNames))
                    }
                )
            }
        }

        sharedPrefs.edit().putString(KEY_LAYOUT_JSON, root.toString()).apply()
    }

    fun loadLayout(): SavedLauncherLayout? {
        val raw = sharedPrefs.getString(KEY_LAYOUT_JSON, null) ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val packPkg = root.optString("iconPackPackage", "")
                .takeIf { it.isNotBlank() && it != "null" }
            val themeName = root.optString("themeMode", LauncherThemeMode.DARK.name)
            val themeMode = runCatching { LauncherThemeMode.valueOf(themeName) }
                .getOrDefault(LauncherThemeMode.DARK)
            val accentHex = root.optLong("accentColorHex", 0xFF2D6BFF)

            val prefs = LauncherUiPreferences(
                gridColumns = root.optInt("gridColumns", 4),
                iconSizeDp = root.optInt("iconSizeDp", 58),
                iconPackPackage = packPkg,
                themeMode = themeMode,
                accentColorHex = accentHex
            )

            val dockArray = root.optJSONArray("dockPackages") ?: JSONArray()
            val dockPackages = buildList {
                for (i in 0 until dockArray.length()) {
                    dockArray.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }

            val widgetArray = root.optJSONArray("widgetIds") ?: JSONArray()
            val widgetIds = buildList {
                for (i in 0 until widgetArray.length()) {
                    val id = widgetArray.optInt(i, -1)
                    if (id > 0) add(id)
                }
            }

            val folderObj = root.optJSONObject("folder")
            val folder = folderObj?.let { obj ->
                val pkgArr = obj.optJSONArray("packageNames") ?: JSONArray()
                val pkgs = buildList {
                    for (i in 0 until pkgArr.length()) {
                        pkgArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                    }
                }
                SavedFolderData(
                    id = obj.optString("id", "folder_featured"),
                    title = obj.optString("title", "المجموعة السريعة"),
                    packageNames = pkgs
                )
            }

            SavedLauncherLayout(
                prefs = prefs,
                dockPackages = dockPackages,
                folder = folder,
                widgetIds = widgetIds
            )
        }.getOrNull()
    }

    fun clearLayout() {
        sharedPrefs.edit().remove(KEY_LAYOUT_JSON).apply()
    }

    private companion object {
        const val KEY_LAYOUT_JSON = "layout_v2"
    }
}
