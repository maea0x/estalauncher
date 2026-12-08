package com.maea0x.estalauncher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

class HarmonyWidgetHostManager(context: Context, hostId: Int = 1024) {
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, hostId)

    fun startListening() { runCatching { appWidgetHost.startListening() } }
    fun stopListening() { runCatching { appWidgetHost.stopListening() } }

    fun createHostView(context: Context, appWidgetId: Int): AppWidgetHostView? {
        val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(context.applicationContext, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }
}

@Composable
fun WidgetStackContainer(
    stack: WidgetStackModel,
    onAddWidgetClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pageCount = stack.widgets.size + if (onAddWidgetClick != null) 1 else 0
    if (pageCount == 0) return

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.22f))
    ) {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            if (page < stack.widgets.size) {
                StackedWidgetPage(item = stack.widgets[page])
            } else {
                AddToStackSlot(onClick = { onAddWidgetClick?.invoke() })
            }
        }

        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(pageCount) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .size(width = 5.dp, height = if (isSelected) 14.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else Color.White.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun StackedWidgetPage(item: StackedWidgetItem) {
    Box(modifier = Modifier.fillMaxSize().padding(end = 16.dp), contentAlignment = Alignment.Center) {
        when {
            item.hostView != null -> {
                AndroidView(
                    factory = { ctx ->
                        item.hostView.apply {
                            (parent as? ViewGroup)?.removeView(this)
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            item.previewBitmap != null -> {
                Image(bitmap = item.previewBitmap, contentDescription = item.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            else -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = item.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "اسحب رأسياً للتنقل بين الأدوات", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AddToStackSlot(onClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().clickable(onClick = onClick).padding(16.dp), contentAlignment = Alignment.Center) {
        Text(text = "+ إضافة بطاقة خدمة / ودجت", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
