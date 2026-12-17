package com.nanerbs25.vimusicrevamped.enums

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

enum class ThumbnailRoundness {
    None,
    Light,
    Medium,
    Heavy;

    fun shape(): Shape {
        return when (this) {
            None -> RectangleShape
            Light -> RoundedCornerShape(2.dp)
            Medium -> RoundedCornerShape(4.dp)
            Heavy -> RoundedCornerShape(8.dp)
        }
    }

    fun listShape(): Shape = shape()
}
