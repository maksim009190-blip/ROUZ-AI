package com.rouzai.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * User-enabled accessibility entry point.
 * Gesture execution is intentionally not automated; future actions must be explicitly requested by the user.
 */
class RouzGestureService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No key logging, text collection, or automatic interaction.
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }
}
