package com.voiceride.ai

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * The assistant's "face": a glowing circle with ripples and sound bars.
 * Green means ready, amber means setup is needed. The bars dance while it speaks.
 */
class OrbView(context: Context) : View(context) {

    var ready = false
        set(value) {
            field = value
            shader = null
            invalidate()
        }
    var speaking = false

    private var phase = 0f
    private var shader: Shader? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2400
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        shader = null
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val max = min(width, height) / 2f
        val core = max * 0.56f
        val main = if (ready) Color.rgb(34, 197, 140) else Color.rgb(245, 166, 35)
        val deep = if (ready) Color.rgb(10, 110, 100) else Color.rgb(170, 90, 10)

        // Ripples moving outwards.
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max * 0.02f
        for (i in 0 until 3) {
            val p = (phase + i / 3f) % 1f
            paint.color = main
            paint.alpha = ((1f - p) * 150).toInt()
            canvas.drawCircle(cx, cy, core + (max - core) * p, paint)
        }

        paint.style = Paint.Style.FILL
        paint.alpha = 255
        paint.shader = shader ?: RadialGradient(
            cx, cy - core * 0.4f, core * 1.6f, main, deep, Shader.TileMode.CLAMP
        ).also { shader = it }
        val breathe = 1f + 0.03f * sin(phase * 2 * PI).toFloat()
        canvas.drawCircle(cx, cy, core * breathe, paint)

        // Sound bars.
        paint.shader = null
        paint.color = Color.WHITE
        val barWidth = core * 0.11f
        val gap = core * 0.21f
        val strength = if (speaking) 0.55f else 0.16f
        val speed = if (speaking) 4 else 1
        for (i in -2..2) {
            val wave = abs(sin((phase * speed + i * 0.17f) * 2 * PI)).toFloat()
            val half = core * (0.09f + strength * wave * (1f - abs(i) * 0.2f))
            val x = cx + i * gap
            canvas.drawRoundRect(
                x - barWidth / 2, cy - half, x + barWidth / 2, cy + half,
                barWidth / 2, barWidth / 2, paint
            )
        }
    }
}
