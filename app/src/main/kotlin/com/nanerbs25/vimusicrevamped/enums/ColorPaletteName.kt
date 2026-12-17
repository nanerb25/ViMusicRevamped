package com.nanerbs25.vimusicrevamped.enums

enum class ColorPaletteName(val isDynamic: Boolean = false) {
    Default,
    Dynamic(isDynamic = true),
    PureBlack(isDynamic = true)
}
