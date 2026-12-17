package it.vfsfitvnm.compose.reordering

import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.animateItemPlacement(scope: LazyItemScope, reorderingState: ReorderingState): Modifier =
    if (reorderingState.draggingIndex == -1) {
        with(scope) {
            animateItem(placementSpec = spring<IntOffset>())
        }
    } else {
        this
    }
