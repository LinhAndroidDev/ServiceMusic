package com.example.serviceandroid.custom

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Small "now playing" indicator: vertical bars bouncing at different speeds.
 * Animates only while [isAnimating] is true and the view is attached and visible.
 */
class EqualizerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val bar = RectF()
    private var phase = 0f

    /** Each bar's speed, as cycles per animation loop, and starting offset. */
    private val speeds = floatArrayOf(2f, 3f, 1f, 2f)
    private val offsets = floatArrayOf(0f, 0.6f, 0.3f, 0.85f)

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1_600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    var isAnimating: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            updateAnimator()
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val count = speeds.size
        val gap = width / (count * 3f)
        val barWidth = (width - gap * (count - 1)) / count
        val radius = barWidth / 2
        for (i in 0 until count) {
            val level = if (isAnimating) {
                val wave = sin(2 * PI * (phase * speeds[i] + offsets[i])).toFloat()
                0.25f + 0.75f * (wave + 1) / 2
            } else {
                0.3f
            }
            val left = i * (barWidth + gap)
            bar.set(left, height * (1 - level), left + barWidth, height.toFloat())
            canvas.drawRoundRect(bar, radius, radius, paint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimator()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        updateAnimator()
    }

    private fun updateAnimator() {
        val shouldRun = isAnimating && isAttachedToWindow && isShown
        if (shouldRun && !animator.isStarted) animator.start()
        if (!shouldRun && animator.isStarted) animator.cancel()
    }
}
