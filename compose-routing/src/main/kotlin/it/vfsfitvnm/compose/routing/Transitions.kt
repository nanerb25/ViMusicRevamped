package it.vfsfitvnm.compose.routing

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.tween

@ExperimentalAnimationApi
val defaultStacking = ContentTransform(
    initialContentExit = fadeOut(tween(140)),
    targetContentEnter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
    targetContentZIndex = 1f
)

@ExperimentalAnimationApi
val defaultUnstacking = ContentTransform(
    initialContentExit = fadeOut(tween(150)),
    targetContentEnter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)),
    targetContentZIndex = 1f
)

@ExperimentalAnimationApi
val defaultStill = ContentTransform(
    initialContentExit = fadeOut(tween(140)),
    targetContentEnter = fadeIn(tween(180)),
    targetContentZIndex = 1f
)

@ExperimentalAnimationApi
inline val AnimatedContentTransitionScope<RouteHandlerScope>.isStacking: Boolean
    get() = initialState.route == null && targetState.route != null

@ExperimentalAnimationApi
inline val AnimatedContentTransitionScope<RouteHandlerScope>.isUnstacking: Boolean
    get() = initialState.route != null && targetState.route == null

@ExperimentalAnimationApi
inline val AnimatedContentTransitionScope<RouteHandlerScope>.isStill: Boolean
    get() = initialState.route == null && targetState.route == null

@ExperimentalAnimationApi
inline val AnimatedContentTransitionScope<RouteHandlerScope>.isUnknown: Boolean
    get() = initialState.route != null && targetState.route != null
