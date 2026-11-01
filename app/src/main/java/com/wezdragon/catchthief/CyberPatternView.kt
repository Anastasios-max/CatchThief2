package com.wezdragon.catchthief

import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.pow
import kotlin.math.sqrt

class CyberPatternView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val COLOR_CYBER_CYAN = Color.parseColor("#00E5FF")
    private val COLOR_CYBER_RED = Color.parseColor("#FF2A4B")
    private val COLOR_DOT_BASE = Color.parseColor("#26384D")

    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    private val baseDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_DOT_BASE
        style = Paint.Style.FILL
    }

    private val activeDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CYBER_CYAN
        style = Paint.Style.FILL
        maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.SOLID)
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CYBER_CYAN
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CYBER_CYAN
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.SOLID)
    }

    private val dots = ArrayList<PointF>()
    private val selectedIndices = ArrayList<Int>()
    private var currentTouch: PointF? = null
    private var isErrorState = false

    var onPatternCompleteListener: ((String) -> Unit)? = null

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        dots.clear()
        // Υπολογισμός τετράγωνου πλέγματος ανεξάρτητα από aspect ratio
        val usableWidth = w.toFloat()
        val usableHeight = h.toFloat()
        val stepX = usableWidth / 4f
        val stepY = usableHeight / 4f

        for (row in 1..3) {
            for (col in 1..3) {
                dots.add(PointF(col * stepX, row * stepY))
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val currentColor = if (isErrorState) COLOR_CYBER_RED else COLOR_CYBER_CYAN
        linePaint.color = currentColor
        activeDotPaint.color = currentColor
        ringPaint.color = currentColor

        // 1. Γραμμές σύνδεσης
        if (selectedIndices.size > 1) {
            for (i in 0 until selectedIndices.size - 1) {
                val p1 = dots[selectedIndices[i]]
                val p2 = dots[selectedIndices[i + 1]]
                canvas.drawLine(p1.x, p1.y, p2.x, p2.y, linePaint)
            }
        }

        // 2. Γραμμή προς το δάχτυλο
        currentTouch?.let { touch ->
            if (selectedIndices.isNotEmpty() && !isErrorState) {
                val lastDot = dots[selectedIndices.last()]
                canvas.drawLine(lastDot.x, lastDot.y, touch.x, touch.y, linePaint)
            }
        }

        // 3. Σχεδίαση των 9 κουκκίδων
        for (i in dots.indices) {
            val dot = dots[i]
            val isSelected = selectedIndices.contains(i)

            if (isSelected) {
                canvas.drawCircle(dot.x, dot.y, 32f, ringPaint)
                canvas.drawCircle(dot.x, dot.y, 14f, activeDotPaint)
            } else {
                canvas.drawCircle(dot.x, dot.y, 10f, baseDotPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isErrorState) return false

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                clearPattern()
                currentTouch = PointF(event.x, event.y)
                checkDotHit(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                currentTouch = PointF(event.x, event.y)
                checkDotHit(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                currentTouch = null
                if (selectedIndices.isNotEmpty()) {
                    val patternString = selectedIndices.joinToString("")
                    onPatternCompleteListener?.invoke(patternString)
                }
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                clearPattern()
            }
        }
        return true
    }

    private fun checkDotHit(x: Float, y: Float) {
        // Μεγαλύτερη ακτίνα ανίχνευσης (75f) για να μην χάνει καμία κίνηση
        for (i in dots.indices) {
            val dot = dots[i]
            val dist = sqrt((x - dot.x).pow(2) + (y - dot.y).pow(2))
            if (dist < 75f && !selectedIndices.contains(i)) {
                selectedIndices.add(i)
                triggerHaptic()
                break
            }
        }
    }

    private fun triggerHaptic() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(25)
            }
        } catch (_: Exception) {}
    }

    fun showPatternError() {
        isErrorState = true
        invalidate()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 80, 50, 80), -1))
            }
        } catch (_: Exception) {}

        postDelayed({
            clearPattern()
            isErrorState = false
            invalidate()
        }, 500)
    }

    fun clearPattern() {
        selectedIndices.clear()
        currentTouch = null
        invalidate()
    }
}
