package com.example

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("JECRC ERP", appName)
  }

  @Test
  fun `parse attendance json with overall and subjects`() {
    val json = """
      {
        "status": "success",
        "subjects": [
          {
            "code": "BCO001B",
            "name": "Software Engineering",
            "type": "Theory",
            "total": 19,
            "present": 10,
            "absent": 9,
            "od": 0,
            "percent": "52.63"
          }
        ],
        "overall": {
          "Total Classes": "19",
          "Total Present": "10",
          "Total Absent": "9",
          "Total OD": "0",
          "Total Attendance (%)": "52.63%"
        }
      }
    """.trimIndent()

    val result = AttendanceScraper.parseResult(json)

    assertEquals("success", result.status)
    assertEquals(1, result.subjects.size)
    assertEquals("BCO001B", result.subjects[0].code)
    assertEquals("Software Engineering", result.subjects[0].name)
    assertEquals("BCO001B Software Engineering: 10/19 (52.63%)", result.subjects[0].displayLine())

    assertEquals("19", result.overall["Total Classes"])
    assertEquals("10", result.overall["Total Present"])
    assertEquals("9", result.overall["Total Absent"])
    assertEquals("0", result.overall["Total OD"])
    assertEquals("52.63%", result.overall["Total Attendance (%)"])
  }

  @Test
  fun `attendance storage saves and detects diffs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AttendanceStorage(context)

    // Initial sync
    val list1 = listOf(
      SubjectAttendance(
        code = "DSA",
        name = "Data Structures",
        type = "Theory",
        total = 32,
        present = 19,
        absent = 13,
        od = 0,
        percent = "59.38"
      )
    )
    storage.saveAttendance(list1, mapOf("Total Classes" to "32"))

    val saved1 = storage.getSavedAttendance()
    assertNotNull(saved1)
    assertEquals(1, saved1?.subjects?.size)
    assertEquals(19, saved1?.subjects?.get(0)?.present)

    // Second sync where present increased from 19 to 20, total from 32 to 33
    val list2 = listOf(
      SubjectAttendance(
        code = "DSA",
        name = "Data Structures",
        type = "Theory",
        total = 33,
        present = 20,
        absent = 13,
        od = 0,
        percent = "60.6"
      )
    )
    val changes = storage.saveAttendance(list2, mapOf("Total Classes" to "33"))
    assertEquals(1, changes.size)
    assertEquals("Data Structures", changes[0].subjectName)
    assertFalse(changes[0].subjectName.contains("DSA"))
    assertEquals(AttendanceEventType.PRESENT_MARKED, changes[0].eventType)
    assertEquals("Present Marked", changes[0].eventType.label)
    assertEquals("19/32 \u2192 20/33", changes[0].changeText)

    val persistedEvents = storage.getActivityEvents()
    assertEquals(1, persistedEvents.size)
    assertEquals("Data Structures", persistedEvents[0].subjectName)
    assertEquals(AttendanceEventType.PRESENT_MARKED, persistedEvents[0].eventType)

    // Target setting
    storage.saveTargetAttendance(80)
    assertEquals(80, storage.getTargetAttendance())

    // Profile setting
    storage.saveStudentName("Aditya")
    storage.saveStudentRoll("21EJCCS001")
    assertEquals("Aditya", storage.getStudentName())
    assertEquals("21EJCCS001", storage.getStudentRoll())
    assertTrue(storage.isProfileSetup())

    // Real trend snapshots (2 real syncs recorded)
    val trend = storage.getThirtyDayTrend(saved1)
    assertEquals(2, trend.size)
    assertEquals(19, trend[0].present)
    assertEquals(20, trend[1].present)
  }

  @Test
  fun `erp destinations are configured with valid postback and tab ids`() {
    val attendance = ErpDestination.Attendance
    assertEquals("2", attendance.menuPostBackCode)
    assertEquals("ctl00_ContentPlaceHolder1_btnAttendanceDetails", attendance.tabButtonId)
    assertTrue(attendance.pageKeywords.contains("student related"))

    val timetable = ErpDestination.Timetable
    assertEquals("2", timetable.menuPostBackCode)
    assertTrue(timetable.pageKeywords.contains("timetable"))

    val assignments = ErpDestination.Assignments
    assertEquals("2", assignments.menuPostBackCode)
    assertTrue(assignments.pageKeywords.contains("assignment"))

    val fees = ErpDestination.Fees
    assertEquals("3", fees.menuPostBackCode)
    assertTrue(fees.pageKeywords.contains("fees"))
  }

  @Test
  fun `erp session validity flag persists correctly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AttendanceStorage(context)

    assertEquals(false, storage.isErpSessionValid())
    storage.setErpSessionValid(true)
    assertEquals(true, storage.isErpSessionValid())
    storage.setErpSessionValid(false)
    assertEquals(false, storage.isErpSessionValid())
  }

  @Test
  fun `activity log classifies absent od and corrected events with full subject name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AttendanceStorage(context)

    val initial = listOf(
      SubjectAttendance("BCO001B", "Software Engineering", "Theory", 20, 15, 5, 0, "75.0"),
      SubjectAttendance("BCS002A", "Computer Networks", "Theory", 10, 8, 2, 0, "80.0"),
      SubjectAttendance("BCS003C", "Operating Systems", "Lab", 12, 10, 2, 0, "83.3")
    )
    storage.saveAttendance(initial, emptyMap())

    val updated = listOf(
      SubjectAttendance("BCO001B", "Software Engineering", "Theory", 21, 15, 6, 0, "71.4"),
      SubjectAttendance("BCS002A", "Computer Networks", "Theory", 11, 8, 2, 1, "72.7"),
      SubjectAttendance("BCS003C", "Operating Systems", "Lab", 12, 9, 3, 0, "75.0")
    )
    val events = storage.saveAttendance(updated, emptyMap())

    assertEquals(3, events.size)
    val bySubject = events.associateBy { it.subjectName }
    assertTrue(bySubject.containsKey("Software Engineering"))
    assertTrue(bySubject.containsKey("Computer Networks"))
    assertTrue(bySubject.containsKey("Operating Systems"))
    assertFalse(bySubject.keys.any { it.contains("BCO001B") || it.contains("BCS002A") || it.contains("BCS003C") })

    assertEquals(AttendanceEventType.ABSENT_MARKED, bySubject["Software Engineering"]?.eventType)
    assertEquals("15/20 \u2192 15/21", bySubject["Software Engineering"]?.changeText)

    assertEquals(AttendanceEventType.OD_MARKED, bySubject["Computer Networks"]?.eventType)
    assertEquals("8/10 \u2192 8/11", bySubject["Computer Networks"]?.changeText)

    assertEquals(AttendanceEventType.ABSENT_MARKED, bySubject["Operating Systems"]?.eventType)
    assertEquals("10/12 \u2192 9/12", bySubject["Operating Systems"]?.changeText)
  }

  @Test
  fun `activity event date headings format today yesterday and older dates`() {
    val zone = ZoneId.of("UTC")
    val today = LocalDate.of(2026, 11, 13)
    val todayMs = ZonedDateTime.of(2026, 11, 13, 14, 30, 0, 0, zone).toInstant().toEpochMilli()
    val yesterdayMs = ZonedDateTime.of(2026, 11, 12, 9, 15, 0, 0, zone).toInstant().toEpochMilli()
    val olderDate = LocalDate.of(2026, 10, 20)
    val olderMs = ZonedDateTime.of(2026, 10, 20, 11, 0, 0, 0, zone).toInstant().toEpochMilli()

    val base = AttendanceActivityEvent(
      id = "1",
      subjectName = "Compiler Design",
      eventType = AttendanceEventType.PRESENT_MARKED,
      oldPresent = 17,
      oldTotal = 20,
      newPresent = 18,
      newTotal = 21,
      timestamp = todayMs
    )

    assertEquals("Today", base.dateHeading(today = today, zoneId = zone))
    assertEquals("2:30 PM", base.formattedTime(zoneId = zone))
    assertEquals("Yesterday", base.copy(timestamp = yesterdayMs).dateHeading(today = today, zoneId = zone))
    assertEquals(
      olderDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)),
      base.copy(timestamp = olderMs).dateHeading(today = today, zoneId = zone)
    )
  }

  @Test
  fun `activity log prunes events older than 30 days and caps at 50 events`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AttendanceStorage(context)
    val nowMs = 1_700_000_000_000L
    val dayMs = 24L * 60L * 60L * 1000L

    val recent60 = (1..60).map { i ->
      AttendanceActivityEvent(
        id = "recent-$i",
        subjectName = "Subject $i",
        eventType = AttendanceEventType.PRESENT_MARKED,
        oldPresent = i,
        oldTotal = i + 2,
        newPresent = i + 1,
        newTotal = i + 3,
        timestamp = nowMs - (i * 60_000L)
      )
    }
    val oldEvent = AttendanceActivityEvent(
      id = "expired",
      subjectName = "Expired Subject",
      eventType = AttendanceEventType.ABSENT_MARKED,
      oldPresent = 5,
      oldTotal = 10,
      newPresent = 5,
      newTotal = 11,
      timestamp = nowMs - (31L * dayMs)
    )

    val pruned = storage.pruneActivityEvents(recent60 + oldEvent, nowMs)
    assertEquals(50, pruned.size)
    assertFalse(pruned.any { it.id == "expired" })
    assertEquals("recent-1", pruned.first().id)
    assertEquals("recent-50", pruned.last().id)
  }

  @Test
  fun `formatSyncTime formats today time and never state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val storage = AttendanceStorage(context)
    val zone = ZoneId.of("UTC")
    val today = LocalDate.of(2026, 11, 13)
    val todaySyncMs = ZonedDateTime.of(2026, 11, 13, 19, 43, 0, 0, zone).toInstant().toEpochMilli()
    val yesterdaySyncMs = ZonedDateTime.of(2026, 11, 12, 10, 5, 0, 0, zone).toInstant().toEpochMilli()

    assertEquals("Never", storage.formatSyncTime(0L, today = today, zoneId = zone))
    assertEquals("7:43 PM", storage.formatSyncTime(todaySyncMs, today = today, zoneId = zone))
    assertEquals("Nov 12, 10:05 AM", storage.formatSyncTime(yesterdaySyncMs, today = today, zoneId = zone))
  }

  @Test
  fun `erp status updates automatically on login sync start finish and session expiry`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val storage = AttendanceStorage(app)
    storage.setErpSessionValid(false)
    AttendanceForegroundService.setManualSyncing(false)

    val viewModel = DashboardViewModel(app)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Logged out initially
    assertEquals(ErpConnectionState.LOGIN_REQUIRED, viewModel.erpStatus.value.state)
    assertFalse(viewModel.erpStatus.value.isMonitoringInBackground)
    assertEquals("Never", viewModel.erpStatus.value.lastSyncedTime)

    // User logs in and foreground service starts
    storage.setErpSessionValid(true)
    val serviceController = Robolectric.buildService(AttendanceForegroundService::class.java)
    serviceController.create().startCommand(0, 0)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(ErpConnectionState.CONNECTED, viewModel.erpStatus.value.state)
    assertTrue(viewModel.erpStatus.value.isMonitoringInBackground)

    // Sync starts
    AttendanceForegroundService.setManualSyncing(true)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(ErpConnectionState.SYNCING, viewModel.erpStatus.value.state)

    // Sync finishes and saves attendance
    storage.saveAttendance(
      listOf(SubjectAttendance("CS101", "Algorithms", "Theory", 10, 9, 1, 0, "90.0")),
      emptyMap()
    )
    AttendanceForegroundService.setManualSyncing(false)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(ErpConnectionState.CONNECTED, viewModel.erpStatus.value.state)
    assertTrue(viewModel.erpStatus.value.isMonitoringInBackground)
    assertTrue(viewModel.erpStatus.value.lastSyncedTime != "Never")

    // Session expires and service stops
    AttendanceForegroundService.handleSessionExpired(app)
    serviceController.destroy()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(ErpConnectionState.LOGIN_REQUIRED, viewModel.erpStatus.value.state)
    assertFalse(viewModel.erpStatus.value.isMonitoringInBackground)
  }

  @Test
  fun `attendance change posts high importance heads-up notification separate from service notification`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowManager = Shadows.shadowOf(manager)
    manager.cancelAll()

    val event = AttendanceActivityEvent(
      id = "evt-1",
      subjectName = "Software Engineering",
      eventType = AttendanceEventType.PRESENT_MARKED,
      oldPresent = 17,
      oldTotal = 20,
      newPresent = 18,
      newTotal = 21,
      timestamp = System.currentTimeMillis()
    )

    AttendanceForegroundService.notifyAttendanceChanges(app, listOf(event))

    val alertChannel = manager.getNotificationChannel(AttendanceForegroundService.ATTENDANCE_CHANGES_CHANNEL_ID)
    assertNotNull(alertChannel)
    assertEquals(NotificationManager.IMPORTANCE_HIGH, alertChannel.importance)
    assertTrue(alertChannel.shouldVibrate())
    assertTrue(alertChannel.shouldShowLights())

    // Ensure channel is not recreated/overwritten when invoked again
    AttendanceForegroundService.ensureAttendanceChangesChannel(manager)
    assertEquals(
      NotificationManager.IMPORTANCE_HIGH,
      manager.getNotificationChannel(AttendanceForegroundService.ATTENDANCE_CHANGES_CHANNEL_ID).importance
    )

    val posted = shadowManager.allNotifications
    assertEquals(1, posted.size)
    val notification = posted.first()
    val statusBarNotifications = shadowManager.activeNotifications
    assertEquals(1, statusBarNotifications.size)
    assertNotEquals(AttendanceForegroundService.NOTIFICATION_ID, statusBarNotifications.first().id)
    assertNotEquals(AttendanceForegroundService.SESSION_EXPIRED_NOTIFICATION_ID, statusBarNotifications.first().id)

    assertEquals(AttendanceForegroundService.ATTENDANCE_CHANGES_CHANNEL_ID, notification.channelId)
    assertEquals(NotificationCompat.CATEGORY_MESSAGE, notification.category)
    assertNotNull(notification.contentIntent)
    assertTrue((notification.flags and Notification.FLAG_AUTO_CANCEL) != 0)
    assertEquals(0, notification.flags and Notification.FLAG_ONGOING_EVENT)
    assertTrue(notification.extras.getString(Notification.EXTRA_TITLE)?.contains("Software Engineering") == true)
    assertTrue(notification.extras.getString(Notification.EXTRA_TEXT)?.contains("17/20 \u2192 18/21") == true)
  }

  @Test
  fun `attendance change notification respects POST_NOTIFICATIONS permission and empty events`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowManager = Shadows.shadowOf(manager)
    manager.cancelAll()

    // Empty list should never post
    Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    AttendanceForegroundService.notifyAttendanceChanges(app, emptyList())
    assertEquals(0, shadowManager.allNotifications.size)

    // Denied permission on Android 13+ should not post
    Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    val event = AttendanceActivityEvent(
      id = "evt-2",
      subjectName = "Computer Networks",
      eventType = AttendanceEventType.ABSENT_MARKED,
      oldPresent = 10,
      oldTotal = 12,
      newPresent = 10,
      newTotal = 13,
      timestamp = System.currentTimeMillis()
    )
    AttendanceForegroundService.notifyAttendanceChanges(app, listOf(event))
    assertEquals(0, shadowManager.allNotifications.size)
  }

  @Test
  fun `profile scraper parses valid fields and rejects placeholder values`() {
    val validJson = """
      {
        "name": "Aditya Sharma",
        "rollNumber": "23BCS001",
        "course": "B.Tech CSE",
        "department": "Computer Science"
      }
    """.trimIndent()
    val parsed = ProfileScraper.parseProfileResult(validJson)
    assertNotNull(parsed)
    assertEquals("Aditya Sharma", parsed?.name)
    assertEquals("23BCS001", parsed?.rollNumber)
    assertEquals("B.Tech CSE", parsed?.course)
    assertEquals("Computer Science", parsed?.department)

    val degreeBranchAliasJson = """
      {
        "name": "Riya Verma",
        "rollNumber": "23BCS042",
        "degree": "B.Tech.",
        "branch": "Computer Science & Engineering"
      }
    """.trimIndent()
    val parsedAlias = ProfileScraper.parseProfileResult(degreeBranchAliasJson)
    assertNotNull(parsedAlias)
    assertEquals("B.Tech.", parsedAlias?.course)
    assertEquals("Computer Science & Engineering", parsedAlias?.department)

    val placeholderJson = """
      {
        "name": "Not Available",
        "rollNumber": "N/A",
        "course": "--Select--",
        "department": "-"
      }
    """.trimIndent()
    assertEquals(null, ProfileScraper.parseProfileResult(placeholderJson))
    assertEquals(null, ProfileScraper.parseProfileResult(null))
  }

  @Test
  fun `student profile storage and viewmodel replace previous user and show empty state when cleared`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val storage = AttendanceStorage(app)
    storage.clearStudentProfile()

    val viewModel = DashboardViewModel(app)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertFalse(viewModel.studentProfile.value.isAvailable)

    // Student A logs in
    val studentA = StudentProfile(
      name = "Aditya Sharma",
      rollNumber = "23BCS001",
      course = "B.Tech CSE",
      department = "Computer Science"
    )
    storage.saveStudentProfile(studentA)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(studentA, viewModel.studentProfile.value)

    // Login page / session switch clears stale Student A profile immediately
    storage.clearStudentProfile()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertFalse(viewModel.studentProfile.value.isAvailable)
    assertEquals("", viewModel.studentProfile.value.name)
    assertEquals("", viewModel.studentProfile.value.rollNumber)
    assertEquals("", viewModel.studentProfile.value.course)
    assertEquals("", viewModel.studentProfile.value.department)

    // Student B logs in and replaces stored profile
    val studentB = StudentProfile(
      name = "Riya Verma",
      rollNumber = "23BCS042",
      course = "B.Tech IT",
      department = "Information Technology"
    )
    storage.saveStudentProfile(studentB)
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertEquals(studentB, viewModel.studentProfile.value)
  }

  @Test
  fun `fresh install dashboard never shows manual profile setup dialog`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val storage = AttendanceStorage(app)
    storage.clearStudentProfile()
    val viewModel = DashboardViewModel(app)

    composeTestRule.setContent {
      MyApplicationTheme {
        DashboardScreen(
          viewModel = viewModel,
          onOpenErp = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Welcome to JECRC ERP").assertDoesNotExist()
    composeTestRule.onNodeWithText("Your Name").assertDoesNotExist()
    composeTestRule.onNodeWithText("Get Started").assertDoesNotExist()
    composeTestRule.onNodeWithText("No attendance synced yet").assertIsDisplayed()
  }

  @Test
  fun `profile screen displays not available when unsynced and shows degree and branch when synced`() {
    composeTestRule.setContent {
      MyApplicationTheme {
        ProfileScreen(
          studentProfile = StudentProfile(),
          targetAttendance = 75,
          avatarIndex = 0,
          expression = AvatarExpression.NEUTRAL,
          isDarkMode = false,
          onAvatarClick = {},
          onUpdateTarget = {},
          onToggleDarkMode = {},
          onOpenErp = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Name").assertIsDisplayed()
    composeTestRule.onNodeWithText("Roll Number").assertIsDisplayed()
    composeTestRule.onNodeWithText("Degree").assertIsDisplayed()
    composeTestRule.onNodeWithText("Branch").assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Edit Profile").assertDoesNotExist()
    // Header + 4 profile detail rows all display Not Available
    assertEquals(5, composeTestRule.onAllNodesWithText("Not Available").fetchSemanticsNodes().size)
  }

  @Test
  fun `erp portal screen shows Sync ERP button and instruction banner`() {
    composeTestRule.setContent {
      MyApplicationTheme {
        JecrcPortalScreen(
          showHintBanner = true,
          onDismissHintBanner = {},
          onNavigateToDashboard = {},
          onAttendanceSaved = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("read_attendance_fab").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sync ERP", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithText("Read attendance", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithText("Tap 'Sync ERP' to sync your latest attendance.").assertIsDisplayed()
  }
}
