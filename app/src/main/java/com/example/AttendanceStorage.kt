package com.example

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class SubjectRecord(
  val code: String,
  val name: String,
  val type: String,
  val total: Int,
  val present: Int,
  val absent: Int,
  val od: Int,
  val percent: Float
) {
  val percentFormatted: String
    get() = String.format("%.1f%%", percent)
}

data class SavedAttendanceData(
  val lastSynced: Long,
  val subjects: List<SubjectRecord>,
  val overall: Map<String, String>
) {
  val totalPresent: Int
    get() = subjects.sumOf { it.present }

  val totalAbsent: Int
    get() = subjects.sumOf { it.absent }

  val totalClasses: Int
    get() = subjects.sumOf { it.total }

  val overallPercent: Float
    get() = if (totalClasses > 0) (totalPresent.toFloat() / totalClasses * 100f) else 0f

  val overallPercentFormatted: String
    get() = String.format("%.1f%%", overallPercent)
}

data class TrendDataPoint(
  val dayOffset: Int, // 0 = 29 days ago, 29 = Today
  val dateFormatted: String, // e.g. "Oct 12"
  val percent: Float,
  val present: Int,
  val total: Int
)

enum class AttendanceEventType(val label: String) {
  PRESENT_MARKED("Present Marked"),
  ABSENT_MARKED("Absent Marked"),
  OD_MARKED("OD Marked"),
  CLASSES_MARKED("Present & Absent Marked"),
  ATTENDANCE_CORRECTED("Attendance Corrected");

  companion object {
    fun fromValue(value: String): AttendanceEventType {
      return entries.firstOrNull { it.name == value || it.label == value }
        ?: ATTENDANCE_CORRECTED
    }
  }
}

data class AttendanceActivityEvent(
  val id: String,
  val subjectName: String,
  val eventType: AttendanceEventType,
  val oldPresent: Int,
  val oldTotal: Int,
  val newPresent: Int,
  val newTotal: Int,
  val timestamp: Long
) {
  val changeText: String
    get() = "$oldPresent/$oldTotal \u2192 $newPresent/$newTotal"

  fun formattedTime(zoneId: ZoneId = ZoneId.systemDefault()): String {
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
    return dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
  }

  fun localDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
    return Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
  }

  fun dateHeading(
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault()
  ): String {
    val eventDate = localDate(zoneId)
    return when {
      eventDate == today -> "Today"
      eventDate == today.minusDays(1) -> "Yesterday"
      eventDate.year == today.year -> eventDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
      else -> eventDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))
    }
  }
}

data class StudentProfile(
  val name: String = "",
  val rollNumber: String = "",
  val course: String = "",
  val department: String = ""
) {
  val isAvailable: Boolean
    get() = name.isNotBlank() || rollNumber.isNotBlank() || course.isNotBlank() || department.isNotBlank()
}

class AttendanceStorage(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences("jecrc_attendance_prefs", Context.MODE_PRIVATE)

  companion object {
    internal const val KEY_ATTENDANCE_JSON = "key_attendance_json"
    private const val KEY_RECENT_CHANGES = "key_recent_changes"
    internal const val KEY_ACTIVITY_EVENTS = "key_activity_events"
    internal const val KEY_STUDENT_PROFILE = "key_student_profile"
    private const val KEY_STUDENT_NAME = "key_student_name"
    private const val KEY_STUDENT_ROLL = "key_student_roll"
    private const val KEY_TARGET_ATTENDANCE = "key_target_attendance"
    private const val KEY_SNAPSHOTS = "key_daily_snapshots"
    private const val KEY_AVATAR_INDEX = "key_avatar_index"
    private const val KEY_DARK_MODE = "key_dark_mode"
    internal const val KEY_ERP_SESSION_VALID = "key_erp_session_valid"
    private const val DEFAULT_TARGET = 75
  }

  fun getStudentProfile(): StudentProfile {
    val raw = prefs.getString(KEY_STUDENT_PROFILE, null)
    if (!raw.isNullOrBlank()) {
      return try {
        val json = JSONObject(raw)
        StudentProfile(
          name = json.optString("name", "").trim(),
          rollNumber = json.optString("rollNumber", "").trim(),
          course = json.optString("course", "").trim(),
          department = json.optString("department", "").trim()
        )
      } catch (_: Exception) {
        StudentProfile()
      }
    }

    val legacyName = prefs.getString(KEY_STUDENT_NAME, "")?.trim().orEmpty()
    val legacyRoll = prefs.getString(KEY_STUDENT_ROLL, "")?.trim().orEmpty()
    return if (legacyName.isNotBlank() || legacyRoll.isNotBlank()) {
      StudentProfile(name = legacyName, rollNumber = legacyRoll)
    } else {
      StudentProfile()
    }
  }

  fun saveStudentProfile(profile: StudentProfile) {
    val normalized = StudentProfile(
      name = profile.name.trim(),
      rollNumber = profile.rollNumber.trim(),
      course = profile.course.trim(),
      department = profile.department.trim()
    )
    val json = JSONObject().apply {
      put("name", normalized.name)
      put("rollNumber", normalized.rollNumber)
      put("course", normalized.course)
      put("department", normalized.department)
    }
    prefs.edit()
      .putString(KEY_STUDENT_PROFILE, json.toString())
      .remove(KEY_STUDENT_NAME)
      .remove(KEY_STUDENT_ROLL)
      .apply()
  }

  fun clearStudentProfile() {
    prefs.edit()
      .remove(KEY_STUDENT_PROFILE)
      .remove(KEY_STUDENT_NAME)
      .remove(KEY_STUDENT_ROLL)
      .apply()
  }

  fun getStudentName(): String {
    return getStudentProfile().name
  }

  fun saveStudentName(name: String) {
    saveStudentProfile(getStudentProfile().copy(name = name.trim()))
  }

  fun getStudentRoll(): String {
    return getStudentProfile().rollNumber
  }

  fun saveStudentRoll(roll: String) {
    saveStudentProfile(getStudentProfile().copy(rollNumber = roll.trim()))
  }

  fun getAvatarIndex(): Int {
    return prefs.getInt(KEY_AVATAR_INDEX, 0).coerceIn(0, 7)
  }

  fun saveAvatarIndex(index: Int) {
    prefs.edit().putInt(KEY_AVATAR_INDEX, index.coerceIn(0, 7)).apply()
  }

  fun isDarkMode(): Boolean {
    return prefs.getBoolean(KEY_DARK_MODE, false)
  }

  fun saveDarkMode(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
  }

  fun isErpSessionValid(): Boolean {
    return prefs.getBoolean(KEY_ERP_SESSION_VALID, false)
  }

  fun setErpSessionValid(valid: Boolean) {
    prefs.edit().putBoolean(KEY_ERP_SESSION_VALID, valid).apply()
  }

  fun isProfileSetup(): Boolean {
    return getStudentProfile().isAvailable
  }

  fun getTargetAttendance(): Int {
    return prefs.getInt(KEY_TARGET_ATTENDANCE, DEFAULT_TARGET).coerceIn(50, 95)
  }

  fun saveTargetAttendance(target: Int) {
    prefs.edit().putInt(KEY_TARGET_ATTENDANCE, target.coerceIn(50, 95)).apply()
  }

  fun getActivityEvents(nowMs: Long = System.currentTimeMillis()): List<AttendanceActivityEvent> {
    val raw = prefs.getString(KEY_ACTIVITY_EVENTS, null) ?: return emptyList()
    return try {
      val jsonArray = JSONArray(raw)
      val list = mutableListOf<AttendanceActivityEvent>()
      for (i in 0 until jsonArray.length()) {
        val obj = jsonArray.optJSONObject(i) ?: continue
        val subjectName = obj.optString("subjectName", "").trim()
        if (subjectName.isBlank()) continue
        list.add(
          AttendanceActivityEvent(
            id = obj.optString("id", UUID.randomUUID().toString()),
            subjectName = subjectName,
            eventType = AttendanceEventType.fromValue(obj.optString("eventType", "")),
            oldPresent = obj.optInt("oldPresent", 0),
            oldTotal = obj.optInt("oldTotal", 0),
            newPresent = obj.optInt("newPresent", 0),
            newTotal = obj.optInt("newTotal", 0),
            timestamp = obj.optLong("timestamp", 0L)
          )
        )
      }
      pruneActivityEvents(list, nowMs)
    } catch (_: Exception) {
      emptyList()
    }
  }

  internal fun pruneActivityEvents(
    events: List<AttendanceActivityEvent>,
    nowMs: Long = System.currentTimeMillis()
  ): List<AttendanceActivityEvent> {
    val thirtyDaysAgoMs = nowMs - (30L * 24L * 60L * 60L * 1000L)
    return events
      .filter { it.timestamp >= thirtyDaysAgoMs }
      .sortedByDescending { it.timestamp }
      .take(50)
  }

  private fun saveActivityEvents(events: List<AttendanceActivityEvent>) {
    val jsonArray = JSONArray()
    for (event in events) {
      val obj = JSONObject().apply {
        put("id", event.id)
        put("subjectName", event.subjectName)
        put("eventType", event.eventType.name)
        put("oldPresent", event.oldPresent)
        put("oldTotal", event.oldTotal)
        put("newPresent", event.newPresent)
        put("newTotal", event.newTotal)
        put("timestamp", event.timestamp)
      }
      jsonArray.put(obj)
    }
    prefs.edit()
      .putString(KEY_ACTIVITY_EVENTS, jsonArray.toString())
      .remove(KEY_RECENT_CHANGES)
      .apply()
  }

  fun getSavedAttendance(): SavedAttendanceData? {
    val raw = prefs.getString(KEY_ATTENDANCE_JSON, null) ?: return null
    return try {
      val json = JSONObject(raw)
      val lastSynced = json.optLong("lastSynced", 0L)

      val subjectsArray = json.optJSONArray("subjects") ?: JSONArray()
      val subjectsList = mutableListOf<SubjectRecord>()
      for (i in 0 until subjectsArray.length()) {
        val obj = subjectsArray.getJSONObject(i)
        val total = obj.optInt("total", 0)
        val present = obj.optInt("present", 0)
        val percent = if (total > 0) (present.toFloat() / total * 100f) else 0f

        subjectsList.add(
          SubjectRecord(
            code = obj.optString("code", "").trim(),
            name = obj.optString("name", "").trim(),
            type = obj.optString("type", "").trim(),
            total = total,
            present = present,
            absent = obj.optInt("absent", 0),
            od = obj.optInt("od", 0),
            percent = percent
          )
        )
      }

      val overallObj = json.optJSONObject("overall") ?: JSONObject()
      val overallMap = mutableMapOf<String, String>()
      val keys = overallObj.keys()
      while (keys.hasNext()) {
        val key = keys.next()
        overallMap[key] = overallObj.optString(key, "")
      }

      SavedAttendanceData(
        lastSynced = lastSynced,
        subjects = subjectsList,
        overall = overallMap
      )
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Compares new scraped numbers with previous ones, records structured activity events
   * (retaining the most recent 30 days or 50 events, whichever is smaller),
   * saves snapshot for today, and saves the new attendance data.
   */
  fun saveAttendance(
    newSubjects: List<SubjectAttendance>,
    newOverall: Map<String, String>
  ): List<AttendanceActivityEvent> {
    val nowMs = System.currentTimeMillis()
    val oldData = getSavedAttendance()
    val oldSubjectsMap = oldData?.subjects?.associateBy { it.code.ifBlank { it.name } } ?: emptyMap()

    val detectedEvents = mutableListOf<AttendanceActivityEvent>()

    if (oldData != null && oldData.subjects.isNotEmpty()) {
      for (newSub in newSubjects) {
        val key = newSub.code.ifBlank { newSub.name }
        val oldSub = oldSubjectsMap[key]
        // Never display course codes; always use the full subject name
        val subjectName = newSub.name.trim().ifBlank { oldSub?.name?.trim().orEmpty() }.ifBlank { "Subject" }

        if (oldSub != null) {
          val deltaPresent = newSub.present - oldSub.present
          val deltaAbsent = newSub.absent - oldSub.absent
          val deltaTotal = newSub.total - oldSub.total
          val deltaOd = newSub.od - oldSub.od

          if (deltaTotal != 0 || deltaPresent != 0 || deltaAbsent != 0 || deltaOd != 0) {
            val eventType = when {
              deltaPresent > 0 && deltaAbsent <= 0 -> AttendanceEventType.PRESENT_MARKED
              deltaAbsent > 0 && deltaPresent <= 0 -> AttendanceEventType.ABSENT_MARKED
              deltaPresent == 0 && deltaTotal > 0 && deltaOd == 0 -> AttendanceEventType.ABSENT_MARKED
              deltaOd > 0 && deltaPresent == 0 && deltaAbsent == 0 -> AttendanceEventType.OD_MARKED
              deltaPresent > 0 && deltaAbsent > 0 -> AttendanceEventType.CLASSES_MARKED
              else -> AttendanceEventType.ATTENDANCE_CORRECTED
            }

            detectedEvents.add(
              AttendanceActivityEvent(
                id = UUID.randomUUID().toString(),
                subjectName = subjectName,
                eventType = eventType,
                oldPresent = oldSub.present,
                oldTotal = oldSub.total,
                newPresent = newSub.present,
                newTotal = newSub.total,
                timestamp = nowMs
              )
            )
          }
        }
      }
    }

    // Merge with previous activity events and keep only the most recent 30 days or 50 events
    val existingEvents = getActivityEvents(nowMs)
    val updatedEvents = pruneActivityEvents(detectedEvents + existingEvents, nowMs)
    saveActivityEvents(updatedEvents)

    // Prepare JSON payload
    val rootJson = JSONObject()
    rootJson.put("lastSynced", nowMs)

    val subjectsArray = JSONArray()
    for (sub in newSubjects) {
      val subObj = JSONObject()
      subObj.put("code", sub.code)
      subObj.put("name", sub.name)
      subObj.put("type", sub.type)
      subObj.put("total", sub.total)
      subObj.put("present", sub.present)
      subObj.put("absent", sub.absent)
      subObj.put("od", sub.od)
      subjectsArray.put(subObj)
    }
    rootJson.put("subjects", subjectsArray)

    val overallObj = JSONObject()
    for ((k, v) in newOverall) {
      overallObj.put(k, v)
    }
    rootJson.put("overall", overallObj)

    prefs.edit()
      .putString(KEY_ATTENDANCE_JSON, rootJson.toString())
      .apply()

    // Record today's snapshot
    recordTodaySnapshot(newSubjects)

    return detectedEvents
  }

  private fun recordTodaySnapshot(subjects: List<SubjectAttendance>) {
    try {
      val now = LocalDateTime.now()
      val dateFormatted = now.format(DateTimeFormatter.ofPattern("MMM dd", Locale.ENGLISH))
      val totalPresent = subjects.sumOf { it.present }
      val totalClasses = subjects.sumOf { it.total }
      val percent = if (totalClasses > 0) (totalPresent.toFloat() / totalClasses * 100f) else 0f

      val raw = prefs.getString(KEY_SNAPSHOTS, "[]") ?: "[]"
      val array = try {
        if (raw.trim().startsWith("[")) JSONArray(raw) else JSONArray()
      } catch (_: Exception) {
        JSONArray()
      }

      val newObj = JSONObject().apply {
        put("timestamp", System.currentTimeMillis())
        put("dateFormatted", dateFormatted)
        put("present", totalPresent)
        put("total", totalClasses)
        put("percent", percent.toDouble())
      }

      array.put(newObj)

      // Keep only up to 30 latest real snapshots
      val trimmedArray = JSONArray()
      val startIdx = maxOf(0, array.length() - 30)
      for (i in startIdx until array.length()) {
        trimmedArray.put(array.getJSONObject(i))
      }

      prefs.edit().putString(KEY_SNAPSHOTS, trimmedArray.toString()).apply()
    } catch (_: Exception) {
      // Ignored
    }
  }

  /**
   * Retrieves real attendance trend data built strictly from saved sync snapshots.
   * Never generates or simulates fake points.
   */
  fun getThirtyDayTrend(savedData: SavedAttendanceData?): List<TrendDataPoint> {
    if (savedData == null || savedData.subjects.isEmpty()) return emptyList()

    val raw = prefs.getString(KEY_SNAPSHOTS, "[]") ?: "[]"
    val array = try {
      if (raw.trim().startsWith("[")) JSONArray(raw) else JSONArray()
    } catch (_: Exception) {
      JSONArray()
    }

    val result = mutableListOf<TrendDataPoint>()
    for (i in 0 until array.length()) {
      val obj = array.getJSONObject(i)
      val present = obj.optInt("present", 0)
      val total = obj.optInt("total", 0)
      val percent = obj.optDouble("percent", if (total > 0) (present.toFloat() / total * 100f).toDouble() else 0.0).toFloat()
      val dateFormatted = obj.optString("dateFormatted", "Sync ${i + 1}")

      result.add(
        TrendDataPoint(
          dayOffset = i,
          dateFormatted = dateFormatted,
          percent = percent,
          present = present,
          total = total
        )
      )
    }

    return result
  }

  fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return "Never synced"
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
      minutes < 1 -> "Just now"
      minutes == 1L -> "1 min ago"
      minutes < 60 -> "$minutes min ago"
      hours == 1L -> "1 hour ago"
      hours < 24 -> "$hours hours ago"
      days == 1L -> "1 day ago"
      else -> "$days days ago"
    }
  }

  fun formatSyncTime(
    timestamp: Long,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault()
  ): String {
    if (timestamp <= 0L) return "Never"
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
    return if (dateTime.toLocalDate() == today) {
      dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    } else {
      dateTime.format(DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH))
    }
  }

  fun registerPreferenceChangeListener(
    listener: SharedPreferences.OnSharedPreferenceChangeListener
  ) {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  fun unregisterPreferenceChangeListener(
    listener: SharedPreferences.OnSharedPreferenceChangeListener
  ) {
    prefs.unregisterOnSharedPreferenceChangeListener(listener)
  }
}
