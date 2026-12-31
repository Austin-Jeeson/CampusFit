package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val OutfitFontFamily = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.SemiBold),
    Font(R.font.outfit, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val NotoSansMalayalamFontFamily = FontFamily(
    Font(R.font.noto_sans_malayalam, FontWeight.Normal),
    Font(R.font.noto_sans_malayalam, FontWeight.Medium),
    Font(R.font.noto_sans_malayalam, FontWeight.SemiBold),
    Font(R.font.noto_sans_malayalam, FontWeight.Bold),
)

fun campusFitTypography(useMalayalam: Boolean): Typography {
    val bodyFamily = if (useMalayalam) NotoSansMalayalamFontFamily else PlusJakartaSansFontFamily
    val headlineFamily = if (useMalayalam) NotoSansMalayalamFontFamily else OutfitFontFamily
    return Typography(
        displayLarge = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 56.sp,
            lineHeight = 60.sp,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        displayMedium = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = (-1.0).sp,
            fontFeatureSettings = "tnum",
        ),
        displaySmall = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = headlineFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = if (useMalayalam) 36.sp else 32.sp,
            letterSpacing = if (useMalayalam) 0.sp else (-0.3).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = headlineFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (useMalayalam) 20.sp else 22.sp,
            lineHeight = if (useMalayalam) 30.sp else 28.sp,
            letterSpacing = if (useMalayalam) 0.sp else (-0.2).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (useMalayalam) 17.sp else 18.sp,
            lineHeight = if (useMalayalam) 26.sp else 24.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (useMalayalam) 15.sp else 16.sp,
            lineHeight = if (useMalayalam) 24.sp else 22.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (useMalayalam) 13.sp else 14.sp,
            lineHeight = if (useMalayalam) 20.sp else 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (useMalayalam) 15.sp else 16.sp,
            lineHeight = if (useMalayalam) 24.sp else 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = if (useMalayalam) 22.sp else 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = if (useMalayalam) 18.sp else 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (useMalayalam) 14.sp else 15.sp,
            lineHeight = if (useMalayalam) 22.sp else 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = if (useMalayalam) 18.sp else 16.sp,
            letterSpacing = if (useMalayalam) 0.sp else 0.2.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = if (useMalayalam) 16.sp else 14.sp,
            letterSpacing = if (useMalayalam) 0.sp else 0.3.sp,
        ),
    )
}

val CampusFitTypography: Typography = campusFitTypography(useMalayalam = false)
