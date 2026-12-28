package com.example.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * 全 App 唯一的触感入口，只有两档轻触。
 *
 * 设计语言是清新、通透：触感是「手上有一下」，不是「被推了一下」。
 * 所以刻意不提供 LONG_PRESS / REJECT 这类重震，点击类操作也一律不震。
 */
class MiuHaptics(private val view: View) {

    /** 一格、一页、一个阈值：手势类动作的轻点。 */
    fun tick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** 完成一件事。 */
    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberMiuHaptics(): MiuHaptics {
    val view = LocalView.current
    return remember(view) { MiuHaptics(view) }
}
