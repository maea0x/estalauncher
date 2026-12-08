package com.maea0x.estalauncher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun LargeFolderCard(
    folder: LargeFolderModel,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onExpandFolder: (LargeFolderModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickApps = remember(folder.apps) { folder.apps.take(8) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White.copy(alpha = 0.20f))
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (col in 0 until 3) {
                            val slotIndex = row * 3 + col
                            Box(
                                modifier = Modifier.weight(1f).aspectRatio(1f).padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slotIndex < 8) {
                                    val app = quickApps.getOrNull(slotIndex)
                                    if (app != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    onLaunchApp(app)
                                                }
                                        )
                                    }
                                } else {
                                    ExpandClusterSlot(apps = folder.apps, onClick = { onExpandFolder(folder) })
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = folder.title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExpandClusterSlot(apps: List<LauncherAppItem>, onClick: () -> Unit) {
    val miniPreview = apps.drop(8).take(4)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.28f))
            .clickable(onClick = onClick)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (miniPreview.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until 2) {
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        for (c in 0 until 2) {
                            val item = miniPreview.getOrNull(r * 2 + c)
                            Box(modifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp)) {
                                if (item != null) {
                                    Image(
                                        bitmap = item.icon,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Text(text = "•••", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ExpandedFolderDialog(
    folder: LargeFolderModel,
    onLaunchApp: (LauncherAppItem) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1E2229).copy(alpha = 0.95f),
            modifier = Modifier.fillMaxWidth().height(380.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(text = folder.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(folder.apps, key = { "${it.packageName}/${it.className}" }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    onLaunchApp(app)
                                }
                                .padding(6.dp)
                        ) {
                            Image(bitmap = app.icon, contentDescription = app.label, modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
