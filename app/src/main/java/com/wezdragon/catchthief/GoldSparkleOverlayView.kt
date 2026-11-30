package com.wezdragon.catchthief

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class GoldSparkleOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Spark(
        var xRatio: Float,
        var yRatio: Float,
        var radius: Float,
        var speedY: Float,
        var driftX: Float,
        var phase: Float
    )

    private val sparks = MutableList(32) { createSpark(randomY = true) }
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var pulsePhase = 0f

    private fun createSpark(randomY: Boolean): Spark {
        return Spark(
            xRatio = Random.nextFloat().coerceIn(0.10f, 0.90f),
            yRatio = if (randomY) Random.nextFloat().coerceIn(0.10f, 0.75f) else 0.72f,
            radius = Random.nextFloat() * 3.0f + 1.6f,
            speedY = Random.nextFloat() * 0.0020f + 0.0010f,
            driftX = (Random.nextFloat() - 0.5f) * 0.0012f,
            phase = Random.nextFloat() * (2f * PI.toFloat())
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return

        val centerX = w * 0.50f
        val centerY = h * 0.36f
        val glowRadius = w * 0.62f
        glowPaint.shader = RadialGradient(
            centerX,
            centerY,
            glowRadius,
            intArrayOf(
                Color.argb(58, 250, 204, 21),
                Color.argb(22, 45, 212, 191),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        pulsePhase += 0.035f
        val glowScale = 0.92f + 0.12f * sin(pulsePhase)
        val centerX = width * 0.50f
        val centerY = height * 0.36f
        val glowRadius = width * 0.62f * glowScale
        canvas.drawCircle(centerX, centerY, glowRadius, glowPaint)

        for (spark in sparks) {
            spark.yRatio -= spark.speedY
            spark.xRatio = (spark.xRatio + spark.driftX + sin(spark.phase) * 0.0005f)
                .coerceIn(0.08f, 0.92f)
            spark.phase += 0.07f

            if (spark.yRatio < 0.08f) {
                val fresh = createSpark(randomY = false)
                spark.xRatio = fresh.xRatio
                spark.yRatio = fresh.yRatio
                spark.radius = fresh.radius
                spark.speedY = fresh.speedY
                spark.driftX = fresh.driftX
                spark.phase = fresh.phase
            }

            val alpha = ((sin(spark.phase) * 0.35f + 0.65f) * 220f)
                .toInt()
                .coerceIn(45, 235)

            sparkPaint.color = Color.argb(alpha, 254, 240, 138)
            canvas.drawCircle(
                spark.xRatio * width,
                spark.yRatio * height,
                spark.radius,
                sparkPaint
            )
        }

        postInvalidateOnAnimation()
    }
}
