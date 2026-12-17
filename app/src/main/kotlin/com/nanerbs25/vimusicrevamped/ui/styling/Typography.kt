package com.nanerbs25.vimusicrevamped.ui.styling

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nanerbs25.vimusicrevamped.R
import com.nanerbs25.vimusicrevamped.enums.AppFont

@Immutable
data class Typography(
    val xxs: TextStyle,
    val xs: TextStyle,
    val s: TextStyle,
    val m: TextStyle,
    val l: TextStyle,
    val xxl: TextStyle,
) {
    fun copy(color: Color) = Typography(
        xxs = xxs.copy(color = color),
        xs = xs.copy(color = color),
        s = s.copy(color = color),
        m = m.copy(color = color),
        l = l.copy(color = color),
        xxl = xxl.copy(color = color)
    )

    fun toMaterialTypography(): androidx.compose.material3.Typography =
        androidx.compose.material3.Typography(
            displayLarge = xxl.copy(fontWeight = FontWeight.Bold),
            displayMedium = xxl.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
            displaySmall = l.copy(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
            headlineLarge = xxl.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
            headlineMedium = l.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
            headlineSmall = l.copy(fontWeight = FontWeight.SemiBold),
            titleLarge = l.copy(fontWeight = FontWeight.SemiBold),
            titleMedium = s.copy(fontWeight = FontWeight.SemiBold),
            titleSmall = xs.copy(fontWeight = FontWeight.SemiBold),
            bodyLarge = s,
            bodyMedium = xs,
            bodySmall = xxs,
            labelLarge = xs.copy(fontWeight = FontWeight.SemiBold),
            labelMedium = xxs.copy(fontWeight = FontWeight.Medium),
            labelSmall = xxs.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
        )

    companion object : Saver<Typography, List<Any>> {
        override fun restore(value: List<Any>) = typographyOf(
            Color((value[0] as Long).toULong()),
            when (val stored = value[1]) {
                is String -> runCatching { AppFont.valueOf(stored) }.getOrDefault(AppFont.Montserrat)
                else -> AppFont.Montserrat
            }
        )

        override fun SaverScope.save(value: Typography) =
            listOf(
                value.xxs.color.value.toLong(),
                AppFont.Montserrat.name
            )
    }
}

private val montserratFontFamily = FontFamily(
    Font(R.font.montserrat_light, weight = FontWeight.Light),
    Font(R.font.montserrat_regular, weight = FontWeight.Normal),
    Font(R.font.montserrat_medium, weight = FontWeight.Medium),
    Font(R.font.montserrat_semibold, weight = FontWeight.SemiBold),
    Font(R.font.montserrat_bold, weight = FontWeight.Bold),
)

private val poppinsFontFamily = FontFamily(
    Font(R.font.poppins_w300, weight = FontWeight.Light),
    Font(R.font.poppins_w400, weight = FontWeight.Normal),
    Font(R.font.poppins_w500, weight = FontWeight.Medium),
    Font(R.font.poppins_w600, weight = FontWeight.SemiBold),
    Font(R.font.poppins_w700, weight = FontWeight.Bold),
)

private val bariolFontFamily = FontFamily(
    Font(R.font.bariol_thin, weight = FontWeight.Thin),
    Font(R.font.bariol_light, weight = FontWeight.Light),
    Font(R.font.bariol_regular, weight = FontWeight.Normal),
    Font(R.font.bariol_bold, weight = FontWeight.Bold),
)

fun typographyOf(color: Color, appFont: AppFont): Typography {
    val fontFamily = when (appFont) {
        AppFont.Montserrat -> montserratFontFamily
        AppFont.Poppins -> poppinsFontFamily
        AppFont.Bariol -> bariolFontFamily
        AppFont.System -> FontFamily.Default
    }

    val textStyle = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        color = color
    )

    return Typography(
        xxs = textStyle.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
        xs = textStyle.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
        s = textStyle.copy(fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
        m = textStyle.copy(fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.1).sp),
        l = textStyle.copy(fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.25).sp),
        xxl = textStyle.copy(fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.5).sp)
    )
}
