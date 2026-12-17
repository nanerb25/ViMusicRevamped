package it.vfsfitvnm.compose.routing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@ExperimentalAnimationApi
@Composable
fun RouteHandler(
    modifier: Modifier = Modifier,
    listenToGlobalEmitter: Boolean = false,
    handleBackPress: Boolean = true,
    transitionSpec: AnimatedContentTransitionScope<RouteHandlerScope>.() -> ContentTransform = {
        when {
            isStacking -> defaultStacking
            isStill -> defaultStill
            else -> defaultUnstacking
        }
    },
    content: @Composable RouteHandlerScope.() -> Unit
) {
    var route: Route? by rememberSaveable(stateSaver = Route.Saver) {
        mutableStateOf(null)
    }

    RouteHandler(
        route = route,
        onRouteChanged = { route = it },
        listenToGlobalEmitter = listenToGlobalEmitter,
        handleBackPress = handleBackPress,
        transitionSpec = transitionSpec,
        modifier = modifier,
        content = content
    )
}

@ExperimentalAnimationApi
@Composable
fun RouteHandler(
    route: Route?,
    onRouteChanged: (Route?) -> Unit,
    modifier: Modifier = Modifier,
    listenToGlobalEmitter: Boolean = false,
    handleBackPress: Boolean = true,
    transitionSpec: AnimatedContentTransitionScope<RouteHandlerScope>.() -> ContentTransform = {
        when {
            isStacking -> defaultStacking
            isStill -> defaultStill
            else -> defaultUnstacking
        }
    },
    content: @Composable RouteHandlerScope.() -> Unit
) {
    val routeStack = remember {
        mutableStateListOf<Pair<Route, Array<Any?>>>()
    }

    val parameters = rememberSaveable {
        arrayOfNulls<Any?>(4)
    }

    fun applyRouteEntry(entry: Pair<Route, Array<Any?>>?) {
        if (entry != null) {
            entry.second.forEachIndexed { i, param ->
                parameters[i] = param
            }
            onRouteChanged(entry.first)
        } else {
            onRouteChanged(null)
        }
    }

    if (listenToGlobalEmitter) {
        OnGlobalRoute { newEntry ->
            routeStack.add(newEntry)
            applyRouteEntry(newEntry)
        }
    }

    LaunchedEffect(route) {
        if (route == null) {
            routeStack.clear()
        }
    }

    val currentEntry = routeStack.lastOrNull()
    val scope = remember(route, currentEntry?.first, currentEntry?.second?.contentHashCode(), routeStack.size) {
        RouteHandlerScope(
            route = route,
            parameters = parameters,
            push = onRouteChanged,
            pop = {
                if (routeStack.isNotEmpty()) {
                    routeStack.removeAt(routeStack.size - 1)
                }
                val previousEntry = routeStack.lastOrNull()
                applyRouteEntry(previousEntry)
            }
        )
    }

    BackHandler(enabled = handleBackPress && route != null) {
        if (routeStack.isNotEmpty()) {
            routeStack.removeAt(routeStack.size - 1)
        }
        val previousEntry = routeStack.lastOrNull()
        applyRouteEntry(previousEntry)
    }

    updateTransition(targetState = scope, label = null).AnimatedContent(
        transitionSpec = transitionSpec,
        contentKey = {
            val entry = routeStack.lastOrNull()
            (entry?.first to (entry?.second?.contentHashCode() ?: 0)) to routeStack.size
        },
        modifier = modifier,
    ) {
        it.content()
    }
}
