package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentButter
import com.example.ui.theme.AccentLilac
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentSky
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.InkPrimaryLight

enum class AvatarType(val displayName: String, val bgPastel: Color) {
  FOX("Fox", AccentButter),
  PANDA("Panda", AccentSky),
  CAT("Cat", AccentLilac),
  OWL("Owl", AccentMint),
  ROBOT("Robot", AccentSky),
  BEAR("Bear", AccentButter),
  BUNNY("Bunny", AccentLilac),
  PENGUIN("Penguin", AccentMint)
}

enum class AvatarExpression {
  HAPPY,
  NEUTRAL,
  WORRIED
}

fun getExpressionForAttendance(percent: Float, targetPercent: Int): AvatarExpression {
  val target = targetPercent.toFloat()
  return when {
    percent >= target -> AvatarExpression.HAPPY
    percent >= target - 10f -> AvatarExpression.NEUTRAL
    else -> AvatarExpression.WORRIED
  }
}

@Composable
fun CharacterAvatar(
  avatarIndex: Int,
  expression: AvatarExpression = AvatarExpression.HAPPY,
  size: Dp = 48.dp,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val avatar = AvatarType.entries[avatarIndex.coerceIn(0, AvatarType.entries.size - 1)]

  Box(
    modifier = modifier
      .size(size)
      .background(avatar.bgPastel, CircleShape)
      .border(1.dp, CardBorderLight, CircleShape)
      .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.size(size)) {
      when (avatar) {
        AvatarType.FOX -> drawFox(expression)
        AvatarType.PANDA -> drawPanda(expression)
        AvatarType.CAT -> drawCat(expression)
        AvatarType.OWL -> drawOwl(expression)
        AvatarType.ROBOT -> drawRobot(expression)
        AvatarType.BEAR -> drawBear(expression)
        AvatarType.BUNNY -> drawBunny(expression)
        AvatarType.PENGUIN -> drawPenguin(expression)
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 1. FOX
// ---------------------------------------------------------------------------
private fun DrawScope.drawFox(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val orange = Color(0xFFF28A3B)
  val white = Color.White
  val dark = Color(0xFF14141A)

  // Ears
  val leftEar = Path().apply {
    moveTo(w * 0.22f, h * 0.40f)
    lineTo(w * 0.18f, h * 0.16f)
    lineTo(w * 0.42f, h * 0.28f)
    close()
  }
  drawPath(leftEar, orange)

  val rightEar = Path().apply {
    moveTo(w * 0.78f, h * 0.40f)
    lineTo(w * 0.82f, h * 0.16f)
    lineTo(w * 0.58f, h * 0.28f)
    close()
  }
  drawPath(rightEar, orange)

  // Main Head
  drawCircle(orange, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.52f))

  // Cheeks (White patches)
  drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.36f, h * 0.60f))
  drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.64f, h * 0.60f))

  // Nose
  drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.5f, h * 0.58f))

  // Eyes & Mouth based on expression
  drawEyesAndMouth(
    expression = expression,
    eyeLeft = Offset(w * 0.38f, h * 0.46f),
    eyeRight = Offset(w * 0.62f, h * 0.46f),
    mouthCenter = Offset(w * 0.5f, h * 0.68f),
    dark = dark
  )
}

// ---------------------------------------------------------------------------
// 2. PANDA
// ---------------------------------------------------------------------------
private fun DrawScope.drawPanda(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val dark = Color(0xFF14141A)
  val white = Color.White

  // Ears
  drawCircle(dark, radius = w * 0.12f, center = Offset(w * 0.24f, h * 0.28f))
  drawCircle(dark, radius = w * 0.12f, center = Offset(w * 0.76f, h * 0.28f))

  // Head
  drawCircle(white, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.54f))

  // Eye patches (black tilted ovals)
  drawOval(dark, topLeft = Offset(w * 0.26f, h * 0.40f), size = Size(w * 0.18f, h * 0.20f))
  drawOval(dark, topLeft = Offset(w * 0.56f, h * 0.40f), size = Size(w * 0.18f, h * 0.20f))

  // Eyes inside patches
  drawCircle(white, radius = w * 0.035f, center = Offset(w * 0.35f, h * 0.49f))
  drawCircle(white, radius = w * 0.035f, center = Offset(w * 0.65f, h * 0.49f))

  // Nose
  drawOval(dark, topLeft = Offset(w * 0.44f, h * 0.59f), size = Size(w * 0.12f, h * 0.07f))

  // Mouth
  drawMouth(expression, Offset(w * 0.5f, h * 0.71f), dark)
}

// ---------------------------------------------------------------------------
// 3. CAT
// ---------------------------------------------------------------------------
private fun DrawScope.drawCat(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val base = Color(0xFFE4C3AD)
  val dark = Color(0xFF14141A)
  val pink = Color(0xFFF2A3B8)

  // Ears
  val leftEar = Path().apply {
    moveTo(w * 0.24f, h * 0.44f)
    lineTo(w * 0.20f, h * 0.20f)
    lineTo(w * 0.42f, h * 0.30f)
    close()
  }
  drawPath(leftEar, base)
  val rightEar = Path().apply {
    moveTo(w * 0.76f, h * 0.44f)
    lineTo(w * 0.80f, h * 0.20f)
    lineTo(w * 0.58f, h * 0.30f)
    close()
  }
  drawPath(rightEar, base)

  // Inner ears
  drawCircle(pink, radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.30f))
  drawCircle(pink, radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.30f))

  // Head
  drawCircle(base, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.54f))

  // Whiskers
  drawLine(dark, Offset(w * 0.18f, h * 0.56f), Offset(w * 0.32f, h * 0.58f), strokeWidth = w * 0.02f)
  drawLine(dark, Offset(w * 0.18f, h * 0.64f), Offset(w * 0.32f, h * 0.63f), strokeWidth = w * 0.02f)
  drawLine(dark, Offset(w * 0.82f, h * 0.56f), Offset(w * 0.68f, h * 0.58f), strokeWidth = w * 0.02f)
  drawLine(dark, Offset(w * 0.82f, h * 0.64f), Offset(w * 0.68f, h * 0.63f), strokeWidth = w * 0.02f)

  // Nose
  drawCircle(pink, radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.57f))

  drawEyesAndMouth(
    expression = expression,
    eyeLeft = Offset(w * 0.38f, h * 0.47f),
    eyeRight = Offset(w * 0.62f, h * 0.47f),
    mouthCenter = Offset(w * 0.5f, h * 0.68f),
    dark = dark
  )
}

// ---------------------------------------------------------------------------
// 4. OWL
// ---------------------------------------------------------------------------
private fun DrawScope.drawOwl(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val bodyColor = Color(0xFF6B8198)
  val dark = Color(0xFF14141A)
  val white = Color.White
  val beakColor = Color(0xFFF28A3B)

  // Head
  drawCircle(bodyColor, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.52f))

  // Eye circles (large owl goggles)
  drawCircle(white, radius = w * 0.14f, center = Offset(w * 0.37f, h * 0.48f))
  drawCircle(white, radius = w * 0.14f, center = Offset(w * 0.63f, h * 0.48f))

  // Pupils based on expression
  when (expression) {
    AvatarExpression.HAPPY -> {
      drawArc(dark, 0f, 180f, false, topLeft = Offset(w * 0.31f, h * 0.44f), size = Size(w * 0.12f, h * 0.08f), style = Stroke(w * 0.03f))
      drawArc(dark, 0f, 180f, false, topLeft = Offset(w * 0.57f, h * 0.44f), size = Size(w * 0.12f, h * 0.08f), style = Stroke(w * 0.03f))
    }
    AvatarExpression.NEUTRAL -> {
      drawCircle(dark, radius = w * 0.06f, center = Offset(w * 0.37f, h * 0.48f))
      drawCircle(dark, radius = w * 0.06f, center = Offset(w * 0.63f, h * 0.48f))
    }
    AvatarExpression.WORRIED -> {
      drawCircle(dark, radius = w * 0.07f, center = Offset(w * 0.37f, h * 0.50f))
      drawCircle(dark, radius = w * 0.07f, center = Offset(w * 0.63f, h * 0.50f))
      // Worried eyebrows
      drawLine(dark, Offset(w * 0.28f, h * 0.36f), Offset(w * 0.44f, h * 0.40f), strokeWidth = w * 0.025f)
      drawLine(dark, Offset(w * 0.72f, h * 0.36f), Offset(w * 0.56f, h * 0.40f), strokeWidth = w * 0.025f)
    }
  }

  // Beak (triangle)
  val beak = Path().apply {
    moveTo(w * 0.46f, h * 0.54f)
    lineTo(w * 0.54f, h * 0.54f)
    lineTo(w * 0.50f, h * 0.64f)
    close()
  }
  drawPath(beak, beakColor)
}

// ---------------------------------------------------------------------------
// 5. ROBOT
// ---------------------------------------------------------------------------
private fun DrawScope.drawRobot(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val metal = Color(0xFF8F9BB3)
  val dark = Color(0xFF14141A)
  val cyan = Color(0xFF6BD0F6)

  // Antenna
  drawLine(dark, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.5f, h * 0.16f), strokeWidth = w * 0.03f)
  drawCircle(AccentButter, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.15f))

  // Ear bolts
  drawRoundRect(dark, topLeft = Offset(w * 0.18f, h * 0.46f), size = Size(w * 0.06f, h * 0.12f), cornerRadius = CornerRadius(w * 0.02f))
  drawRoundRect(dark, topLeft = Offset(w * 0.76f, h * 0.46f), size = Size(w * 0.06f, h * 0.12f), cornerRadius = CornerRadius(w * 0.02f))

  // Head (rounded box)
  drawRoundRect(
    metal,
    topLeft = Offset(w * 0.22f, h * 0.28f),
    size = Size(w * 0.56f, h * 0.48f),
    cornerRadius = CornerRadius(w * 0.08f)
  )

  // Screen visor
  drawRoundRect(
    dark,
    topLeft = Offset(w * 0.28f, h * 0.36f),
    size = Size(w * 0.44f, h * 0.18f),
    cornerRadius = CornerRadius(w * 0.04f)
  )

  // Eyes on visor
  drawCircle(cyan, radius = w * 0.04f, center = Offset(w * 0.38f, h * 0.45f))
  drawCircle(cyan, radius = w * 0.04f, center = Offset(w * 0.62f, h * 0.45f))

  // Mouth
  when (expression) {
    AvatarExpression.HAPPY -> {
      drawArc(
        color = cyan,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.40f, h * 0.60f),
        size = Size(w * 0.20f, h * 0.08f),
        style = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
      )
    }
    AvatarExpression.NEUTRAL -> {
      drawLine(cyan, Offset(w * 0.40f, h * 0.63f), Offset(w * 0.60f, h * 0.63f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
    }
    AvatarExpression.WORRIED -> {
      drawArc(
        color = AccentRed,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.40f, h * 0.63f),
        size = Size(w * 0.20f, h * 0.08f),
        style = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
      )
    }
  }
}

// ---------------------------------------------------------------------------
// 6. BEAR
// ---------------------------------------------------------------------------
private fun DrawScope.drawBear(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val brown = Color(0xFF9E6B4A)
  val lightBrown = Color(0xFFD6B395)
  val dark = Color(0xFF14141A)

  // Ears
  drawCircle(brown, radius = w * 0.12f, center = Offset(w * 0.26f, h * 0.28f))
  drawCircle(brown, radius = w * 0.12f, center = Offset(w * 0.74f, h * 0.28f))
  drawCircle(lightBrown, radius = w * 0.06f, center = Offset(w * 0.26f, h * 0.28f))
  drawCircle(lightBrown, radius = w * 0.06f, center = Offset(w * 0.74f, h * 0.28f))

  // Head
  drawCircle(brown, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.54f))

  // Muzzle
  drawOval(lightBrown, topLeft = Offset(w * 0.34f, h * 0.52f), size = Size(w * 0.32f, h * 0.22f))

  // Nose
  drawOval(dark, topLeft = Offset(w * 0.44f, h * 0.55f), size = Size(w * 0.12f, h * 0.07f))

  drawEyesAndMouth(
    expression = expression,
    eyeLeft = Offset(w * 0.38f, h * 0.45f),
    eyeRight = Offset(w * 0.62f, h * 0.45f),
    mouthCenter = Offset(w * 0.5f, h * 0.67f),
    dark = dark
  )
}

// ---------------------------------------------------------------------------
// 7. BUNNY
// ---------------------------------------------------------------------------
private fun DrawScope.drawBunny(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val white = Color.White
  val pink = Color(0xFFF6B5C5)
  val dark = Color(0xFF14141A)

  // Tall Ears
  drawOval(white, topLeft = Offset(w * 0.30f, h * 0.08f), size = Size(w * 0.12f, h * 0.36f))
  drawOval(white, topLeft = Offset(w * 0.58f, h * 0.08f), size = Size(w * 0.12f, h * 0.36f))
  drawOval(pink, topLeft = Offset(w * 0.33f, h * 0.14f), size = Size(w * 0.06f, h * 0.24f))
  drawOval(pink, topLeft = Offset(w * 0.61f, h * 0.14f), size = Size(w * 0.06f, h * 0.24f))

  // Head
  drawCircle(white, radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.58f))

  // Rosy cheeks
  drawCircle(pink.copy(alpha = 0.6f), radius = w * 0.05f, center = Offset(w * 0.32f, h * 0.62f))
  drawCircle(pink.copy(alpha = 0.6f), radius = w * 0.05f, center = Offset(w * 0.68f, h * 0.62f))

  // Nose
  drawCircle(pink, radius = w * 0.035f, center = Offset(w * 0.5f, h * 0.58f))

  drawEyesAndMouth(
    expression = expression,
    eyeLeft = Offset(w * 0.38f, h * 0.52f),
    eyeRight = Offset(w * 0.62f, h * 0.52f),
    mouthCenter = Offset(w * 0.5f, h * 0.68f),
    dark = dark
  )
}

// ---------------------------------------------------------------------------
// 8. PENGUIN
// ---------------------------------------------------------------------------
private fun DrawScope.drawPenguin(expression: AvatarExpression) {
  val w = size.width
  val h = size.height
  val dark = Color(0xFF14141A)
  val white = Color.White
  val orange = Color(0xFFF28A3B)

  // Outer black head
  drawCircle(dark, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.52f))

  // White face mask (two overlapping circles)
  drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.40f, h * 0.52f))
  drawCircle(white, radius = w * 0.16f, center = Offset(w * 0.60f, h * 0.52f))

  // Beak (triangle)
  val beak = Path().apply {
    moveTo(w * 0.44f, h * 0.58f)
    lineTo(w * 0.56f, h * 0.58f)
    lineTo(w * 0.50f, h * 0.68f)
    close()
  }
  drawPath(beak, orange)

  // Eyes based on expression
  when (expression) {
    AvatarExpression.HAPPY -> {
      drawArc(dark, 0f, 180f, false, topLeft = Offset(w * 0.34f, h * 0.48f), size = Size(w * 0.10f, h * 0.06f), style = Stroke(w * 0.03f, cap = StrokeCap.Round))
      drawArc(dark, 0f, 180f, false, topLeft = Offset(w * 0.56f, h * 0.48f), size = Size(w * 0.10f, h * 0.06f), style = Stroke(w * 0.03f, cap = StrokeCap.Round))
    }
    AvatarExpression.NEUTRAL -> {
      drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.50f))
      drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.50f))
    }
    AvatarExpression.WORRIED -> {
      drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.39f, h * 0.52f))
      drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.61f, h * 0.52f))
      drawLine(dark, Offset(w * 0.33f, h * 0.42f), Offset(w * 0.45f, h * 0.45f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
      drawLine(dark, Offset(w * 0.67f, h * 0.42f), Offset(w * 0.55f, h * 0.45f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
    }
  }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------
private fun DrawScope.drawEyesAndMouth(
  expression: AvatarExpression,
  eyeLeft: Offset,
  eyeRight: Offset,
  mouthCenter: Offset,
  dark: Color
) {
  val w = size.width

  when (expression) {
    AvatarExpression.HAPPY -> {
      drawArc(
        color = dark,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(eyeLeft.x - w * 0.05f, eyeLeft.y - w * 0.03f),
        size = Size(w * 0.10f, w * 0.06f),
        style = Stroke(w * 0.03f, cap = StrokeCap.Round)
      )
      drawArc(
        color = dark,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(eyeRight.x - w * 0.05f, eyeRight.y - w * 0.03f),
        size = Size(w * 0.10f, w * 0.06f),
        style = Stroke(w * 0.03f, cap = StrokeCap.Round)
      )
    }
    AvatarExpression.NEUTRAL -> {
      drawCircle(dark, radius = w * 0.045f, center = eyeLeft)
      drawCircle(dark, radius = w * 0.045f, center = eyeRight)
    }
    AvatarExpression.WORRIED -> {
      drawCircle(dark, radius = w * 0.045f, center = eyeLeft)
      drawCircle(dark, radius = w * 0.045f, center = eyeRight)
      // Worried brows
      drawLine(dark, Offset(eyeLeft.x - w * 0.06f, eyeLeft.y - w * 0.08f), Offset(eyeLeft.x + w * 0.04f, eyeLeft.y - w * 0.05f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
      drawLine(dark, Offset(eyeRight.x + w * 0.06f, eyeRight.y - w * 0.08f), Offset(eyeRight.x - w * 0.04f, eyeRight.y - w * 0.05f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
    }
  }

  drawMouth(expression, mouthCenter, dark)
}

private fun DrawScope.drawMouth(expression: AvatarExpression, center: Offset, dark: Color) {
  val w = size.width

  when (expression) {
    AvatarExpression.HAPPY -> {
      drawArc(
        color = dark,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - w * 0.07f, center.y - w * 0.03f),
        size = Size(w * 0.14f, w * 0.07f),
        style = Stroke(w * 0.03f, cap = StrokeCap.Round)
      )
    }
    AvatarExpression.NEUTRAL -> {
      drawLine(
        color = dark,
        start = Offset(center.x - w * 0.05f, center.y),
        end = Offset(center.x + w * 0.05f, center.y),
        strokeWidth = w * 0.03f,
        cap = StrokeCap.Round
      )
    }
    AvatarExpression.WORRIED -> {
      drawArc(
        color = dark,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - w * 0.07f, center.y - w * 0.02f),
        size = Size(w * 0.14f, w * 0.07f),
        style = Stroke(w * 0.03f, cap = StrokeCap.Round)
      )
    }
  }
}
