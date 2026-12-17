package com.example.khaata.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.khaata.R

val Archivo = FontFamily(Font(R.font.archivo, FontWeight.Normal))
val RecordMono = FontFamily(Font(R.font.ibm_plex_mono_regular, FontWeight.Normal))

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Archivo, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
)

val KhaataTypography = Typography(
    displayLarge = style(48, 56, FontWeight.Bold),
    displayMedium = style(40, 48, FontWeight.Bold),
    displaySmall = style(32, 40, FontWeight.Bold),
    headlineLarge = style(28, 36, FontWeight.Bold),
    headlineMedium = style(24, 32, FontWeight.Bold),
    headlineSmall = style(22, 30, FontWeight.Bold),
    titleLarge = style(20, 28, FontWeight.Bold),
    titleMedium = style(16, 24, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 22),
    bodySmall = style(12, 18),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(12, 18, FontWeight.SemiBold).copy(fontFamily = RecordMono),
    labelSmall = style(11, 16, FontWeight.SemiBold).copy(fontFamily = RecordMono),
)
