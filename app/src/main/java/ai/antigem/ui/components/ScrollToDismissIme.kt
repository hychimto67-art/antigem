package ai.antigem.ui.components

import android.os.SystemClock
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** Two scrolls further apart than this (ms) are two gestures. */
private const val GESTURE_GAP_MS = 400L

/**
 * Dismisses the keyboard when the user drags a list by hand (at least [threshold], 10 dp by default).
 *
 * Only `NestedScrollSource.UserInput` counts, so a list that scrolls itself while an AI streams text never hides the
 * keyboard. At most one hide per gesture (a gesture ends after [GESTURE_GAP_MS] without dragging), and only while the
 * keyboard is really open (`ime.bottom > 0`). The scroll is never consumed: returning Offset.Zero leaves the list's own
 * scroll, fling and bounce untouched.
 */
@Composable
fun rememberDismissImeOnScroll(threshold: Dp = 10.dp): Modifier {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    return remember(keyboard, focusManager, density, imeInsets, threshold) {
        val thresholdPx = with(density) { threshold.toPx() }
        val connection = object : NestedScrollConnection {
            private var accumulated = 0f
            private var dismissedThisGesture = false
            private var lastDragAt = 0L

            fun track(dy: Float) {
                if (dy == 0f) return
                val now = SystemClock.uptimeMillis()
                if (now - lastDragAt > GESTURE_GAP_MS) {
                    accumulated = 0f
                    dismissedThisGesture = false
                }
                lastDragAt = now
                if (dismissedThisGesture) return
                accumulated += abs(dy)
                if (accumulated < thresholdPx) return
                accumulated = 0f
                if (imeInsets.getBottom(density) > 0) {
                    dismissedThisGesture = true
                    keyboard?.hide()
                    focusManager.clearFocus()
                }
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) track(available.y)
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) track(available.y + consumed.y)
                return Offset.Zero
            }
        }
        Modifier.nestedScroll(connection)
    }
}
