package me.rerere.rikkahub.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import me.rerere.rikkahub.FloatingChatActivity

internal class OperationOverlay(private val service: RikkaAccessibilityService) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val dismiss = Runnable { clear() }
    private val reading = MutableStateFlow(false)
    suspend fun awaitResume() { reading.first { !it } }
    fun readingChat(id: String?, visible: Boolean) {
        if (id != owner) return
        reading.value = visible
        if (visible) handler.removeCallbacks(dismiss)
    }

    private var owner = ""
    private var question: String? = null
    private val params = WindowManager.LayoutParams(-2, -2,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END; y = dp(128) }
    private fun dp(n: Int) = (n * service.resources.displayMetrics.density).toInt()
    private val ball = TextView(service).apply {
        text = "🍉"
        textSize = 24f
        setPadding(dp(8), dp(6), dp(8), dp(6))
        contentDescription = "打开当前聊天小窗"
        setOnClickListener { openChat() }
        var down = 0f
        var origin = 0
        var dragged = false
        setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { down = event.rawY; origin = params.y; dragged = false }
                MotionEvent.ACTION_MOVE -> {
                    val delta = event.rawY - down
                    if (abs(delta) > dp(6)) dragged = true
                    if (dragged) {
                        params.y = (origin + delta.toInt()).coerceIn(0,
                            (resources.displayMetrics.heightPixels - height).coerceAtLeast(0))
                        wm.updateViewLayout(view, params)
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragged) view.performClick()
            }
            true
        }
    }

    private fun openChat() {
        if (owner.isEmpty()) return
        val intent = Intent(service, FloatingChatActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("conversationId", owner)
        service.startActivity(intent)
    }

    fun belongsTo(id: String) = owner == id

    fun show(id: String, pendingQuestion: String?) {
        if (owner.isNotEmpty() && owner != id) return
        owner = id
        handler.removeCallbacks(dismiss)
        if (!ball.isAttachedToWindow) wm.addView(ball, params)
        val shouldOpen = pendingQuestion != null && question != pendingQuestion
        question = pendingQuestion
        if (shouldOpen) openChat()
    }

    fun finish(id: String) {
        if (owner == id && !reading.value && question == null) handler.postDelayed(dismiss, 4500)
    }

    fun clear() {
        handler.removeCallbacks(dismiss)
        if (ball.isAttachedToWindow) wm.removeViewImmediate(ball)
        reading.value = false
        owner = ""
        question = null
    }
}
