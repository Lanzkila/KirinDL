package com.junkfood.seal.ui.common

import android.view.HapticFeedbackConstants
import android.view.View
import com.junkfood.seal.util.INTERACTION_HAPTIC_FEEDBACK
import com.junkfood.seal.util.PreferenceUtil.getBoolean

object HapticFeedback {
    fun View.slightHapticFeedback() {
        if (INTERACTION_HAPTIC_FEEDBACK.getBoolean()) {
            this.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun View.longPressHapticFeedback() {
        if (INTERACTION_HAPTIC_FEEDBACK.getBoolean()) {
            this.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}
