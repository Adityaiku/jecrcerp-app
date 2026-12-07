package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testSubjectDisplayLineFormat() {
    val subject = SubjectAttendance(
      code = "BCO001B",
      name = "Software Engineering",
      type = "Theory",
      total = 19,
      present = 10,
      absent = 9,
      od = 0,
      percent = "52.63"
    )

    assertEquals(
      "BCO001B Software Engineering: 10/19 (52.63%)",
      subject.displayLine()
    )
  }

  @Test
  fun testBunkAdviceBelowTarget() {
    // 10 present out of 19 total, target = 75%
    // Needed attend = ceil((0.75 * 19 - 10) / (1 - 0.75)) = ceil((14.25 - 10) / 0.25) = ceil(17) = 17
    val (skip, attend) = AttendanceCalculator.calculateBunkAdvice(present = 10, total = 19, targetPercent = 75)
    assertEquals(0, skip)
    assertEquals(17, attend)

    val advice = AttendanceCalculator.getAdviceText(present = 10, total = 19, targetPercent = 75)
    assertEquals("Attend next 17 classes to reach 75%", advice)
  }

  @Test
  fun testBunkAdviceAboveTarget() {
    // 16 present out of 20 total, target = 75%
    // skip = floor(16 / 0.75 - 20) = floor(21.33 - 20) = 1
    val (skip, attend) = AttendanceCalculator.calculateBunkAdvice(present = 16, total = 20, targetPercent = 75)
    assertEquals(1, skip)
    assertEquals(0, attend)

    val advice = AttendanceCalculator.getAdviceText(present = 16, total = 20, targetPercent = 75)
    assertEquals("You can skip 1 class", advice)
  }

  @Test
  fun testBunkAdviceDynamicTarget() {
    // 16 present out of 20 total, target = 80% (16/20 is exactly 80%)
    val (skip, attend) = AttendanceCalculator.calculateBunkAdvice(present = 16, total = 20, targetPercent = 80)
    assertEquals(0, skip)
    assertEquals(0, attend)

    val advice = AttendanceCalculator.getAdviceText(present = 16, total = 20, targetPercent = 80)
    assertEquals("On the margin: do not miss next class", advice)
  }

  @Test
  fun testProjectedAttendance() {
    // Current: 10/19
    // Attend 3, Skip 2 => 13 / 24 = 54.16%
    val (newP, newT) = AttendanceCalculator.projectAttendance(
      present = 10,
      total = 19,
      willAttend = 3,
      willSkip = 2
    )
    assertEquals(13, newP)
    assertEquals(24, newT)
  }
}
