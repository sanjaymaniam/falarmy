package com.foss.clock.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Optional Accessibility Service that dismisses the system Power Off / Restart
 * menu whenever an alarm is actively ringing, preventing accidental or deliberate
 * power-off silencing while keeping normal phone use untouched.
 */
class PowerMenuGuardService : AccessibilityService() {

    private var lastDismissedAtMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!AlarmForegroundService.ringingState.value.isRinging) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg != "com.android.systemui" && pkg != "android") return

        val className = event.className?.toString().orEmpty()
        val isGlobalActionsClass =
            className.contains("GlobalActions", ignoreCase = true) ||
                className.contains("PowerMenu", ignoreCase = true)

        val hasPowerMenuText = containsPowerMenuKeywords(rootInActiveWindow) ||
            event.text.any { cs ->
                val t = cs?.toString().orEmpty()
                t.contains("Power off", ignoreCase = true) ||
                    t.contains("Restart", ignoreCase = true)
            }

        if (isGlobalActionsClass || hasPowerMenuText) {
            val now = System.currentTimeMillis()
            if (now - lastDismissedAtMs < 400L) return
            lastDismissedAtMs = now

            performGlobalAction(GLOBAL_ACTION_BACK)
            AlarmForegroundService.sendAction(
                this,
                AlarmForegroundService.ACTION_BRING_TO_FRONT
            )
        }
    }

    override fun onInterrupt() = Unit

    private fun containsPowerMenuKeywords(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (text.equals("Power off", ignoreCase = true) ||
            text.equals("Restart", ignoreCase = true) ||
            desc.equals("Power off", ignoreCase = true) ||
            desc.equals("Restart", ignoreCase = true)
        ) {
            return true
        }
        for (i in 0 until node.childCount) {
            if (containsPowerMenuKeywords(node.getChild(i))) return true
        }
        return false
    }
}
