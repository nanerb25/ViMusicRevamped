package it.vfsfitvnm.compose.reordering

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun Modifier.reorder(reorderingState: ReorderingState, index: Int): Modifier {
    val currentIndex by rememberUpdatedState(index)
    return this.pointerInput(reorderingState) {
        detectVerticalDragGestures(
            onDragStart = { reorderingState.onDragStart(currentIndex) },
            onVerticalDrag = { change, dragAmount ->
                reorderingState.onDrag(change, Offset(0f, dragAmount))
            },
            onDragEnd = { reorderingState.onDragEnd() },
            onDragCancel = { reorderingState.onDragEnd() }
        )
    }
}
