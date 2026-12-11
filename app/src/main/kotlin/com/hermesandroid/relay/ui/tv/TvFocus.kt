package com.hermesandroid.relay.ui.tv

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * True when the app is running on a television form-factor device (D-pad
 * navigation, no reliable touch). Provided by MainActivity based on
 * UiModeManager / leanback feature detection. Defaults to false on phones
 * and tablets, where every TV-specific affordance stays dormant.
 */
val LocalIsTvUi = compositionLocalOf { false }

/**
 * Strongly visible focus ring for D-pad/remote navigation.
 *
 * Compose Material's default focus indication is a low-alpha overlay that is
 * effectively invisible from ten feet away on a TV, which made the connection
 * wizard look "frozen" to a remote even while focus was actually moving.
 * This modifier draws a solid primary-colored rounded border around the
 * element whenever it holds focus.
 *
 * Safe on touch devices: focus only appears during keyboard/D-pad traversal,
 * so phone/tablet users never see it.
 */
fun Modifier.tvFocusRing(): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val ringColor = MaterialTheme.colorScheme.primary
    this
        .onFocusChanged { state -> focused = state.isFocused }
        .drawWithContent {
            drawContent()
            if (focused) {
                val strokeWidth = 3.dp.toPx()
                val inset = strokeWidth / 2
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = strokeWidth),
                )
            }
        }
}

/**
 * Requests focus for this element on TV once [keys] settle, so a remote user
 * always lands on the primary action of a screen without hunting for the
 * first focusable. No-op on phone/tablet (LocalIsTvUi false).
 *
 * The request is guarded with runCatching: requesting focus on a node that
 * is not currently focusable (e.g. a disabled button) throws, and a step
 * entering composition before its data is ready must not crash the wizard.
 */
fun Modifier.tvAutoFocus(vararg keys: Any?): Modifier = composed {
    val focusRequester = remember { FocusRequester() }
    val isTv = LocalIsTvUi.current
    LaunchedEffect(isTv, *keys) {
        if (isTv) {
            runCatching { focusRequester.requestFocus() }
        }
    }
    this.focusRequester(focusRequester)
}
