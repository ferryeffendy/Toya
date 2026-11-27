package com.example.util

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

@Composable
fun rememberHapticFeedback(): (Int) -> Unit {
    val view = LocalView.current
    return remember(view) {
        { feedbackType ->
            try {
                view.performHapticFeedback(feedbackType)
            } catch (_: Exception) {}
        }
    }
}
