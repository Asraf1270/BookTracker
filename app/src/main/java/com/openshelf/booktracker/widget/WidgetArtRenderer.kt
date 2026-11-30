package com.openshelf.booktracker.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.graphics.ColorUtils
import java.io.File

/**
 * Renders crisp, anti-aliased bitmaps for the Jetpack Glance widget so progress
 * rings, book covers, progress bars, and activity strips match the app's
 * Quill & Ink aesthetic at full resolution across all Android versions.
 */
object WidgetArtRenderer {

    fun renderProgressRing(
        progress: Float,
        isDark: Boolean,
        sizePx: Int = 156,
        strokePx: Float = 14f
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inset = strokePx / 2f + 4f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        val trackColor = if (isDark) 0xFF3A3246.toInt() else 0xFFE6DEC9.toInt()
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            strokeCap = Paint.Cap.ROUND
            color = trackColor
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val startColor = if (isDark) 0xFFCEB8EE.toInt() else 0xFF4C2D6E.toInt()
            val endColor = if (isDark) 0xFFF2C36B.toInt() else 0xFFD9A441.toInt()
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val sweepShader = SweepGradient(
                cx,
                cy,
                intArrayOf(startColor, endColor, startColor),
                floatArrayOf(0f, 0.75f, 1f)
            )
            val matrix = android.graphics.Matrix().apply {
                postRotate(-90f, cx, cy)
            }
            sweepShader.setLocalMatrix(matrix)

            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
                shader = sweepShader
            }
            val sweepAngle = (clamped * 360f).coerceAtLeast(10f)
            canvas.drawArc(rect, -90f, sweepAngle, false, arcPaint)
        }

        return bitmap
    }

    fun renderLinearProgress(
        progress: Float,
        isDark: Boolean,
        widthPx: Int = 360,
        heightPx: Int = 16
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = heightPx / 2f

        val trackColor = if (isDark) 0xFF3A3246.toInt() else 0xFFE5DDD0.toInt()
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = trackColor
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
            radius,
            radius,
            trackPaint
        )

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            val startColor = if (isDark) 0xFFCEB8EE.toInt() else 0xFF4C2D6E.toInt()
            val endColor = if (isDark) 0xFFF2C36B.toInt() else 0xFFD9A441.toInt()
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f,
                    0f,
                    fillWidth,
                    0f,
                    startColor,
                    endColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(
                RectF(0f, 0f, fillWidth, heightPx.toFloat()),
                radius,
                radius,
                fillPaint
            )
        }

        return bitmap
    }

    fun renderBookCover(
        coverColor: Long,
        coverImageUri: String?,
        isDark: Boolean,
        widthPx: Int = 108,
        heightPx: Int = 156
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bounds = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val radius = 18f

        val clipPath = Path().apply {
            addRoundRect(bounds, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val decoded = decodeSampledCover(coverImageUri, widthPx, heightPx)
        if (decoded != null) {
            val srcAspect = decoded.width.toFloat() / decoded.height.toFloat().coerceAtLeast(1f)
            val dstAspect = widthPx.toFloat() / heightPx.toFloat()
            val srcRect = if (srcAspect > dstAspect) {
                val cropW = (decoded.height * dstAspect).toInt()
                val left = (decoded.width - cropW) / 2
                android.graphics.Rect(left, 0, left + cropW, decoded.height)
            } else {
                val cropH = (decoded.width / dstAspect).toInt()
                val top = (decoded.height - cropH) / 2
                android.graphics.Rect(0, top, decoded.width, top + cropH)
            }
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(decoded, srcRect, bounds, imgPaint)
            decoded.recycle()
        } else {
            val baseColor = coverColor.toInt()
            val deepColor = ColorUtils.blendARGB(baseColor, 0xFF000000.toInt(), 0.28f)
            val lightColor = ColorUtils.blendARGB(baseColor, 0xFFFFFFFF.toInt(), 0.14f)

            val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    widthPx.toFloat(),
                    heightPx.toFloat(),
                    lightColor,
                    deepColor,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds, coverPaint)

            // Subtle book spine crease on the left
            val spinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x33000000
            }
            canvas.drawRect(0f, 0f, widthPx * 0.14f, heightPx.toFloat(), spinePaint)

            val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x26FFFFFF
                strokeWidth = 2f
            }
            canvas.drawLine(
                widthPx * 0.15f,
                0f,
                widthPx * 0.15f,
                heightPx.toFloat(),
                highlightPaint
            )

            // Decorative antique-gold editorial rule near top & bottom
            val foilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xB8F2C36B.toInt()
                strokeWidth = 2.5f
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(
                widthPx * 0.26f,
                heightPx * 0.26f,
                widthPx * 0.82f,
                heightPx * 0.26f,
                foilPaint
            )
            canvas.drawLine(
                widthPx * 0.26f,
                heightPx * 0.34f,
                widthPx * 0.64f,
                heightPx * 0.34f,
                foilPaint
            )
        }

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = if (isDark) 0x33FFFFFF else 0x22000000
        }
        canvas.drawRoundRect(
            RectF(1f, 1f, widthPx - 1f, heightPx - 1f),
            radius,
            radius,
            borderPaint
        )

        return bitmap
    }

    fun renderWeekStrip(
        dayPages: List<Int>,
        isDark: Boolean,
        cellPx: Int = 26,
        gapPx: Int = 10
    ): Bitmap {
        val count = dayPages.size.coerceAtLeast(1)
        val widthPx = count * cellPx + (count - 1) * gapPx
        val heightPx = cellPx
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = 7f

        val emptyColor = if (isDark) 0xFF2F283A.toInt() else 0xFFE6DFD3.toInt()
        val level1 = if (isDark) 0xFF0E4429.toInt() else 0xFF9BE9A8.toInt()
        val level2 = if (isDark) 0xFF006D32.toInt() else 0xFF40C463.toInt()
        val level3 = if (isDark) 0xFF26A641.toInt() else 0xFF30A14E.toInt()
        val level4 = if (isDark) 0xFF39D353.toInt() else 0xFF216E39.toInt()
        val todayBorder = if (isDark) 0xFFF2C36B.toInt() else 0xFF4C2D6E.toInt()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = todayBorder
        }

        dayPages.forEachIndexed { index, pages ->
            val left = index * (cellPx + gapPx).toFloat()
            val rect = RectF(left, 0f, left + cellPx, cellPx.toFloat())
            fillPaint.color = when {
                pages <= 0 -> emptyColor
                pages < 10 -> level1
                pages < 30 -> level2
                pages < 60 -> level3
                else -> level4
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            if (index == dayPages.lastIndex) {
                val insetRect = RectF(
                    left + 1.5f,
                    1.5f,
                    left + cellPx - 1.5f,
                    cellPx - 1.5f
                )
                canvas.drawRoundRect(insetRect, radius, radius, strokePaint)
            }
        }

        return bitmap
    }

    private fun decodeSampledCover(path: String?, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var inSampleSize = 1
            if (opts.outHeight > reqHeight || opts.outWidth > reqWidth) {
                val halfH = opts.outHeight / 2
                val halfW = opts.outWidth / 2
                while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        }.getOrNull()
    }
}
