package com.maea0x.estalauncher

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

data class LauncherUiPreferences(
    val gridColumns: Int = 4,
    val iconSizeDp: Int = 58,
    val iconPackPackage: String? = null,
    val themeMode: LauncherThemeMode = LauncherThemeMode.DARK,
    val accentColorHex: Long = 0xFF2D6BFF
)

@Composable
fun LauncherSettingsDialog(
    currentPrefs: LauncherUiPreferences,
    onPreferencesChange: (LauncherUiPreferences) -> Unit,
    onAddWidgetToStack: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDefaultHome by remember { mutableStateOf(EmuiLauncherHelper.isDefaultLauncher(context)) }
    var isBatteryIgnored by remember { mutableStateOf(EmuiLauncherHelper.isBatteryOptimizationIgnored(context)) }
    var columns by remember { mutableIntStateOf(currentPrefs.gridColumns) }
    var iconSize by remember { mutableFloatStateOf(currentPrefs.iconSizeDp.toFloat()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultHome = EmuiLauncherHelper.isDefaultLauncher(context)
                isBatteryIgnored = EmuiLauncherHelper.isBatteryOptimizationIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Color(0xFF1A1E24), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(text = "إعدادات Esta Launcher", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)

                StatusActionCard(
                    title = "الشاشة الرئيسية الافتراضية",
                    subtitle = if (isDefaultHome) "مفعّل كشاشة رئيسية للنظام" else "غير معيّن؛ اضغط لتعيينه من الإعدادات",
                    isActive = isDefaultHome,
                    actionLabel = if (isDefaultHome) "تغيير" else "تعيين الآن",
                    onActionClick = { activity?.let { EmuiLauncherHelper.openDefaultLauncherSettings(it) } }
                )

                StatusActionCard(
                    title = "إدارة طاقة البطارية",
                    subtitle = if (isBatteryIgnored) "مستثنى من تحسين البطارية" else "استثنِ اللانشر لضمان بقائه نشطاً في الخلفية",
                    isActive = isBatteryIgnored,
                    actionLabel = "ضبط البطارية",
                    onActionClick = { activity?.let { EmuiLauncherHelper.requestIgnoreBatteryOptimization(it) } }
                )

                Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)).padding(14.dp)) {
                    Text(text = "أعمدة الشبكة", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(4, 5).forEach { colCount ->
                            val selected = columns == colCount
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) Color(currentPrefs.accentColorHex) else Color.White.copy(alpha = 0.10f))
                                    .clickable {
                                        columns = colCount
                                        onPreferencesChange(currentPrefs.copy(gridColumns = columns, iconSizeDp = iconSize.toInt()))
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "$colCount أعمدة", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "حجم الأيقونات: ${iconSize.toInt()} dp", color = Color.White, fontSize = 13.sp)
                    Slider(
                        value = iconSize,
                        onValueChange = { iconSize = it },
                        onValueChangeFinished = {
                            onPreferencesChange(currentPrefs.copy(gridColumns = columns, iconSizeDp = iconSize.toInt()))
                        },
                        valueRange = 48f..68f
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onDismiss(); onAddWidgetToStack() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Text("+ إضافة ودجت", color = Color.White, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(currentPrefs.accentColorHex))
                    ) {
                        Text("تم", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusActionCard(title: String, subtitle: String, isActive: Boolean, actionLabel: String, onActionClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (isActive) Color(0xFF2ECC71) else Color(0xFFF39C12)))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onActionClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (isActive) Color.White.copy(alpha = 0.16f) else Color(0xFF2D6BFF))
        ) {
            Text(text = actionLabel, color = Color.White, fontSize = 12.sp)
        }
    }
}
