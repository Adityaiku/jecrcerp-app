package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StatusNormal
import com.example.ui.theme.StatusOrange
import com.example.ui.theme.StatusRed
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

object AttendanceCalculator {

  /**
   * Calculates skip and attend advice against the target percentage.
   * t = target / 100
   * skip = max(0, floor(P / t - T))
   * attend = if (P / T >= t) 0 else ceil((t * T - P) / (1 - t))
   * Handles t = 1 without dividing by zero.
   */
  fun calculateBunkAdvice(present: Int, total: Int, targetPercent: Int): Pair<Int, Int> {
    if (total <= 0) return Pair(0, 0)
    val clampedTarget = targetPercent.coerceIn(50, 95)
    val t = (clampedTarget / 100.0).coerceAtMost(0.9999)
    val currentRatio = present.toDouble() / total.toDouble()

    // skip = max(0, floor(P / t - T))
    val skip = max(0, floor(present.toDouble() / t - total.toDouble()).toInt())

    // attend = if P/T >= t then 0 else ceil((t*T - P) / (1 - t))
    val attend = if (currentRatio >= t) {
      0
    } else {
      val divisor = (1.0 - t).coerceAtLeast(0.0001)
      val needed = (t * total.toDouble() - present.toDouble()) / divisor
      max(0, ceil(needed).toInt())
    }

    return Pair(skip, attend)
  }

  fun getAdviceText(present: Int, total: Int, targetPercent: Int): String {
    if (total <= 0) return "No classes held yet"
    val (skip, attend) = calculateBunkAdvice(present, total, targetPercent)
    val currentRatio = present.toDouble() / total.toDouble()
    val t = targetPercent / 100.0

    return if (currentRatio >= t) {
      when {
        skip > 1 -> "You can skip $skip classes"
        skip == 1 -> "You can skip 1 class"
        else -> "On the margin: do not miss next class"
      }
    } else {
      when {
        attend > 1 -> "Attend next $attend classes to reach $targetPercent%"
        attend == 1 -> "Attend next 1 class to reach $targetPercent%"
        else -> "Attend next class"
      }
    }
  }

  fun getStatusColor(percent: Float, targetPercent: Int): Color {
    val target = targetPercent.toFloat()
    return when {
      percent >= target -> StatusNormal
      percent >= target - 10f -> StatusOrange
      else -> StatusRed
    }
  }

  /**
   * Projects new attendance after skipping S classes and attending A classes.
   */
  fun projectAttendance(
    present: Int,
    total: Int,
    willAttend: Int,
    willSkip: Int
  ): Pair<Int, Int> {
    val newPresent = present + max(0, willAttend)
    val newTotal = total + max(0, willAttend) + max(0, willSkip)
    return Pair(newPresent, newTotal)
  }
}
