package com.maea0x.estalauncher

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

data class AppQuickShortcut(
    val id: String,
    val label: String,
    val shortcutInfo: ShortcutInfo?
)

object AppShortcutsHelper {

    fun getShortcutsForPackage(context: Context, packageName: String): List<AppQuickShortcut> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()

        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
            )
        }

        val shortcuts = runCatching {
            launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
        }.getOrDefault(emptyList())

        return shortcuts.take(4).mapNotNull { sc ->
            val label = sc.shortLabel?.toString()?.trim()
                ?: sc.longLabel?.toString()?.trim()
                ?: return@mapNotNull null
            AppQuickShortcut(id = sc.id, label = label, shortcutInfo = sc)
        }
    }

    fun startShortcut(context: Context, shortcut: AppQuickShortcut): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val info = shortcut.shortcutInfo ?: return false
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        return runCatching {
            launcherApps.startShortcut(info, null, null)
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

@Composable
fun SwipeUpAppTile(
    app: LauncherAppItem,
    iconSize: Dp,
    showLabel: Boolean = true,
    onClick: () -> Unit,
    onSwipeUp: (LauncherAppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var cumulativeDragY by remember { mutableFloatStateOf(0f) }
    var triggeredSwipe by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(app.packageName) {
                detectVerticalDragGestures(
                    onDragStart = {
                        cumulativeDragY = 0f
                        triggeredSwipe = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        cumulativeDragY += dragAmount
                        if (!triggeredSwipe && cumulativeDragY < -36f) {
                            triggeredSwipe = true
                            onSwipeUp(app)
                        }
                    },
                    onDragEnd = {
                        cumulativeDragY = 0f
                        triggeredSwipe = false
                    },
                    onDragCancel = {
                        cumulativeDragY = 0f
                        triggeredSwipe = false
                    }
                )
            }
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(iconSize))
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppSnippetPopupDialog(
    app: LauncherAppItem,
    shortcuts: List<AppQuickShortcut>,
    onShortcutClick: (AppQuickShortcut) -> Unit,
    onOpenApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF1B1F26).copy(alpha = 0.96f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(44.dp))
                    Column {
                        Text(text = app.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(text = "بطاقة الاختصارات السريعة", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                }

                if (shortcuts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shortcuts.forEach { sc ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        onDismiss()
                                        onShortcutClick(sc)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(text = sc.label, color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    Text(
                        text = "لا توجد اختصارات سريعة معلنة لهذا التطبيق حالياً.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAppInfo()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("معلومات التطبيق", color = Color.White, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenApp()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D6BFF))
                    ) {
                        Text("فتح التطبيق", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
