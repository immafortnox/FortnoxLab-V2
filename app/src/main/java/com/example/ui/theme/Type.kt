package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val InterFamily = FontFamily(Font(R.font.inter))
val ManropeFamily = InterFamily
val JetBrainsMonoFamily = InterFamily
val SpaceGroteskFamily = InterFamily

private fun studioText(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp
)

val Typography = Typography(
    headlineSmall = studioText(22, 28, FontWeight.Medium),
    titleLarge = studioText(20, 26, FontWeight.Medium),
    titleMedium = studioText(15, 21, FontWeight.Medium),
    titleSmall = studioText(14, 20, FontWeight.Medium),
    bodyLarge = studioText(16, 23),
    bodyMedium = studioText(14, 20),
    bodySmall = studioText(12, 17),
    labelLarge = studioText(14, 19, FontWeight.Medium),
    labelMedium = studioText(13, 17, FontWeight.Medium),
    labelSmall = studioText(11, 15)
)
