package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

val DisplayHeroNumber = 52.sp
val BigPercentage = 44.sp
val LargeNumber = 32.sp
val TextTitle = 20.sp
val TextSubhead = 16.sp
val TextBody = 14.sp
val TextCaption = 12.sp

val HeroNumberStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Bold,
  fontSize = DisplayHeroNumber,
  lineHeight = 56.sp,
  letterSpacing = (-1).sp
)

val BigPercentageStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Bold,
  fontSize = BigPercentage,
  lineHeight = 48.sp,
  letterSpacing = (-0.5).sp
)

val LargeNumberStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Bold,
  fontSize = LargeNumber,
  lineHeight = 36.sp,
  letterSpacing = (-0.5).sp
)

val TitleStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.SemiBold,
  fontSize = TextTitle,
  lineHeight = 26.sp
)

val SubheadStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Medium,
  fontSize = TextSubhead,
  lineHeight = 22.sp
)

val BodyStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Normal,
  fontSize = TextBody,
  lineHeight = 20.sp
)

val CaptionStyle = TextStyle(
  fontFamily = PlusJakartaSansFamily,
  fontWeight = FontWeight.Normal,
  fontSize = TextCaption,
  lineHeight = 16.sp
)

val Typography = Typography(
  displayLarge = HeroNumberStyle,
  headlineLarge = BigPercentageStyle,
  headlineMedium = LargeNumberStyle,
  titleLarge = TitleStyle,
  titleMedium = SubheadStyle,
  titleSmall = SubheadStyle,
  bodyLarge = SubheadStyle,
  bodyMedium = BodyStyle,
  bodySmall = CaptionStyle,
  labelLarge = BodyStyle,
  labelMedium = CaptionStyle,
  labelSmall = CaptionStyle
)
