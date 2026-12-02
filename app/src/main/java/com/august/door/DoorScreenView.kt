package com.august.door

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

// ? seluruh ukuran dalam fraksi dari sisi terpendek layar karena resolusi panel belum diketahui
class DoorScreenView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val colorBg = ContextCompat.getColor(context, R.color.door_bg)
    private val colorDotOuter = ContextCompat.getColor(context, R.color.door_dot_outer)
    private val colorDotInner = ContextCompat.getColor(context, R.color.door_dot_inner)
    private val colorOutline = ContextCompat.getColor(context, R.color.door_outline)
    private val colorSkyTop = ContextCompat.getColor(context, R.color.door_sky_top)
    private val colorSkyHorizon = ContextCompat.getColor(context, R.color.door_sky_horizon)
    private val colorSeaHorizon = ContextCompat.getColor(context, R.color.door_sea_horizon)
    private val colorSeaBottom = ContextCompat.getColor(context, R.color.door_sea_bottom)
    private val colorAvatar = ContextCompat.getColor(context, R.color.door_avatar)
    private val colorMoon = ContextCompat.getColor(context, R.color.door_moon)
    private val colorCrater = ContextCompat.getColor(context, R.color.door_moon_crater)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val sparkle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private val clip = Path()
    private val box = RectF()
    private val bounds = Rect()

    private val hotelName = context.getString(R.string.hotel_name)
    private val roomNumber = context.getString(R.string.room_number)
    private val statusLabel = context.getString(R.string.status_label)
    private val servicesLabel = context.getString(R.string.services_label)
    private val avatarInitial = context.getString(R.string.avatar_initial)

    private var cx = 0f
    private var cy = 0f
    private var half = 0f // setengah sisi persegi
    private var r = 0f // radius lingkaran konten
    private var horizonY = 0f

    private var skyShader: Shader? = null
    private var seaShader: Shader? = null
    private var horizonShader: Shader? = null
    private var glowShader: Shader? = null

    init {
        contentDescription = "$hotelName $roomNumber"
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        cx = w / 2f
        cy = h / 2f
        half = min(w, h) / 2f
        r = half * CONTENT_RADIUS
        horizonY = cy + r * HORIZON_OFFSET

        clip.reset()
        clip.addCircle(cx, cy, r, Path.Direction.CW)

        skyShader = LinearGradient(0f, cy - r, 0f, horizonY, colorSkyTop, colorSkyHorizon, Shader.TileMode.CLAMP)
        seaShader = LinearGradient(0f, horizonY, 0f, cy + r, colorSeaHorizon, colorSeaBottom, Shader.TileMode.CLAMP)
        horizonShader = LinearGradient(
            cx - r, 0f, cx + r, 0f,
            intArrayOf(Color.TRANSPARENT, Color.argb(170, 255, 255, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
        glowShader = RadialGradient(
            cx, horizonY, r * 0.38f,
            intArrayOf(Color.argb(110, 255, 255, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP,
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(colorBg)
        if (half <= 0f) return

        drawDots(canvas, OUTER_COUNT, OUTER_RADIUS, OUTER_DOT, colorDotOuter)
        drawDots(canvas, INNER_COUNT, INNER_RADIUS, INNER_DOT, colorDotInner)
        drawScene(canvas)

        stroke.shader = null
        stroke.color = colorOutline
        stroke.strokeWidth = r * 0.012f
        canvas.drawCircle(cx, cy, r, stroke)

        drawAvatar(canvas)
        drawMoon(canvas)
        drawTexts(canvas)
    }

    private fun drawDots(canvas: Canvas, count: Int, radiusFraction: Float, dotFraction: Float, color: Int) {
        fill.shader = null
        fill.color = color
        val ring = half * radiusFraction
        val dot = half * dotFraction
        for (i in 0 until count) {
            // titik pertama tepat di atas, searah jarum jam
            val a = (-PI / 2 + 2 * PI * i / count).toFloat()
            canvas.drawCircle(cx + cos(a) * ring, cy + sin(a) * ring, dot, fill)
        }
    }

    private fun drawScene(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(clip)

        fill.shader = skyShader
        canvas.drawRect(cx - r, cy - r, cx + r, horizonY, fill)
        fill.shader = seaShader
        canvas.drawRect(cx - r, horizonY, cx + r, cy + r, fill)

        fill.shader = glowShader
        canvas.drawCircle(cx, horizonY, r * 0.38f, fill)

        stroke.shader = horizonShader
        stroke.strokeWidth = r * 0.006f
        canvas.drawLine(cx - r, horizonY, cx + r, horizonY, stroke)
        stroke.shader = null

        drawReflection(canvas)
        canvas.restore()
        fill.shader = null
    }

    // ? seed tetap agar pantulan identik setiap digambar; sebaran dan jumlah diestimasi dari gambar referensi
    private fun drawReflection(canvas: Canvas) {
        val rnd = Random(REFLECTION_SEED)
        val depth = cy + r - horizonY
        sparkle.strokeWidth = r * 0.006f
        repeat(REFLECTION_DASHES) {
            val t = rnd.nextFloat()
            val y = horizonY + t.pow(1.3f) * depth
            val spread = r * (0.03f + 0.22f * t)
            val x = cx + (rnd.nextFloat() + rnd.nextFloat() - 1f) * spread
            val len = r * (0.012f + 0.035f * rnd.nextFloat())
            val alpha = (210 * (1f - t * 0.75f) * (0.35f + 0.65f * rnd.nextFloat())).toInt()
            sparkle.color = Color.argb(alpha, 255, 255, 255)
            canvas.drawLine(x - len / 2, y, x + len / 2, y, sparkle)
        }
    }

    // TODO ganti inisial dengan foto penghuni bila sudah ada aset
    private fun drawAvatar(canvas: Canvas) {
        val ay = cy - r * 0.75f
        val ar = r * 0.115f
        fill.color = colorAvatar
        canvas.drawCircle(cx, ay, ar, fill)
        stroke.color = Color.argb(60, 255, 255, 255)
        stroke.strokeWidth = r * 0.008f
        canvas.drawCircle(cx, ay, ar, stroke)

        text.typeface = Typeface.DEFAULT_BOLD
        text.color = Color.WHITE
        text.textSize = ar * 1.1f
        canvas.drawText(avatarInitial, cx, baselineFor(ay), text)
    }

    private fun drawMoon(canvas: Canvas) {
        val my = cy - r * 0.363f
        val mr = r * 0.05f
        fill.color = colorMoon
        canvas.drawCircle(cx, my, mr, fill)
        fill.color = colorCrater
        canvas.drawCircle(cx - mr * 0.3f, my - mr * 0.25f, mr * 0.28f, fill)
        canvas.drawCircle(cx + mr * 0.35f, my + mr * 0.3f, mr * 0.2f, fill)
        canvas.drawCircle(cx + mr * 0.1f, my - mr * 0.55f, mr * 0.14f, fill)
    }

    private fun drawTexts(canvas: Canvas) {
        text.color = Color.WHITE

        text.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        text.textSize = r * 0.115f
        canvas.drawText(hotelName, cx, baselineFor(cy - r * 0.18f), text)

        // ? bobot normal dipilih; gambar referensi terlihat reguler-tipis, font Inter tidak dibundel
        text.textSize = r * 0.5f
        canvas.drawText(roomNumber, cx, baselineFor(cy + r * 0.21f), text)

        drawStatusRow(canvas, cy + r * 0.68f)
    }

    private fun drawStatusRow(canvas: Canvas, rowY: Float) {
        val size = r * 0.085f
        val pad = r * 0.05f
        val gap = r * 0.04f
        val baseline = baselineFor(rowY, size)

        text.textSize = size
        text.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        val statusW = text.measureText(statusLabel)
        text.typeface = Typeface.DEFAULT_BOLD
        val servicesW = text.measureText(servicesLabel)

        val pillW = servicesW + 2 * pad
        val total = statusW + gap + pillW
        val left = cx - total / 2f

        text.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        text.color = Color.WHITE
        canvas.drawText(statusLabel, left + statusW / 2f, baseline, text)

        val pillH = r * 0.185f
        box.set(left + statusW + gap, rowY - pillH / 2f, left + total, rowY + pillH / 2f)
        fill.color = Color.WHITE
        canvas.drawRoundRect(box, r * 0.05f, r * 0.05f, fill)

        text.typeface = Typeface.DEFAULT_BOLD
        text.color = Color.BLACK
        canvas.drawText(servicesLabel, box.centerX(), baseline, text)
    }

    /** Baseline agar tinggi huruf kapital terpusat vertikal di [centerY]; memakai ukuran teks paint saat ini. */
    private fun baselineFor(centerY: Float, size: Float = text.textSize): Float {
        val saved = text.textSize
        text.textSize = size
        text.getTextBounds("H", 0, 1, bounds)
        text.textSize = saved
        return centerY - bounds.exactCenterY()
    }

    private companion object {
        // ? jumlah titik dan radius dihitung dari gambar referensi 806x774; kalibrasi ulang setelah render pertama
        const val OUTER_COUNT = 36
        const val OUTER_RADIUS = 0.872f
        const val OUTER_DOT = 0.032f
        const val INNER_COUNT = 32
        const val INNER_RADIUS = 0.726f
        const val INNER_DOT = 0.030f
        const val CONTENT_RADIUS = 0.59f
        const val HORIZON_OFFSET = -0.03f
        const val REFLECTION_SEED = 7
        const val REFLECTION_DASHES = 170
    }
}
