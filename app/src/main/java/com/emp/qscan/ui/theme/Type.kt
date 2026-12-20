package com.emp.qscan.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.emp.qscan.R

/** Geist for text, Geist Mono for the app name and shelf locations. Static weights, because variable fonts need API 26 and minSdk is 24. */
// SemiBold is only for the user name on the home screen, which has to stand out from the menu buttons.
private val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
)
private val GeistMono = FontFamily(Font(R.font.geist_mono_regular, FontWeight.Normal), Font(R.font.geist_mono_medium, FontWeight.Medium))

// Headings and buttons wrap balanced, so no line ends on one lonely word (older Android versions may break words less evenly).
private fun text(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
    fontFamily = Geist, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp,
    lineBreak = if (size >= 18) LineBreak.Heading else LineBreak.Simple,
)

// Two weights, sentence case. Tight tracking only on the large sizes.
val Typography = Typography(
    displayLarge = text(56, 60, FontWeight.Medium, -1.4),
    displaySmall = text(36, 40, FontWeight.Medium, -0.8),
    headlineMedium = text(28, 32, FontWeight.Medium),
    headlineSmall = text(24, 30, FontWeight.Medium),
    titleLarge = text(22, 28, FontWeight.Medium),
    titleMedium = text(18, 24, FontWeight.Medium),
    titleSmall = text(15, 20, FontWeight.Medium),
    bodyLarge = text(17, 26),
    bodyMedium = text(15, 22),
    bodySmall = text(13, 18),
    labelLarge = text(15, 20, FontWeight.Medium),
    labelMedium = text(13, 18, FontWeight.Medium),
    labelSmall = text(12, 16, FontWeight.Medium),
)

/** Label-printer look for the app name and shelf locations. */
val CodeStyle = TextStyle(fontFamily = GeistMono, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
