package scydebox.core.designsystem.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

/**
 * DESIGN.md §6. Feature modules never write `tween(…)`/`spring(…)` numbers themselves.
 * Every spec has a reduced-motion variant; Compose already honours ANIMATOR_DURATION_SCALE == 0.
 */
object ScydeMotion {
    val EaseOutCubic: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
    val EaseOutQuart: Easing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

    const val PRESS_SCALE = 0.96f
    const val ENTER_MS = 220
    const val ENTER_STAGGER_MS = 30
    const val ENTER_MAX_STAGGERED = 6
    val EnterOffset = 8.dp
    const val PAGE_MS = 280
    const val DATA_MS = 500
    const val ACCENT_SHIFT_MS = 600
    const val HOLD_CONFIRM_MS = 800

    /** Max simultaneous infinite animations on one screen. */
    const val MAX_INFINITE = 2

    fun <T> press(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.7f, stiffness = 900f)

    fun <T> toggle(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.8f, stiffness = 600f)

    fun <T> enter(reduced: Boolean = false, index: Int = 0): FiniteAnimationSpec<T> =
        if (reduced) {
            snap()
        } else {
            tween(
                durationMillis = ENTER_MS,
                delayMillis = ENTER_STAGGER_MS * index.coerceIn(0, ENTER_MAX_STAGGERED - 1),
                easing = EaseOutCubic,
            )
        }

    fun <T> page(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(PAGE_MS, easing = EaseOutCubic)

    /** Data never overshoots: gauges, numbers and bars must not "bounce". */
    fun <T> data(reduced: Boolean = false): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(DATA_MS, easing = EaseOutQuart)

    fun <T> accentShift(reduced: Boolean = false): AnimationSpec<T> =
        if (reduced) snap() else tween(ACCENT_SHIFT_MS, easing = EaseOutCubic)

    fun <T> holdConfirm(): FiniteAnimationSpec<T> = tween(HOLD_CONFIRM_MS, easing = androidx.compose.animation.core.LinearEasing)
}
