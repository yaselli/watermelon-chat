package me.rerere.rikkahub

import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager

/** Show the regular themed chat in a bounded activity even on devices without freeform launch. */
class FloatingChatActivity : RouteActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
        setFinishOnTouchOutside(true)
        sizeWindow()
    }

    override fun onStart() {
        super.onStart()
        me.rerere.rikkahub.service.RikkaAccessibilityService.instance?.operationOverlay
            ?.readingChat(intent.getStringExtra("conversationId"), true)
    }

    override fun onStop() {
        me.rerere.rikkahub.service.RikkaAccessibilityService.instance?.operationOverlay
            ?.readingChat(intent.getStringExtra("conversationId"), false)
        super.onStop()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        sizeWindow()
    }

    private fun sizeWindow() {
        val metrics = resources.displayMetrics
        window.setGravity(Gravity.TOP or Gravity.END)
        window.attributes = window.attributes.apply {
            width = (metrics.widthPixels * 0.78f).toInt()
            height = (metrics.heightPixels * 0.65f).toInt()
            y = (metrics.heightPixels * 0.06f).toInt()
        }
    }
}
