package com.example

import org.json.JSONObject
import org.json.JSONTokener

data class SubjectAttendance(
  val code: String,
  val name: String,
  val type: String,
  val total: Int,
  val present: Int,
  val absent: Int,
  val od: Int,
  val percent: String
) {
  fun displayLine(): String {
    val cleanPercent = percent.trim().removeSuffix("%")
    val formattedPercent = if (cleanPercent.isNotEmpty()) "$cleanPercent%" else "0%"
    return "$code $name: $present/$total ($formattedPercent)"
  }
}

data class AttendanceResult(
  val status: String,
  val subjects: List<SubjectAttendance>,
  val overall: Map<String, String>,
  val errorMessage: String? = null
)

object AttendanceScraper {

  const val SCRAPE_ATTENDANCE_JS = """
(function() {
  try {
    var subjects = [];
    var links = document.querySelectorAll('a[id*="lvAttendanceDetails"]');
    for (var i = 0; i < links.length; i++) {
      var a = links[i];
      if (a.id && a.id.indexOf('lnkccode') !== -1) {
        var row = a.closest('tr');
        if (row) {
          var cells = row.querySelectorAll('td');
          if (cells.length >= 8) {
            var code = (a.innerText || a.textContent || '').trim();
            var name = (cells[1].innerText || cells[1].textContent || '').trim();
            var type = (cells[2].innerText || cells[2].textContent || '').trim();
            var total = parseInt((cells[3].innerText || cells[3].textContent || '').trim(), 10) || 0;
            var present = parseInt((cells[4].innerText || cells[4].textContent || '').trim(), 10) || 0;
            var absent = parseInt((cells[5].innerText || cells[5].textContent || '').trim(), 10) || 0;
            var od = parseInt((cells[6].innerText || cells[6].textContent || '').trim(), 10) || 0;
            var percent = (cells[7].innerText || cells[7].textContent || '').trim();
            subjects.push({
              code: code,
              name: name,
              type: type,
              total: total,
              present: present,
              absent: absent,
              od: od,
              percent: percent
            });
          }
        }
      }
    }

    var overall = {};
    var overallDiv = document.getElementById('ctl00_ContentPlaceHolder1_divlabelAttCount');
    if (overallDiv) {
      var rows = overallDiv.querySelectorAll('tr');
      for (var j = 0; j < rows.length; j++) {
        var tds = rows[j].querySelectorAll('td');
        if (tds.length >= 2) {
          var label = (tds[0].innerText || tds[0].textContent || '').trim();
          var val = (tds[1].innerText || tds[1].textContent || '').trim();
          if (label) {
            overall[label] = val;
          }
        }
      }
    }

    return JSON.stringify({
      status: 'success',
      subjects: subjects,
      overall: overall
    });
  } catch (e) {
    return JSON.stringify({
      status: 'error',
      message: (e && e.message) ? e.message : String(e),
      subjects: [],
      overall: {}
    });
  }
})();
"""

  fun parseResult(rawResult: String?): AttendanceResult {
    if (rawResult.isNullOrBlank() || rawResult == "null") {
      return AttendanceResult(
        status = "empty",
        subjects = emptyList(),
        overall = emptyMap()
      )
    }

    return try {
      val jsonString = unwrapJsonString(rawResult)
      val json = JSONObject(jsonString)
      val status = json.optString("status", "unknown")
      val errorMessage = json.optString("message", null)

      val subjectsList = mutableListOf<SubjectAttendance>()
      val subjectsArray = json.optJSONArray("subjects")
      if (subjectsArray != null) {
        for (i in 0 until subjectsArray.length()) {
          val item = subjectsArray.getJSONObject(i)
          subjectsList.add(
            SubjectAttendance(
              code = item.optString("code", "").trim(),
              name = item.optString("name", "").trim(),
              type = item.optString("type", "").trim(),
              total = item.optInt("total", 0),
              present = item.optInt("present", 0),
              absent = item.optInt("absent", 0),
              od = item.optInt("od", 0),
              percent = item.optString("percent", "").trim()
            )
          )
        }
      }

      val overallMap = mutableMapOf<String, String>()
      val overallObj = json.optJSONObject("overall")
      if (overallObj != null) {
        val keys = overallObj.keys()
        while (keys.hasNext()) {
          val key = keys.next()
          overallMap[key] = overallObj.optString(key, "").trim()
        }
      }

      AttendanceResult(
        status = status,
        subjects = subjectsList,
        overall = overallMap,
        errorMessage = errorMessage
      )
    } catch (e: Exception) {
      AttendanceResult(
        status = "error",
        subjects = emptyList(),
        overall = emptyMap(),
        errorMessage = e.message
      )
    }
  }

  private fun unwrapJsonString(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
      return try {
        val parsed = JSONTokener(trimmed).nextValue()
        if (parsed is String) parsed else trimmed
      } catch (_: Exception) {
        trimmed.substring(1, trimmed.length - 1)
          .replace("\\\"", "\"")
          .replace("\\\\", "\\")
      }
    }
    return trimmed
  }
}
