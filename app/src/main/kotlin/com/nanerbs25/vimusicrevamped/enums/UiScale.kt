package com.nanerbs25.vimusicrevamped.enums

enum class UiScale(val factor: Float) {
    ExtraSmall(0.75f),
    Small(0.85f),
    Compact(0.91f),
    Default(1.0f),
    Large(1.15f);

    override fun toString(): String = when (this) {
        ExtraSmall -> "Extra Small (75%)"
        Small -> "Small (85%)"
        Compact -> "Compact (91%)"
        Default -> "Default (100%)"
        Large -> "Large (115%)"
    }
}
