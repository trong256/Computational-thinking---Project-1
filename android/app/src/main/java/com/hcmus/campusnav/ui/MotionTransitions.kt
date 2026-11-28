@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.hcmus.campusnav.ui

import android.animation.ValueAnimator
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlin.math.hypot

/**
 * Smooth decelerating easing without overshoot or bounce for POI morphs.
 */
val MorphDecelerateEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Test and accessibility override for reduced motion.
 */
val LocalReduceMotionOverride = compositionLocalOf<Boolean?> { null }

/**
 * Shared transition scopes provided by [CampusNavApp] so child destination
 * screens can participate in POI name morphs when hosted inside navigation,
 * while remaining optional for standalone screen tests.
 */
val LocalNavSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Returns true when reduced motion is requested via [LocalReduceMotionOverride]
 * or system animator settings.
 */
@Composable
fun rememberShouldReduceMotion(): Boolean {
    val override = LocalReduceMotionOverride.current
    if (override != null) return override

    val context = LocalContext.current
    val animatorsDisabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !ValueAnimator.areAnimatorsEnabled()
    val durationScale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return animatorsDisabled || durationScale <= 0f
}

/**
 * Stable shared-bounds key for morphing a POI name between the picker list
 * row and the in-picker confirmation card.
 */
data class PickerPoiMorphKey(
    val target: VoiceInputTarget,
    val poiId: String,
)

/**
 * Stable shared-bounds key for morphing a confirmed destination POI name into
 * [RouteConfirmationScreen].
 */
data class RoutePoiMorphKey(
    val target: VoiceInputTarget,
    val poiId: String,
)

/**
 * Distance-adaptive [BoundsTransform] scaling duration between 280ms and 350ms
 * with [MorphDecelerateEasing].
 */
fun poiMorphBoundsTransform(): BoundsTransform = BoundsTransform { initialBounds, targetBounds ->
    val dx = targetBounds.center.x - initialBounds.center.x
    val dy = targetBounds.center.y - initialBounds.center.y
    val distancePx = hypot(dx, dy)
    val durationMs = (280 + (70f * (distancePx / 900f).coerceIn(0f, 1f))).toInt()
    tween(
        durationMillis = durationMs,
        easing = MorphDecelerateEasing,
    )
}

/**
 * Purely decorative shared-bounds modifier for POI names. Returns [this]
 * unchanged when reduced motion is active or when transition scopes are absent.
 */
@Composable
fun Modifier.sharedPoiNameBounds(
    sharedScope: SharedTransitionScope?,
    animatedScope: AnimatedVisibilityScope?,
    key: Any,
    reduceMotion: Boolean,
): Modifier {
    if (reduceMotion || sharedScope == null || animatedScope == null) {
        return this
    }
    return with(sharedScope) {
        this@sharedPoiNameBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedScope,
            boundsTransform = poiMorphBoundsTransform(),
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
            ),
        )
    }
}
