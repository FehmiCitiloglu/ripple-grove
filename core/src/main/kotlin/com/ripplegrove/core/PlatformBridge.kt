package com.ripplegrove.core

/**
 * Hardware and OS integration abstraction injected by the Android launcher (or headless test harness).
 * Ensures the game core never directly depends on Android framework or Google Mobile Ads classes.
 */
interface HapticFeedbackController {
    var isEnabled: Boolean
    fun performRingTick()
    fun performChannelConnected()
    fun performLevelVictory()
}

object NoOpHapticController : HapticFeedbackController {
    override var isEnabled: Boolean = true
    override fun performRingTick() {}
    override fun performChannelConnected() {}
    override fun performLevelVictory() {}
}
