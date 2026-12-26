package com.hiapps.hinotes.ui.transition

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** The label `AnimatedContent` reports in profiling; any string will do. */
private const val TransitionLabel = "SharedAxis"

/**
 * Page transition: Material 3 Shared Axis (30 dp of horizontal travel) with a Fade Through handoff
 * (the old page fades out first, the new page fades in after a delay).
 *
 * Specs:
 * - shared axis travel 440 ms, emphasized easing cubic-bezier(0.2, 0, 0, 1), 30 dp;
 * - fade out 154 ms (linear), fade in 286 ms (delayed by 154 ms, linear), 440 ms in total.
 */
object SharedAxisDefaults {
    const val TransitionMillis: Int = 440
    const val FadeOutMillis: Int = 154
    const val FadeInMillis: Int = 286
    val Distance: Dp = 30.dp
    val EmphasizedEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Slide: TweenSpec<IntOffset> = tween(TransitionMillis, easing = EmphasizedEasing)
    val FadeThroughOut: TweenSpec<Float> = tween(FadeOutMillis, easing = LinearEasing)
    val FadeThroughIn: TweenSpec<Float> =
        tween(FadeInMillis, delayMillis = FadeOutMillis, easing = LinearEasing)
}

/**
 * Builds the transition of one page change, for `AnimatedContent`'s `transitionSpec` or a NavHost's
 * `enterTransition` and friends.
 *
 * - Forward ([forward] = true): the new page slides in from [distancePx] on the right and fades in,
 *   while the old page slides out to the left and fades out.
 * - Backward ([forward] = false): the same pair, mirrored.
 */
fun sharedAxisTransition(forward: Boolean, distancePx: Int): ContentTransform {
    val shift = if (forward) distancePx else -distancePx
    return (
        slideInHorizontally(SharedAxisDefaults.Slide) { shift } +
            fadeIn(SharedAxisDefaults.FadeThroughIn)
        ) togetherWith (
        slideOutHorizontally(SharedAxisDefaults.Slide) { -shift } +
            fadeOut(SharedAxisDefaults.FadeThroughOut)
        )
}

/**
 * Full-screen page container: on every page change it decides the direction from [depth] and plays
 * the shared-axis travel with the fade-through handoff.
 *
 * The container first paints an opaque background (default [MaterialTheme.colorScheme.surface]), so
 * the moment the two pages hand over never shows the content underneath or the window's black.
 *
 * @param targetState the page identity currently shown.
 * @param depth page depth map; a larger value is deeper. A target at the same depth as the current
 *   page or deeper counts as forward (a same-level switch included); a shallower one is backward.
 * @param modifier applied to the outer `AnimatedContent`; it is followed by
 *   `.fillMaxSize().background(backgroundColor)`, so padding passed in here applies outermost.
 * @param distance shared-axis travel distance, [SharedAxisDefaults.Distance] by default.
 * @param backgroundColor background painted underneath during the handoff.
 * @param content page content; its argument is the [targetState] value.
 */
@Composable
fun <S> SharedAxisAnimatedContent(
    targetState: S,
    depth: (S) -> Int = { 0 },
    modifier: Modifier = Modifier,
    distance: Dp = SharedAxisDefaults.Distance,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable (S) -> Unit,
) {
    val distancePx = with(LocalDensity.current) { distance.roundToPx() }
    AnimatedContent(
        targetState = targetState,
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor),
        transitionSpec = {
            sharedAxisTransition(
                forward = depth(targetState) >= depth(initialState),
                distancePx = distancePx,
            )
        },
        label = TransitionLabel,
        content = { state -> content(state) },
    )
}
