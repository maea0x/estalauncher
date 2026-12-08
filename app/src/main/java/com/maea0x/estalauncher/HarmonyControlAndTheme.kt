package com.maea0x.estalauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

enum class LauncherThemeMode(val title: String) {
    DARK("الوضع الداكن"),
    LIGHT("الوضع الفاتح")
}

data class AccentPreset(
    val id: String,
    val label: String,
    val colorHex: Long
) {
    val color: Color get() = Color(colorHex)
}

object LauncherThemePresets {
    val accents = listOf(
        AccentPreset("harmony_blue", "أزرق هارموني", 0xFF2D6BFF),
        AccentPreset("emerald_mint", "أخضر زمردي", 0xFF10B981),
        AccentPreset("amber_gold", "ذهبي دافئ", 0xFFF59E0B),
        AccentPreset("rose_coral", "مرجاني", 0xFFF43F5E)
    )
}

object SystemQuickActions {

    fun openWallpaperPicker(activity: Activity, requestCode: Int = 9005): Boolean {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER)
        val chooser = Intent.createChooser(intent, "اختر خلفية الشاشة")
        return runCatching {
            activity.startActivityForResult(chooser, requestCode)
            true
        }.getOrDefault(false)
    }

    fun openWifiSettings(context: Context) {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBluetoothSettings(context: Context) {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openSoundSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openDisplaySettings(context: Context) {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

@Composable
fun ControlCenterDialog(
    currentTheme: LauncherThemeMode,
    currentAccentHex: Long,
    onThemeChange: (LauncherThemeMode) -> Unit,
    onAccentChange: (Long) -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenFullSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTheme by remember(currentTheme) { mutableStateOf(currentTheme) }
    var selectedAccent by remember(currentAccentHex) { mutableStateOf(currentAccentHex) }

    val surfaceColor = if (selectedTheme == LauncherThemeMode.DARK) {
        Color(0xFF171B22).copy(alpha = 0.97f)
    } else {
        Color(0xFFF3F6FA).copy(alpha = 0.97f)
    }
    val primaryText = if (selectedTheme == LauncherThemeMode.DARK) Color.White else Color(0xFF111827)
    val cardBg = if (selectedTheme == LauncherThemeMode.DARK) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.05f)
    }
    val accentColor = Color(selectedAccent)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = surfaceColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "مركز التحكم والمظهر",
                    color = primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTileButton(
                        title = "Wi-Fi",
                        accent = accentColor,
                        cardBg = cardBg,
                        textColor = primaryText,
                        onClick = { SystemQuickActions.openWifiSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        title = "Bluetooth",
                        accent = accentColor,
                        cardBg = cardBg,
                        textColor = primaryText,
                        onClick = { SystemQuickActions.openBluetoothSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTileButton(
                        title = "الصوت",
                        accent = accentColor,
                        cardBg = cardBg,
                        textColor = primaryText,
                        onClick = { SystemQuickActions.openSoundSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        title = "العرض والسطوع",
                        accent = accentColor,
                        cardBg = cardBg,
                        textColor = primaryText,
                        onClick = { SystemQuickActions.openDisplaySettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "نمط الواجهة والألوان",
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LauncherThemeMode.entries.forEach { mode ->
                            val isSelected = selectedTheme == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) accentColor else cardBg)
                                    .clickable {
                                        selectedTheme = mode
                                        onThemeChange(mode)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.title,
                                    color = if (isSelected) Color.White else primaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LauncherThemePresets.accents.forEach { preset ->
                            val active = preset.colorHex == selectedAccent
                            Box(
                                modifier = Modifier
                                    .size(if (active) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .clickable {
                                        selectedAccent = preset.colorHex
                                        onAccentChange(preset.colorHex)
                                    }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenWallpaperPicker()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("تغيير الخلفية", color = primaryText, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenFullSettings()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        Text("الإعدادات", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTileButton(
    title: String,
    accent: Color,
    cardBg: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
