package com.saqr.nazzil.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.saqr.nazzil.R

/** Alexandria for editorial headlines; IBM Plex Sans Arabic for calm, legible body copy. */
val AlexandriaFamily = FontFamily(
    Font(R.font.alexandria_variable, FontWeight.Normal),
    Font(R.font.alexandria_variable, FontWeight.Medium),
    Font(R.font.alexandria_variable, FontWeight.SemiBold),
    Font(R.font.alexandria_variable, FontWeight.Bold),
    Font(R.font.alexandria_variable, FontWeight.ExtraBold),
    Font(R.font.alexandria_variable, FontWeight.Black),
)

val PlexArabicFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold),
)

val DisplayHero = TextStyle(
    fontFamily = AlexandriaFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 40.sp,
    lineHeight = 52.sp,
)

val DisplayBrand = TextStyle(
    fontFamily = AlexandriaFamily,
    fontWeight = FontWeight.Black,
    fontSize = 30.sp,
    lineHeight = 38.sp,
)

val NazzilTypography = Typography(
    displayLarge = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.ExtraBold, fontSize = 46.sp, lineHeight = 58.sp),
    displayMedium = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.ExtraBold, fontSize = 38.sp, lineHeight = 50.sp),
    displaySmall = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 42.sp),
    headlineMedium = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = AlexandriaFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 27.sp),
    titleSmall = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 23.sp),
    bodySmall = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = PlexArabicFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)
