@file:Suppress("UNCHECKED_CAST")

package it.vfsfitvnm.compose.routing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.SaverScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

@Immutable
open class Route internal constructor(val tag: String) {
    override fun equals(other: Any?): Boolean {
        return when {
            this === other -> true
            other is Route -> tag == other.tag
            else -> false
        }
    }

    override fun hashCode(): Int {
        return tag.hashCode()
    }

    object Saver : androidx.compose.runtime.saveable.Saver<Route?, String> {
        override fun restore(value: String): Route? = value.takeIf(String::isNotEmpty)?.let(::Route)
        override fun SaverScope.save(value: Route?): String = value?.tag ?: ""
    }
}

@Immutable
class Route0(tag: String) : Route(tag) {
    context(scope: RouteHandlerScope)
    @Composable
    operator fun invoke(content: @Composable () -> Unit) {
        if (this == scope.route) {
            content()
        }
    }

    fun global() {
        globalRouteFlow.tryEmit(this to emptyArray())
    }
}

@Immutable
class Route1<P0>(tag: String) : Route(tag) {
    context(scope: RouteHandlerScope)
    @Composable
    operator fun invoke(content: @Composable (P0) -> Unit) {
        if (this == scope.route) {
            val p0 = runCatching { scope.parameters[0] as P0 }.getOrNull()
            if (p0 != null || scope.parameters[0] == null) {
                content(p0 as P0)
            }
        }
    }

    fun global(p0: P0) {
        globalRouteFlow.tryEmit(this to arrayOf(p0))
    }

    suspend fun ensureGlobal(p0: P0) {
        globalRouteFlow.subscriptionCount.filter { it > 0 }.first()
        globalRouteFlow.emit(this to arrayOf(p0))
    }
}

@Immutable
class Route2<P0, P1>(tag: String) : Route(tag) {
    context(scope: RouteHandlerScope)
    @Composable
    operator fun invoke(content: @Composable (P0, P1) -> Unit) {
        if (this == scope.route) {
            val p0 = runCatching { scope.parameters[0] as P0 }.getOrNull()
            val p1 = runCatching { scope.parameters[1] as P1 }.getOrNull()
            if ((p0 != null || scope.parameters[0] == null) && (p1 != null || scope.parameters[1] == null)) {
                content(p0 as P0, p1 as P1)
            }
        }
    }

    fun global(p0: P0, p1: P1) {
        globalRouteFlow.tryEmit(this to arrayOf(p0, p1))
    }
}

@Immutable
class Route3<P0, P1, P2>(tag: String) : Route(tag) {
    context(scope: RouteHandlerScope)
    @Composable
    operator fun invoke(content: @Composable (P0, P1, P2) -> Unit) {
        if (this == scope.route) {
            val p0 = runCatching { scope.parameters[0] as P0 }.getOrNull()
            val p1 = runCatching { scope.parameters[1] as P1 }.getOrNull()
            val p2 = runCatching { scope.parameters[2] as P2 }.getOrNull()
            if ((p0 != null || scope.parameters[0] == null) && (p1 != null || scope.parameters[1] == null) && (p2 != null || scope.parameters[2] == null)) {
                content(p0 as P0, p1 as P1, p2 as P2)
            }
        }
    }

    fun global(p0: P0, p1: P1, p2: P2) {
        globalRouteFlow.tryEmit(this to arrayOf(p0, p1, p2))
    }
}

@Immutable
class Route4<P0, P1, P2, P3>(tag: String) : Route(tag) {
    context(scope: RouteHandlerScope)
    @Composable
    operator fun invoke(content: @Composable (P0, P1, P2, P3) -> Unit) {
        if (this == scope.route) {
            val p0 = runCatching { scope.parameters[0] as P0 }.getOrNull()
            val p1 = runCatching { scope.parameters[1] as P1 }.getOrNull()
            val p2 = runCatching { scope.parameters[2] as P2 }.getOrNull()
            val p3 = runCatching { scope.parameters[3] as P3 }.getOrNull()
            if ((p0 != null || scope.parameters[0] == null) && (p1 != null || scope.parameters[1] == null) && (p2 != null || scope.parameters[2] == null) && (p3 != null || scope.parameters[3] == null)) {
                content(p0 as P0, p1 as P1, p2 as P2, p3 as P3)
            }
        }
    }

    fun global(p0: P0, p1: P1, p2: P2, p3: P3) {
        globalRouteFlow.tryEmit(this to arrayOf(p0, p1, p2, p3))
    }
}
