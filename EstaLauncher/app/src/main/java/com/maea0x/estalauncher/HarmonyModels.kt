package com.maea0x.estalauncher

import android.appwidget.AppWidgetHostView
import androidx.compose.ui.graphics.ImageBitmap

data class LargeFolderModel(
    val id: String,
    val title: String,
    val apps: List<LauncherAppItem>
)

data class StackedWidgetItem(
    val appWidgetId: Int,
    val label: String,
    val hostView: AppWidgetHostView? = null,
    val previewBitmap: ImageBitmap? = null
)

data class WidgetStackModel(
    val id: String,
    val title: String,
    val widgets: List<StackedWidgetItem>
)
