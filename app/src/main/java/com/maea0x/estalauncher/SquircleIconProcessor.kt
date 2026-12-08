package com.maea0x.estalauncher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object SquircleIconProcessor {

    fun createSquirclePath(size: Float, k: Float = 0.22f): Path {
        val c = size * k
        return Path().apply {
            moveTo(size * 0.5f, 0f)
            cubicTo(size - c, 0f, size, c, size, size * 0.5f)
            cubicTo(size, size - c, size - c, size, size * 0.5f, size)
            cubicTo(c, size, 0f, size - c, 0f, size * 0.5f)
            cubicTo(0f, c, c, 0f, size * 0.5f, 0f)
            close()
        }
    }

    fun drawableToSquircleBitmap(
        drawable: Drawable?,
        outputSizePx: Int = 224,
        innerPaddingRatio: Float = 0.07f
    ): ImageBitmap {
        val result = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val maskPath = createSquirclePath(outputSizePx.toFloat())
        canvas.drawPath(maskPath, bgPaint)

        val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }

        val contentBitmap = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
        val contentCanvas = Canvas(contentBitmap)

        if (drawable != null) {
            val inset = (outputSizePx * innerPaddingRatio).toInt()
            val safeDrawable = drawable.mutate()
            safeDrawable.setBounds(inset, inset, outputSizePx - inset, outputSizePx - inset)
            safeDrawable.draw(contentCanvas)
        } else {
            contentCanvas.drawColor(Color.LTGRAY)
        }

        val maskedLayer = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
        val maskedCanvas = Canvas(maskedLayer)
        maskedCanvas.drawPath(maskPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        maskedCanvas.drawBitmap(contentBitmap, 0f, 0f, clipPaint)

        canvas.drawBitmap(maskedLayer, 0f, 0f, null)

        contentBitmap.recycle()
        maskedLayer.recycle()

        return result.asImageBitmap()
    }
}
