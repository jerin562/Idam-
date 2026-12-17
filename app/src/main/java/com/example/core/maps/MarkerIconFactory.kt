package com.example.core.maps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import java.util.concurrent.ConcurrentHashMap

object MarkerIconFactory {
    private val cache = ConcurrentHashMap<String, BitmapDescriptor>()

    fun categoryPin(
        context: Context,
        category: String,
        isHiddenGem: Boolean,
        isSelected: Boolean
    ): BitmapDescriptor {
        val key = "pin_${category}_${isHiddenGem}_$isSelected"
        cache[key]?.let { return it }

        val density = context.resources.displayMetrics.density
        val sizePx = ((if (isSelected) 46 else 36) * density).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = sizePx / 2f
        val cy = sizePx * 0.44f
        val radius = sizePx * 0.34f

        val fillColor = when (category) {
            "Waterfalls" -> 0xFF0288D1.toInt()
            "Hills", "Viewpoints" -> 0xFF2E7658.toInt()
            "Beaches" -> 0xFF0097A7.toInt()
            "Forests & Nature", "Wildlife & Parks" -> 0xFF1B5E20.toInt()
            "Backwaters & Lakes", "Dams & Lakes" -> 0xFF00796B.toInt()
            "Forts & Palaces", "Heritage & Landmarks", "Religious Places" -> 0xFF8D6E63.toInt()
            "Caves & Nature" -> 0xFF5D4037.toInt()
            else -> 0xFF2E7658.toInt()
        }

        // Hidden gem outer amber ring or crisp white halo
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSelected) 0xFF173C32.toInt() else if (isHiddenGem) 0xFFE9A23B.toInt() else Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius + 3.2f * density, borderPaint)

        // Tail pointer
        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isSelected) 0xFF173C32.toInt() else if (isHiddenGem) 0xFFE9A23B.toInt() else Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, sizePx * 0.85f, 3.2f * density, tailPaint)

        // Main circle
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, fillPaint)

        // Category glyph inside pin
        val glyph = when (category) {
            "Waterfalls" -> "~"
            "Hills", "Viewpoints" -> "^"
            "Beaches" -> "≈"
            "Forests & Nature", "Wildlife & Parks" -> "*"
            "Backwaters & Lakes", "Dams & Lakes" -> "≈"
            "Forts & Palaces", "Heritage & Landmarks", "Religious Places" -> "◆"
            else -> if (isHiddenGem) "★" else "•"
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = radius * 1.15f
            typeface = Typeface.DEFAULT_BOLD
        }
        val yOffset = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(glyph, cx, yOffset, textPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap).also { cache[key] = it }
    }

    fun googlePlacePin(context: Context, isSelected: Boolean): BitmapDescriptor {
        val key = "gplace_$isSelected"
        cache[key]?.let { return it }

        val density = context.resources.displayMetrics.density
        val sizePx = ((if (isSelected) 40 else 30) * density).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx * 0.36f

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, r + 2.5f * density, bg)

        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD93025.toInt() }
        canvas.drawCircle(cx, cy, r, inner)

        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = r * 1.15f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("G", cx, cy - (txt.descent() + txt.ascent()) / 2f, txt)

        return BitmapDescriptorFactory.fromBitmap(bitmap).also { cache[key] = it }
    }

    fun clusterBadge(context: Context, count: Int, hasGems: Boolean): BitmapDescriptor {
        val bucketLabel = when {
            count >= 100 -> "99+"
            else -> count.toString()
        }
        val key = "cluster_${bucketLabel}_$hasGems"
        cache[key]?.let { return it }

        val density = context.resources.displayMetrics.density
        val sizePx = (44 * density).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasGems) 0xFFE9A23B.toInt() else 0xFFB6C7A5.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawOval(RectF(2f, 2f, sizePx - 2f, sizePx - 2f), outerRing)

        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF173C32.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, sizePx * 0.38f, core)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 13f * density
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(bucketLabel, cx, cy - (textPaint.descent() + textPaint.ascent()) / 2f, textPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap).also { cache[key] = it }
    }
}
