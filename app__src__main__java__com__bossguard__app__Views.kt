package com.bossguard.app

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/** Dark green background with soft glowing orbs. */
class GlowBackground(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFF03120F.toInt(), 0xFF020A0A.toInt(), 0xFF010505.toInt()),
            null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, p)
        glow(c, w * 0.5f, h * 0.28f, w * 0.95f, 0x5535E58F)
        glow(c, 0f, h * 0.75f, w * 0.75f, 0x3326A87A)
        glow(c, w, h * 0.55f, w * 0.65f, 0x2235E58F)
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, col: Int) {
        p.shader = RadialGradient(x, y, r, col, 0x00000000, Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
    }
}

/** Big glowing glass ring with a shield in the middle. */
class ShieldView(ctx: Context) : View(ctx) {

    var on: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    private fun a(c: Int, alpha: Int) = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f
        val col = if (on) Color.parseColor("#35E58F") else Color.parseColor("#FF6B6B")

        fill.shader = RadialGradient(
            cx, cy, r,
            intArrayOf(a(col, 80), a(col, 24), 0x00000000),
            floatArrayOf(0.35f, 0.75f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(cx, cy, r, fill)
        fill.shader = null

        ring.maskFilter = BlurMaskFilter(r * 0.04f, BlurMaskFilter.Blur.NORMAL)
        ring.strokeWidth = r * 0.05f
        ring.color = a(col, 230)
        c.drawCircle(cx, cy, r * 0.72f, ring)
        ring.strokeWidth = r * 0.025f
        ring.color = a(col, 160)
        c.drawCircle(cx, cy, r * 0.58f, ring)

        ring.maskFilter = null
        ring.strokeWidth = r * 0.012f
        ring.color = a(Color.WHITE, 120)
        c.drawCircle(cx, cy, r * 0.50f, ring)

        fill.color = a(Color.WHITE, 22)
        c.drawCircle(cx, cy, r * 0.48f, fill)

        val w = r * 0.30f
        val top = cy - r * 0.34f
        val bot = cy + r * 0.36f
        val path = Path()
        path.moveTo(cx, top)
        path.lineTo(cx + w, top + r * 0.10f)
        path.lineTo(cx + w, cy + r * 0.02f)
        path.quadTo(cx + w, cy + r * 0.24f, cx, bot)
        path.quadTo(cx - w, cy + r * 0.24f, cx - w, cy + r * 0.02f)
        path.lineTo(cx - w, top + r * 0.10f)
        path.close()
        fill.color = a(col, 60)
        c.drawPath(path, fill)
        ring.maskFilter = BlurMaskFilter(r * 0.02f, BlurMaskFilter.Blur.NORMAL)
        ring.strokeWidth = r * 0.03f
        ring.color = col
        c.drawPath(path, ring)
        ring.maskFilter = null

        txt.color = col
        txt.textSize = r * 0.10f
        c.drawText("PROTECTION", cx, cy - r * 0.02f, txt)
        c.drawText(if (on) "ACTIVE" else "OFF", cx, cy + r * 0.11f, txt)
    }
}

/** Simple line icons for the bottom bar (no emoji). */
class NavIcon(ctx: Context, private val kind: Int) : View(ctx) {

    var color: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val s = minOf(w, h)
        val ox = (w - s) / 2f
        val oy = (h - s) / 2f
        p.color = color
        p.strokeWidth = s * 0.085f
        fun x(v: Float) = ox + v * s
        fun y(v: Float) = oy + v * s
        val path = Path()
        when (kind) {
            0 -> {
                path.moveTo(x(0.12f), y(0.48f)); path.lineTo(x(0.5f), y(0.14f)); path.lineTo(x(0.88f), y(0.48f))
                path.moveTo(x(0.24f), y(0.42f)); path.lineTo(x(0.24f), y(0.86f))
                path.lineTo(x(0.76f), y(0.86f)); path.lineTo(x(0.76f), y(0.42f))
                c.drawPath(path, p)
            }
            1 -> {
                path.moveTo(x(0.08f), y(0.55f)); path.lineTo(x(0.30f), y(0.55f)); path.lineTo(x(0.42f), y(0.22f))
                path.lineTo(x(0.58f), y(0.80f)); path.lineTo(x(0.70f), y(0.45f)); path.lineTo(x(0.92f), y(0.45f))
                c.drawPath(path, p)
            }
            2 -> {
                path.moveTo(x(0.5f), y(0.10f)); path.lineTo(x(0.84f), y(0.22f)); path.lineTo(x(0.84f), y(0.50f))
                path.quadTo(x(0.84f), y(0.78f), x(0.5f), y(0.92f))
                path.quadTo(x(0.16f), y(0.78f), x(0.16f), y(0.50f)); path.lineTo(x(0.16f), y(0.22f))
                path.close()
                c.drawPath(path, p)
            }
            else -> {
                c.drawCircle(x(0.5f), y(0.5f), s * 0.24f, p)
                for (i in 0 until 8) {
                    val a = (i * Math.PI / 4).toFloat()
                    c.drawLine(
                        x(0.5f) + cos(a) * s * 0.24f, y(0.5f) + sin(a) * s * 0.24f,
                        x(0.5f) + cos(a) * s * 0.40f, y(0.5f) + sin(a) * s * 0.40f, p
                    )
                }
            }
        }
    }
}
