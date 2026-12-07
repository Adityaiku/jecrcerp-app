package com.example

import android.webkit.WebView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import kotlin.coroutines.resume

/**
 * Reusable destinations for ERP automation (Attendance, Timetable, Assignments, Fees).
 */
enum class ErpDestination(
  val displayName: String,
  val menuPostBackCode: String,
  val pageKeywords: List<String>,
  val tabButtonId: String
) {
  Attendance(
    displayName = "Attendance Details",
    menuPostBackCode = "2", // Academic
    pageKeywords = listOf("student related"),
    tabButtonId = "ctl00_ContentPlaceHolder1_btnAttendanceDetails"
  ),
  Timetable(
    displayName = "Timetable",
    menuPostBackCode = "2",
    pageKeywords = listOf("student related", "timetable"),
    tabButtonId = "ctl00_ContentPlaceHolder1_btnTimeTable"
  ),
  Assignments(
    displayName = "Assignments",
    menuPostBackCode = "2",
    pageKeywords = listOf("student related", "assignment"),
    tabButtonId = "ctl00_ContentPlaceHolder1_btnAssignment"
  ),
  Fees(
    displayName = "Fee Details",
    menuPostBackCode = "3",
    pageKeywords = listOf("fee", "fees"),
    tabButtonId = "ctl00_ContentPlaceHolder1_btnFeeDetails"
  ),
  Profile(
    displayName = "Student Profile",
    menuPostBackCode = "2",
    pageKeywords = listOf("student related", "profile", "student info", "personal"),
    tabButtonId = "ctl00_ContentPlaceHolder1_btnStudentInfo"
  )
}

sealed interface ErpNavStatus {
  object Idle : ErpNavStatus
  data class InProgress(val stepDescription: String) : ErpNavStatus
  data class Completed(val message: String) : ErpNavStatus
  data class Error(val friendlyMessage: String) : ErpNavStatus
}

object ErpNavigator {

  /**
   * Executes JavaScript and safely unwraps the resulting JSON string on Dispatchers.Main.
   */
  suspend fun evalJs(webView: WebView, script: String): String = withContext(Dispatchers.Main) {
    suspendCancellableCoroutine { cont ->
      webView.evaluateJavascript(script) { raw ->
        val unwrapped = unwrapJsString(raw)
        if (cont.isActive) {
          cont.resume(unwrapped)
        }
      }
    }
  }

  /**
   * Periodically checks a DOM condition without fixed delays, resolving as soon as the
   * condition returns a non-null, non-"NOT_YET" value, or until timeout.
   */
  suspend fun waitForCondition(
    webView: WebView,
    timeoutMs: Long = 15000L,
    pollIntervalMs: Long = 250L,
    checkScript: String
  ): String? {
    val startTime = System.currentTimeMillis()
    while (System.currentTimeMillis() - startTime < timeoutMs) {
      try {
        val result = evalJs(webView, checkScript)
        if (result.isNotBlank() && result != "null" && result != "NOT_YET" && result != "false") {
          return result
        }
      } catch (e: Exception) {
        if (e is CancellationException) throw e
      }
      delay(pollIntervalMs)
    }
    return null
  }

  /**
   * Performs the automated navigation flow:
   * 1. Wait for user login (if not logged in).
   * 2. Open Academic menu via __doPostBack('ctl00$mainMenu', '2').
   * 3. Wait until the page finishes updating.
   * 4. Navigate to the Student Related page using its dynamic link.
   * 5. Wait until that page is fully loaded.
   * 6. Find the element with id: ctl00_ContentPlaceHolder1_btnAttendanceDetails.
   * 7. Open the Attendance Details tab by triggering a real user click.
   * 8. Wait until the attendance table exists in the DOM.
   * 9. Callback to trigger attendance parsing.
   */
  suspend fun navigateToAttendanceAndScrape(
    webView: WebView,
    destination: ErpDestination = ErpDestination.Attendance,
    onStatusUpdate: (ErpNavStatus) -> Unit,
    onReadyToScrape: () -> Unit
  ) {
    try {
      // Step 0: Check if attendance table is ALREADY visible in the DOM
      val alreadyOnAttendance = evalJs(
        webView,
        """
        (function() {
          var rows = document.querySelectorAll('a[id*="lnkccode"]');
          var div = document.getElementById('ctl00_ContentPlaceHolder1_divlabelAttCount');
          return (rows.length > 0 || div !== null) ? 'YES' : 'NO';
        })();
        """.trimIndent()
      )

      if (alreadyOnAttendance == "YES") {
        onStatusUpdate(ErpNavStatus.InProgress("Reading attendance table..."))
        onReadyToScrape()
        return
      }

      // Step 1: Verify login state
      onStatusUpdate(ErpNavStatus.InProgress("Checking ERP login state..."))
      val loginState = waitForCondition(
        webView = webView,
        timeoutMs = 45000L, // Allow user time to complete captcha/login if currently on login screen
        pollIntervalMs = 500L,
        checkScript = """
        (function() {
          var hasLoginForm = !!(
            document.getElementById('txtUserName') || 
            document.getElementById('txtPassword') || 
            document.getElementById('txtcaptcha')
          );
          var hasMenu = !!(
            document.getElementById('ctl00_mainMenu') || 
            document.querySelector('[id*="mainMenu"]') || 
            typeof __doPostBack === 'function'
          );
          var hasAttendanceTab = !!document.getElementById('${destination.tabButtonId}');
          var hasAttendanceTable = document.querySelectorAll('a[id*="lnkccode"]').length > 0;

          if (hasAttendanceTable || hasAttendanceTab) {
            return 'ON_PAGE';
          }
          if (!hasLoginForm && hasMenu) {
            return 'LOGGED_IN';
          }
          return 'NOT_YET';
        })();
        """.trimIndent()
      )

      if (loginState == null) {
        onStatusUpdate(
          ErpNavStatus.Error("Please log in to the ERP portal first, then tap Sync ERP.")
        )
        return
      }

      // If already on the Student Related page with the Attendance Details tab button
      val hasTabButton = evalJs(
        webView,
        "!!document.getElementById('${destination.tabButtonId}')"
      )

      if (hasTabButton != "true") {
        // Step 2 & 3: Open Academic menu (__doPostBack('ctl00$mainMenu','2'))
        onStatusUpdate(ErpNavStatus.InProgress("Opening Academic menu..."))
        val postBackResult = evalJs(
          webView,
          """
          (function() {
            if (typeof __doPostBack === 'function') {
              __doPostBack('ctl00${'$'}mainMenu', '${destination.menuPostBackCode}');
              return 'POSTBACK_CALLED';
            }
            return 'NO_POSTBACK';
          })();
          """.trimIndent()
        )

        if (postBackResult == "NO_POSTBACK") {
          onStatusUpdate(
            ErpNavStatus.Error("Academic menu could not be opened automatically. Please tap Academic on the portal.")
          )
          return
        }

        // Step 4 & 5: Wait for and click the "Student Related" page link
        onStatusUpdate(ErpNavStatus.InProgress("Navigating to Student Related page..."))
        val clickStudentPage = waitForCondition(
          webView = webView,
          timeoutMs = 15000L,
          pollIntervalMs = 250L,
          checkScript = """
          (function() {
            var links = document.querySelectorAll('a');
            for (var i = 0; i < links.length; i++) {
              var a = links[i];
              var text = (a.innerText || a.textContent || '').trim().toLowerCase();
              if (text.indexOf('student related') !== -1) {
                a.click();
                return 'CLICKED';
              }
            }
            // Fallback match on id or href
            for (var j = 0; j < links.length; j++) {
              var a2 = links[j];
              var id = (a2.id || '').toLowerCase();
              var href = (a2.getAttribute('href') || '').toLowerCase();
              if (id.indexOf('studentrelated') !== -1 || href.indexOf('studentrelated') !== -1) {
                a2.click();
                return 'CLICKED';
              }
            }
            return 'NOT_YET';
          })();
          """.trimIndent()
        )

        if (clickStudentPage == null) {
          onStatusUpdate(
            ErpNavStatus.Error("Could not locate Student Related link. Please open Academic > Student Related manually.")
          )
          return
        }
      }

      // Step 6 & 7: Find and click Attendance Details tab button
      onStatusUpdate(ErpNavStatus.InProgress("Opening Attendance Details tab..."))
      val clickAttendanceTab = waitForCondition(
        webView = webView,
        timeoutMs = 15000L,
        pollIntervalMs = 250L,
        checkScript = """
        (function() {
          var btn = document.getElementById('${destination.tabButtonId}');
          if (!btn) {
            btn = document.querySelector('[id*="btnAttendanceDetails"]');
          }
          if (btn) {
            btn.click();
            return 'CLICKED';
          }
          return 'NOT_YET';
        })();
        """.trimIndent()
      )

      if (clickAttendanceTab == null) {
        onStatusUpdate(
          ErpNavStatus.Error("Could not find the Attendance Details tab. Please select Attendance Details on screen.")
        )
        return
      }

      // Step 8: Wait until attendance table exists in the DOM
      onStatusUpdate(ErpNavStatus.InProgress("Waiting for attendance records to load..."))
      val tableFound = waitForCondition(
        webView = webView,
        timeoutMs = 15000L,
        pollIntervalMs = 250L,
        checkScript = """
        (function() {
          var rows = document.querySelectorAll('a[id*="lnkccode"]');
          var div = document.getElementById('ctl00_ContentPlaceHolder1_divlabelAttCount');
          if (rows.length > 0 || div !== null) {
            return 'READY';
          }
          return 'NOT_YET';
        })();
        """.trimIndent()
      )

      if (tableFound == null) {
        onStatusUpdate(
          ErpNavStatus.Error("Attendance records did not load in time. Please tap Sync ERP again.")
        )
        return
      }

      // Step 9: Ready to scrape
      onStatusUpdate(ErpNavStatus.InProgress("Parsing attendance data..."))
      onReadyToScrape()

    } catch (e: Exception) {
      if (e is CancellationException) throw e
      onStatusUpdate(
        ErpNavStatus.Error("Navigation error: ${e.localizedMessage ?: "Unexpected error"}")
      )
    }
  }

  /**
   * Navigates automatically from an authenticated ERP page to the Student Profile /
   * Student Information section and scrapes the currently logged-in StudentProfile.
   * Returns null if profile details cannot be loaded or parsed.
   */
  suspend fun scrapeProfileFromCurrentSession(webView: WebView): StudentProfile? {
    return try {
      // 1. Check if current DOM already exposes complete student profile info
      val currentRaw = evalJs(webView, ProfileScraper.SCRAPE_PROFILE_JS)
      val currentProfile = ProfileScraper.parseProfileResult(currentRaw)
      if (currentProfile != null &&
        currentProfile.name.isNotBlank() &&
        currentProfile.rollNumber.isNotBlank() &&
        currentProfile.course.isNotBlank() &&
        currentProfile.department.isNotBlank()
      ) {
        return currentProfile
      }

      var bestProfile: StudentProfile? = currentProfile

      // 2. Try clicking a direct Profile / Student Details link or tab if present
      val clickedDirectProfile = evalJs(
        webView,
        """
        (function() {
          var candidates = document.querySelectorAll('a, button, input[type="button"], input[type="submit"]');
          var keywords = [
            'student details', 'student information', 'student profile', 'my profile',
            'personal detail', 'personal info', 'basic detail', 'student info', 'student detail',
            'btnstudentdetail', 'btnstuddetail', 'btnstudentinfo', 'btnstudinfo', 'btnstuinfo',
            'btnpersonal', 'btnbasicdetail', 'btnprofile', 'profile'
          ];
          for (var k = 0; k < keywords.length; k++) {
            var kw = keywords[k];
            for (var i = 0; i < candidates.length; i++) {
              var el = candidates[i];
              var text = (el.innerText || el.textContent || el.value || '').trim().toLowerCase();
              var id = (el.id || '').toLowerCase();
              var href = (el.getAttribute && el.getAttribute('href') ? el.getAttribute('href') : '').toLowerCase();
              if (text.indexOf('logout') !== -1 || text.indexOf('password') !== -1 || text.indexOf('photo') !== -1 || text.indexOf('attendance') !== -1) continue;
              if (kw === 'profile' && text !== 'profile' && id.indexOf('profile') === -1) continue;
              if (text.indexOf(kw) !== -1 || id.indexOf(kw) !== -1 || href.indexOf(kw) !== -1) {
                el.click();
                return 'CLICKED';
              }
            }
          }
          return 'NOT_FOUND';
        })();
        """.trimIndent()
      )

      if (clickedDirectProfile == "CLICKED") {
        val loadedRaw = waitForCondition(
          webView = webView,
          timeoutMs = 8000L,
          pollIntervalMs = 250L,
          checkScript = """
          (function() {
            var res = ${ProfileScraper.SCRAPE_PROFILE_JS};
            try {
              var p = JSON.parse(res);
              if (p.course && p.department) return res;
            } catch (e) {}
            return 'NOT_YET';
          })();
          """.trimIndent()
        )
        val parsedAfterDirect = ProfileScraper.parseProfileResult(loadedRaw)
          ?: ProfileScraper.parseProfileResult(evalJs(webView, ProfileScraper.SCRAPE_PROFILE_JS))
        bestProfile = mergeProfiles(bestProfile, parsedAfterDirect)
        if (bestProfile != null &&
          bestProfile.name.isNotBlank() &&
          bestProfile.rollNumber.isNotBlank() &&
          bestProfile.course.isNotBlank() &&
          bestProfile.department.isNotBlank()
        ) {
          return bestProfile
        }
      }

      // 3. Otherwise open Academic menu -> Student Related page, then inspect/click Student Details tab
      val onStudentRelated = evalJs(
        webView,
        """
        !!(
          document.getElementById('ctl00_ContentPlaceHolder1_btnAttendanceDetails') ||
          document.getElementById('ctl00_ContentPlaceHolder1_btnStudentInfo') ||
          document.getElementById('ctl00_ContentPlaceHolder1_btnStudentDetails') ||
          document.getElementById('ctl00_ContentPlaceHolder1_btnPersonalDetails') ||
          document.querySelector('[id*="btnAttendanceDetails"], [id*="btnStudentInfo"], [id*="btnStudentDetail"], [id*="btnStudDetail"]')
        )
        """.trimIndent()
      )

      if (onStudentRelated != "true") {
        val postBackResult = evalJs(
          webView,
          """
          (function() {
            if (typeof __doPostBack === 'function') {
              __doPostBack('ctl00${'$'}mainMenu', '${ErpDestination.Profile.menuPostBackCode}');
              return 'POSTBACK_CALLED';
            }
            return 'NO_POSTBACK';
          })();
          """.trimIndent()
        )

        if (postBackResult == "POSTBACK_CALLED") {
          val clickedStudentRelated = waitForCondition(
            webView = webView,
            timeoutMs = 10000L,
            pollIntervalMs = 250L,
            checkScript = """
            (function() {
              var links = document.querySelectorAll('a');
              for (var i = 0; i < links.length; i++) {
                var a = links[i];
                var text = (a.innerText || a.textContent || '').trim().toLowerCase();
                var id = (a.id || '').toLowerCase();
                var href = (a.getAttribute('href') || '').toLowerCase();
                if (text.indexOf('student related') !== -1 || id.indexOf('studentrelated') !== -1 || href.indexOf('studentrelated') !== -1) {
                  a.click();
                  return 'CLICKED';
                }
              }
              return 'NOT_YET';
            })();
            """.trimIndent()
          )

          if (clickedStudentRelated != null) {
            waitForCondition(
              webView = webView,
              timeoutMs = 10000L,
              pollIntervalMs = 250L,
              checkScript = """
              (function() {
                if (document.getElementById('ctl00_ContentPlaceHolder1_btnAttendanceDetails') ||
                    document.getElementById('ctl00_ContentPlaceHolder1_btnStudentInfo') ||
                    document.getElementById('ctl00_ContentPlaceHolder1_btnStudentDetails') ||
                    document.querySelector('[id*="btnStudentInfo"], [id*="btnStudentDetail"], [id*="btnStudDetail"], [id*="btnProfile"], [id*="btnPersonal"]')) {
                  return 'READY';
                }
                return 'NOT_YET';
              })();
              """.trimIndent()
            )
          }
        }
      }

      // Check Student Details / Student Info / Personal Details tab on Student Related page if available
      val clickedStudentInfoTab = evalJs(
        webView,
        """
        (function() {
          var byId = document.getElementById('${ErpDestination.Profile.tabButtonId}') ||
            document.getElementById('ctl00_ContentPlaceHolder1_btnStudentDetails') ||
            document.getElementById('ctl00_ContentPlaceHolder1_btnPersonalDetails') ||
            document.getElementById('ctl00_ContentPlaceHolder1_btnStudInfo');
          if (byId) {
            byId.click();
            return 'CLICKED';
          }
          var candidates = document.querySelectorAll('a, button, input[type="button"], input[type="submit"]');
          var tabKeywords = [
            'student details', 'student information', 'student info', 'personal detail',
            'personal info', 'basic detail', 'student profile', 'btnstudentdetail',
            'btnstuddetail', 'btnstudentinfo', 'btnstudinfo', 'btnstuinfo', 'btnpersonal', 'btnprofile'
          ];
          for (var k = 0; k < tabKeywords.length; k++) {
            var kw = tabKeywords[k];
            for (var i = 0; i < candidates.length; i++) {
              var el = candidates[i];
              var text = (el.innerText || el.textContent || el.value || '').trim().toLowerCase();
              var id = (el.id || '').toLowerCase();
              if (text.indexOf('attendance') !== -1 || text.indexOf('logout') !== -1 || text.indexOf('password') !== -1) continue;
              if (text.indexOf(kw) !== -1 || id.indexOf(kw) !== -1) {
                el.click();
                return 'CLICKED';
              }
            }
          }
          return 'NOT_FOUND';
        })();
        """.trimIndent()
      )

      if (clickedStudentInfoTab == "CLICKED") {
        // Wait specifically for Degree (course) and Branch (department) from the Student Details response
        // instead of resolving immediately on header Name/Roll Number from the previous tab.
        waitForCondition(
          webView = webView,
          timeoutMs = 8000L,
          pollIntervalMs = 250L,
          checkScript = """
          (function() {
            var res = ${ProfileScraper.SCRAPE_PROFILE_JS};
            try {
              var p = JSON.parse(res);
              if (p.course && p.department) return res;
            } catch (e) {}
            return 'NOT_YET';
          })();
          """.trimIndent()
        )
      }

      val finalRaw = evalJs(webView, ProfileScraper.SCRAPE_PROFILE_JS)
      val finalParsed = ProfileScraper.parseProfileResult(finalRaw)
      val quickFallback = ProfileScraper.parseProfileResult(evalJs(webView, ProfileScraper.EXTRACT_QUICK_IDENTITY_JS))
      mergeProfiles(mergeProfiles(bestProfile, finalParsed), quickFallback)
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      null
    }
  }

  private fun mergeProfiles(primary: StudentProfile?, secondary: StudentProfile?): StudentProfile? {
    if (primary == null) return secondary
    if (secondary == null) return primary
    // If roll numbers clearly conflict between pages, prefer the newer non-blank page scrape
    if (primary.rollNumber.isNotBlank() &&
      secondary.rollNumber.isNotBlank() &&
      !primary.rollNumber.equals(secondary.rollNumber, ignoreCase = true)
    ) {
      return secondary
    }
    return StudentProfile(
      name = secondary.name.ifBlank { primary.name },
      rollNumber = secondary.rollNumber.ifBlank { primary.rollNumber },
      course = secondary.course.ifBlank { primary.course },
      department = secondary.department.ifBlank { primary.department }
    ).takeIf { it.isAvailable }
  }

  /**
   * Checks the currently logged-in ERP student identity against the stored profile.
   * If a different Roll Number is detected, forceRefresh is requested, or profile data
   * is missing, automatically refreshes and replaces the stored StudentProfile.
   * Clears stale profile data if the user changed or profile cannot be parsed.
   */
  suspend fun syncProfileIfNeeded(
    webView: WebView,
    storage: AttendanceStorage,
    forceRefresh: Boolean = false
  ): StudentProfile? {
    val stored = storage.getStudentProfile()
    val quickIdentity = ProfileScraper.parseProfileResult(
      evalJs(webView, ProfileScraper.EXTRACT_QUICK_IDENTITY_JS)
    )
    val userChanged = quickIdentity != null &&
      quickIdentity.rollNumber.isNotBlank() &&
      stored.rollNumber.isNotBlank() &&
      !quickIdentity.rollNumber.equals(stored.rollNumber, ignoreCase = true)

    if (userChanged) {
      storage.clearStudentProfile()
    }

    val needsRefresh = forceRefresh ||
      userChanged ||
      !stored.isAvailable ||
      stored.name.isBlank() ||
      stored.rollNumber.isBlank() ||
      stored.course.isBlank() ||
      stored.department.isBlank()

    if (!needsRefresh) {
      return stored
    }

    val scraped = scrapeProfileFromCurrentSession(webView)
    return if (scraped != null && scraped.isAvailable) {
      storage.saveStudentProfile(scraped)
      scraped
    } else {
      if (forceRefresh || userChanged) {
        storage.clearStudentProfile()
      }
      null
    }
  }

  internal fun unwrapJsString(raw: String?): String {
    if (raw == null || raw == "null") return ""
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
