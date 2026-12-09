package com.voiceride.ai

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import kotlin.math.abs

/**
 * The round speaker button that floats over a ride app. Green: speaking is on. Red: off.
 * Grey: quiet because of a trip. A tap presses it, holding it reads the screen, and it can be
 * dragged out of the way. An accessibility overlay needs no extra permission.
 */
@SuppressLint("ViewConstructor")
class SpeakerButton(
    private val service: AccessibilityService,
    private val onTap: () -> Unit,
    private val onHold: () -> Unit,
) : ImageView(service) {

    enum class State { ON, OFF, TRIP }

    private val windows = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val size = dp(64)
    private val place = WindowManager.LayoutParams(
        size,
        size,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = dp(8)
        y = service.resources.displayMetrics.heightPixels / 3
    }
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var dragged = false

    var attached = false
        private set

    init {
        setPadding(dp(14), dp(14), dp(14), dp(14))
        elevation = dp(6).toFloat()
        show(State.ON)
    }

    fun show(state: State) {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                when (state) {
                    State.ON -> Color.rgb(22, 163, 112)
                    State.OFF -> Color.rgb(220, 55, 55)
                    State.TRIP -> Color.rgb(110, 120, 130)
                },
            )
            setStroke(dp(2), Color.WHITE)
        }
        setImageResource(if (state == State.ON) R.drawable.ic_speaker else R.drawable.ic_speaker_off)
        contentDescription = service.getString(R.string.speaker_button)
    }

    fun attach() {
        if (attached) return
        windows.addView(this, place)
        attached = true
    }

    fun detach() {
        if (!attached) return
        windows.removeView(this)
        attached = false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                startX = place.x
                startY = place.y
                dragged = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val slop = ViewConfiguration.get(context).scaledTouchSlop
                // A shaky finger in a car should still count as a tap.
                if (!dragged && abs(dx) < slop * 2 && abs(dy) < slop * 2) return true
                dragged = true
                place.x = startX + dx.toInt()
                place.y = startY + dy.toInt()
                if (attached) windows.updateViewLayout(this, place)
            }
            MotionEvent.ACTION_UP -> if (!dragged) {
                if (event.eventTime - event.downTime >= HOLD_MS) onHold() else performClick()
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onTap()
        return true
    }

    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).toInt()

    private companion object {
        const val HOLD_MS = 800L
    }
}
