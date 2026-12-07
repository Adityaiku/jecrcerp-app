package com.example

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Attendance Foreground Service that runs automatically in the background
 * while a valid ERP session exists, checking ERP updates every 2 minutes
 * using the existing ErpNavigator, AttendanceScraper, and AttendanceStorage.
 */
class AttendanceForegroundService : Service() {

  private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
  private var syncJob: Job? = null
  private var cycleTimeoutJob: Job? = null
  private var backgroundWebView: WebView? = null
  private lateinit var storage: AttendanceStorage
  private lateinit var notificationManager: NotificationManager

  companion object {
    const val CHANNEL_ID = "attendance_foreground_sync_channel"
    const val ATTENDANCE_CHANGES_CHANNEL_ID = "attendance_changes_alert_channel"
    const val NOTIFICATION_ID = 1001
    const val SESSION_EXPIRED_NOTIFICATION_ID = 1002
    const val ATTENDANCE_CHANGE_NOTIFICATION_BASE_ID = 2001
    const val ACTION_START = "com.example.action.START_AUTO_SYNC"
    const val ACTION_STOP = "com.example.action.STOP_AUTO_SYNC"
    private const val PORTAL_URL = "https://jecrc.mastersofterp.in/"
    private const val SYNC_INTERVAL_MS = 2 * 60 * 1000L // 2 minutes

    private const val CHECK_DOM_STATE_JS = """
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
        var hasAttendanceTab = !!document.getElementById('ctl00_ContentPlaceHolder1_btnAttendanceDetails');
        var hasAttendanceTable = document.querySelectorAll('a[id*="lnkccode"]').length > 0;
        if (hasLoginForm) return 'LOGIN_PAGE';
        if (hasMenu || hasAttendanceTab || hasAttendanceTable) return 'LOGGED_IN';
        return 'UNKNOWN';
      })();
    """

    @Volatile
    var isRunning: Boolean = false
      private set

    private val _isRunningFlow = MutableStateFlow(false)
    val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

    private val _isSyncingFlow = MutableStateFlow(false)
    val isSyncingFlow: StateFlow<Boolean> = _isSyncingFlow.asStateFlow()

    @Volatile
    private var isBackgroundSyncing: Boolean = false

    @Volatile
    private var isManualSyncing: Boolean = false

    private fun updateSyncingState() {
      _isSyncingFlow.value = isBackgroundSyncing || isManualSyncing
    }

    fun setManualSyncing(syncing: Boolean) {
      isManualSyncing = syncing
      updateSyncingState()
    }

    fun start(context: Context) {
      if (isRunning) return
      val appContext = context.applicationContext
      val intent = Intent(appContext, AttendanceForegroundService::class.java).apply {
        action = ACTION_START
      }
      ContextCompat.startForegroundService(appContext, intent)
    }

    fun stop(context: Context) {
      if (!isRunning) return
      val appContext = context.applicationContext
      val intent = Intent(appContext, AttendanceForegroundService::class.java)
      appContext.stopService(intent)
    }

    fun handleSessionExpired(context: Context) {
      val appContext = context.applicationContext
      val storage = AttendanceStorage(appContext)
      val wasValid = storage.isErpSessionValid()
      storage.setErpSessionValid(false)
      storage.clearStudentProfile()
      isBackgroundSyncing = false
      updateSyncingState()

      if (wasValid || isRunning) {
        showSessionExpiredNotification(appContext)
      }
      stop(appContext)
    }

    fun clearSessionExpiredNotification(context: Context) {
      try {
        val manager = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(SESSION_EXPIRED_NOTIFICATION_ID)
      } catch (_: Exception) {
        // Ignored
      }
    }

    private fun ensureChannel(context: Context, manager: NotificationManager) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        manager.getNotificationChannel(CHANNEL_ID) == null
      ) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Attendance Auto Sync",
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = "Notifies that attendance auto-sync is actively running"
          setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
      }
    }

    internal fun ensureAttendanceChangesChannel(manager: NotificationManager) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        manager.getNotificationChannel(ATTENDANCE_CHANGES_CHANNEL_ID) == null
      ) {
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          ?: Settings.System.DEFAULT_NOTIFICATION_URI
        val audioAttributes = AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()

        val channel = NotificationChannel(
          ATTENDANCE_CHANGES_CHANNEL_ID,
          "Attendance Updates",
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = "Alerts immediately when real attendance changes are detected"
          enableVibration(true)
          enableLights(true)
          setSound(soundUri, audioAttributes)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
      }
    }

    fun notifyAttendanceChanges(context: Context, events: List<AttendanceActivityEvent>) {
      if (events.isEmpty()) return
      val appContext = context.applicationContext

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
          appContext,
          android.Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
      ) {
        return
      }

      try {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureAttendanceChangesChannel(manager)

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
          appContext,
          ATTENDANCE_CHANGE_NOTIFICATION_BASE_ID,
          tapIntent,
          PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          ?: Settings.System.DEFAULT_NOTIFICATION_URI

        val builder = NotificationCompat.Builder(appContext, ATTENDANCE_CHANGES_CHANNEL_ID)
          .setSmallIcon(android.R.drawable.ic_dialog_info)
          .setContentIntent(pendingIntent)
          .setAutoCancel(true)
          .setOngoing(false)
          .setOnlyAlertOnce(false)
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setCategory(NotificationCompat.CATEGORY_MESSAGE)
          .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
          .setSound(soundUri)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
          var defaults = NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_LIGHTS
          if (ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.VIBRATE) ==
            PackageManager.PERMISSION_GRANTED
          ) {
            defaults = defaults or NotificationCompat.DEFAULT_VIBRATE
          }
          builder.setDefaults(defaults)
        }

        if (events.size == 1) {
          val event = events.first()
          val title = "${event.subjectName}: ${event.eventType.label}"
          val contentText = "${event.changeText} (${event.formattedTime()})"
          builder
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
        } else {
          val title = "${events.size} Attendance Updates"
          val first = events.first()
          val contentText = "${first.subjectName}: ${first.eventType.label} (${first.changeText})"
          val inboxStyle = NotificationCompat.InboxStyle().setBigContentTitle(title)
          events.take(5).forEach { event ->
            inboxStyle.addLine("${event.subjectName}: ${event.eventType.label} (${event.changeText})")
          }
          if (events.size > 5) {
            inboxStyle.setSummaryText("+${events.size - 5} more updates")
          }
          builder
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(inboxStyle)
        }

        val notificationId = ATTENDANCE_CHANGE_NOTIFICATION_BASE_ID +
          (System.currentTimeMillis() % 100_000L).toInt()
        manager.notify(notificationId, builder.build())
      } catch (_: Exception) {
        // Ignored
      }
    }

    private fun showSessionExpiredNotification(context: Context) {
      try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(context, manager)

        val pendingIntent = PendingIntent.getActivity(
          context,
          1,
          Intent(context, MainActivity::class.java),
          PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
          .setContentTitle("Session Expired")
          .setContentText("Your ERP session has expired. Tap to log in again.")
          .setSmallIcon(android.R.drawable.ic_dialog_alert)
          .setContentIntent(pendingIntent)
          .setAutoCancel(true)
          .setPriority(NotificationCompat.PRIORITY_LOW)
          .build()

        manager.notify(SESSION_EXPIRED_NOTIFICATION_ID, notification)
      } catch (_: Exception) {
        // Ignored
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    storage = AttendanceStorage(this)
    notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    ensureChannel(this, notificationManager)
    ensureAttendanceChangesChannel(notificationManager)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP || !storage.isErpSessionValid()) {
      stopServiceInternal()
      return START_NOT_STICKY
    }

    isRunning = true
    _isRunningFlow.value = true
    clearSessionExpiredNotification(this)
    startForegroundWithNotification("Running in background")

    if (syncJob?.isActive != true) {
      startPeriodicSync()
    }
    return START_STICKY
  }

  private fun buildNotification(contentText: String): Notification {
    val pendingIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(contentText)
      .setSmallIcon(android.R.drawable.ic_popup_sync)
      .setContentIntent(pendingIntent)
      .setOngoing(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .build()
  }

  private fun startForegroundWithNotification(contentText: String) {
    val notification = buildNotification(contentText)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun startPeriodicSync() {
    syncJob?.cancel()
    syncJob = serviceScope.launch {
      while (isActive) {
        delay(SYNC_INTERVAL_MS)
        if (!storage.isErpSessionValid()) {
          stopServiceInternal()
          break
        }
        performSync()
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun performSync() {
    try {
      isBackgroundSyncing = true
      updateSyncingState()
      cycleTimeoutJob?.cancel()
      backgroundWebView?.stopLoading()
      backgroundWebView?.destroy()

      val webView = WebView(this@AttendanceForegroundService).apply {
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          databaseEnabled = true
          cacheMode = WebSettings.LOAD_DEFAULT
        }
      }
      backgroundWebView = webView

      var isCompleted = false
      var hasHandledInitialPage = false

      fun cleanUp() {
        if (!isCompleted) {
          isCompleted = true
          isBackgroundSyncing = false
          updateSyncingState()
          cycleTimeoutJob?.cancel()
          webView.stopLoading()
          webView.destroy()
          if (backgroundWebView == webView) {
            backgroundWebView = null
          }
        }
      }

      webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
          super.onPageFinished(view, url)
          if (hasHandledInitialPage || isCompleted) return
          hasHandledInitialPage = true

          serviceScope.launch {
            val domState = ErpNavigator.evalJs(webView, CHECK_DOM_STATE_JS)
            if (domState == "LOGIN_PAGE") {
              cleanUp()
              handleSessionExpired(this@AttendanceForegroundService)
              stopServiceInternal()
              return@launch
            }

            syncDestination(
              webView = webView,
              destination = ErpDestination.Attendance,
              onSessionExpired = {
                cleanUp()
                handleSessionExpired(this@AttendanceForegroundService)
                stopServiceInternal()
              },
              onDone = {
                cleanUp()
              }
            )
          }
        }
      }

      webView.loadUrl(PORTAL_URL)

      // Safety timeout: abort this cycle after 40 seconds if ERP is unreachable or slow
      cycleTimeoutJob = serviceScope.launch {
        delay(40000L)
        cleanUp()
      }
    } catch (_: Exception) {
      isBackgroundSyncing = false
      updateSyncingState()
    }
  }

  /**
   * Reusable monitoring handler for ERP destinations (Attendance, and future modules
   * such as Assignments, Fees, and Timetable).
   */
  private suspend fun syncDestination(
    webView: WebView,
    destination: ErpDestination,
    onSessionExpired: () -> Unit,
    onDone: () -> Unit
  ) {
    ErpNavigator.navigateToAttendanceAndScrape(
      webView = webView,
      destination = destination,
      onStatusUpdate = { status ->
        if (status is ErpNavStatus.Error) {
          serviceScope.launch {
            val domState = ErpNavigator.evalJs(webView, CHECK_DOM_STATE_JS)
            if (domState == "LOGIN_PAGE") {
              onSessionExpired()
            } else {
              onDone()
            }
          }
        }
      },
      onReadyToScrape = {
        serviceScope.launch {
          when (destination) {
            ErpDestination.Attendance -> {
              val rawResult = ErpNavigator.evalJs(webView, AttendanceScraper.SCRAPE_ATTENDANCE_JS)
              val parsed = AttendanceScraper.parseResult(rawResult)
              if (parsed.subjects.isNotEmpty()) {
                val detectedEvents = storage.saveAttendance(parsed.subjects, parsed.overall)
                if (detectedEvents.isNotEmpty()) {
                  notifyAttendanceChanges(this@AttendanceForegroundService, detectedEvents)
                }
              }
              ErpNavigator.syncProfileIfNeeded(
                webView = webView,
                storage = storage,
                forceRefresh = false
              )
            }
            ErpDestination.Timetable,
            ErpDestination.Assignments,
            ErpDestination.Fees,
            ErpDestination.Profile -> {
              // Reserved for future modules using this same background service
            }
          }
          onDone()
        }
      }
    )
  }

  private fun stopServiceInternal() {
    isRunning = false
    _isRunningFlow.value = false
    isBackgroundSyncing = false
    updateSyncingState()
    syncJob?.cancel()
    syncJob = null
    cycleTimeoutJob?.cancel()
    cycleTimeoutJob = null
    backgroundWebView?.stopLoading()
    backgroundWebView?.destroy()
    backgroundWebView = null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }

    notificationManager.cancel(NOTIFICATION_ID)
    stopSelf()
  }

  override fun onDestroy() {
    stopServiceInternal()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}
