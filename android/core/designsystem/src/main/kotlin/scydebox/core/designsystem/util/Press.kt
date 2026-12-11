package scydebox.core.designsystem.util

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import scydebox.core.designsystem.theme.ScydeMotion
import scydebox.core.designsystem.theme.ScydeTheme

/** `press` motion token: scale → 0.96 with a spring, applied in the graphics layer only. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) ScydeMotion.PRESS_SCALE else 1f,
        animationSpec = ScydeMotion.press(ScydeTheme.reduceMotion),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
