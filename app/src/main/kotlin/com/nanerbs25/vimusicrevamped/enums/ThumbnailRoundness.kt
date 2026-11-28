package com.nanerbs25.vimusicrevamped.enums

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.nanerbs25.vimusicrevamped.ui.styling.LocalAppearance

enum class ThumbnailRoundness {
    Default,
    None,
    Light,
    Medium,
    Heavy;

    fun shape(): Shape {
        return when (this) {
            Default -> RoundedCornerShape(24.dp)
            None -> RectangleShape
            Light -> RoundedCornerShape(2.dp)
            Medium -> RoundedCornerShape(4.dp)
            Heavy -> RoundedCornerShape(8.dp)
        }
    }

    fun listShape(): Shape = when (this) {
        Default -> RoundedCornerShape(12.dp)
        else -> shape()
    }
}
