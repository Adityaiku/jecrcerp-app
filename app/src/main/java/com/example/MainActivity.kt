package com.example

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.BackgroundSoft
import com.example.ui.theme.BodyStyle
import com.example.ui.theme.CaptionStyle
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.SubheadStyle
import com.example.ui.theme.TitleStyle

import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

enum class AppScreen {
  Portal,
  Dashboard
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Check whether a valid ERP session exists on launch; only start service if valid
    val storage = AttendanceStorage(this)
    val hasSessionCookie = try {
      !CookieManager.getInstance().getCookie(PORTAL_URL).isNullOrBlank()
    } catch (_: Exception) {
      false
    }
    if (storage.isErpSessionValid() && hasSessionCookie) {
      AttendanceForegroundService.start(this)
    } else if (!hasSessionCookie && storage.isErpSessionValid()) {
      storage.setErpSessionValid(false)
      storage.clearStudentProfile()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) !=
        android.content.pm.PackageManager.PERMISSION_GRANTED) {
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
      }
    }

    setContent {
      val dashboardViewModel: DashboardViewModel = viewModel()
      val isDarkMode by dashboardViewModel.isDarkMode.collectAsState()
      MyApplicationTheme(darkTheme = isDarkMode) {
        MainAppRoot(dashboardViewModel = dashboardViewModel)
      }
    }
  }
}

@Composable
fun MainAppRoot(dashboardViewModel: DashboardViewModel = viewModel()) {
  var currentScreen by rememberSaveable { mutableStateOf(AppScreen.Dashboard) }
  var showErpHintBanner by rememberSaveable { mutableStateOf(true) }

  // System back button returns to Dashboard when on Portal, or exits/minimizes when on Dashboard
  BackHandler(enabled = currentScreen == AppScreen.Portal) {
    currentScreen = AppScreen.Dashboard
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // Keep WebView alive in memory so login session, cookies, and page state are never lost
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(
          if (currentScreen == AppScreen.Portal) Modifier
          else Modifier.size(0.dp).alpha(0f)
        )
    ) {
      JecrcPortalScreen(
        showHintBanner = showErpHintBanner,
        onDismissHintBanner = { showErpHintBanner = false },
        onNavigateToDashboard = { currentScreen = AppScreen.Dashboard },
        onAttendanceSaved = {
          dashboardViewModel.refresh()
          currentScreen = AppScreen.Dashboard
        }
      )
    }

    if (currentScreen == AppScreen.Dashboard) {
      DashboardScreen(
        viewModel = dashboardViewModel,
        onOpenErp = { withHint ->
          showErpHintBanner = withHint
          currentScreen = AppScreen.Portal
        },
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

private const val PORTAL_URL = "https://jecrc.mastersofterp.in/"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun JecrcPortalScreen(
  showHintBanner: Boolean,
  onDismissHintBanner: () -> Unit,
  onNavigateToDashboard: () -> Unit,
  onAttendanceSaved: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val storage = remember { AttendanceStorage(context) }

  var webViewInstance by remember { mutableStateOf<WebView?>(null) }
  var canGoBack by remember { mutableStateOf(false) }
  var progress by remember { mutableFloatStateOf(0f) }
  var isLoading by remember { mutableStateOf(true) }

  var showNoAttendanceDialog by remember { mutableStateOf(false) }
  var isReadingAttendance by remember { mutableStateOf(false) }

  val coroutineScope = rememberCoroutineScope()
  var navJob by remember { mutableStateOf<Job?>(null) }
  var navStatus by remember { mutableStateOf<ErpNavStatus>(ErpNavStatus.Idle) }
  var profileSyncJob by remember { mutableStateOf<Job?>(null) }
  var isSyncingProfile by remember { mutableStateOf(false) }
  var hasPendingProfileSync by remember { mutableStateOf(false) }
  var friendlyErrorMessage by remember { mutableStateOf<String?>(null) }

  fun cancelProfileSync() {
    profileSyncJob?.cancel()
    profileSyncJob = null
    isSyncingProfile = false
  }

  fun cancelNavigation() {
    navJob?.cancel()
    navJob = null
    navStatus = ErpNavStatus.Idle
    isReadingAttendance = false
    AttendanceForegroundService.setManualSyncing(false)
  }

  // System back button navigates back in WebView history if available
  BackHandler(enabled = canGoBack || navStatus is ErpNavStatus.InProgress) {
    if (navStatus is ErpNavStatus.InProgress) {
      cancelNavigation()
    } else {
      webViewInstance?.let { webView ->
        if (webView.canGoBack()) {
          webView.goBack()
          canGoBack = webView.canGoBack()
        }
      }
    }
  }

  fun triggerReadAttendance() {
    val webView = webViewInstance
    if (webView == null) {
      friendlyErrorMessage = "Web portal is still loading. Please wait a moment."
      return
    }

    if (navStatus is ErpNavStatus.InProgress) {
      return
    }

    cancelProfileSync()
    navJob?.cancel()
    navJob = coroutineScope.launch {
      isReadingAttendance = true
      AttendanceForegroundService.setManualSyncing(true)
      ErpNavigator.navigateToAttendanceAndScrape(
        webView = webView,
        destination = ErpDestination.Attendance,
        onStatusUpdate = { status ->
          navStatus = status
          if (status is ErpNavStatus.Error) {
            friendlyErrorMessage = status.friendlyMessage
            isReadingAttendance = false
            AttendanceForegroundService.setManualSyncing(false)
          }
        },
        onReadyToScrape = {
          webView.evaluateJavascript(AttendanceScraper.SCRAPE_ATTENDANCE_JS) { rawResult ->
            val parsed = AttendanceScraper.parseResult(rawResult)

            if (parsed.subjects.isEmpty()) {
              isReadingAttendance = false
              AttendanceForegroundService.setManualSyncing(false)
              friendlyErrorMessage = "Attendance records were empty. Open the attendance page first, then tap again."
              navStatus = ErpNavStatus.Idle
            } else {
              storage.setErpSessionValid(true)
              val detectedEvents = storage.saveAttendance(parsed.subjects, parsed.overall)
              if (detectedEvents.isNotEmpty()) {
                AttendanceForegroundService.notifyAttendanceChanges(context, detectedEvents)
              }
              AttendanceForegroundService.clearSessionExpiredNotification(context)
              AttendanceForegroundService.start(context)

              coroutineScope.launch {
                try {
                  navStatus = ErpNavStatus.InProgress("Syncing student profile...")
                  ErpNavigator.syncProfileIfNeeded(
                    webView = webView,
                    storage = storage,
                    forceRefresh = false
                  )
                } finally {
                  isReadingAttendance = false
                  AttendanceForegroundService.setManualSyncing(false)
                  Toast.makeText(context, "Saved ${parsed.subjects.size} subjects", Toast.LENGTH_SHORT).show()
                  navStatus = ErpNavStatus.Completed("Saved ${parsed.subjects.size} subjects")
                  onAttendanceSaved()
                }
              }
            }
          }
        }
      )
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = BackgroundSoft,
    topBar = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(BackgroundSoft)
          .windowInsetsPadding(WindowInsets.statusBars)
      ) {
        // ERP Header with "Dashboard" button to go back
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = "JECRC ERP", style = SubheadStyle)

          Button(
            onClick = onNavigateToDashboard,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = InkPrimary,
              contentColor = CardWhite
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .height(34.dp)
              .testTag("go_to_dashboard_button")
          ) {
            Text(text = "Dashboard", style = CaptionStyle.copy(color = CardWhite))
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
              contentDescription = null,
              tint = CardWhite,
              modifier = Modifier.size(14.dp)
            )
          }
        }

        // Navigation status banner when automated navigation is running
        if (navStatus is ErpNavStatus.InProgress) {
          val stepText = (navStatus as ErpNavStatus.InProgress).stepDescription
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .background(PastelYellow, RadiusSmall)
              .border(BorderStroke(1.dp, CardBorder), RadiusSmall)
              .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = InkPrimary
                )
                Text(
                  text = stepText,
                  style = CaptionStyle.copy(color = InkPrimary)
                )
              }
              TextButton(
                onClick = { cancelNavigation() },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp)
              ) {
                Text("Cancel", style = CaptionStyle.copy(color = InkPrimary))
              }
            }
          }
        } else if (showHintBanner) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .background(PastelYellow, RadiusSmall)
              .border(BorderStroke(1.dp, CardBorder), RadiusSmall)
              .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Outlined.Info,
                  contentDescription = null,
                  tint = InkPrimary,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = "Tap 'Sync ERP' to sync your latest attendance.",
                  style = CaptionStyle.copy(color = InkPrimary)
                )
              }
              IconButton(
                onClick = onDismissHintBanner,
                modifier = Modifier.size(28.dp)
              ) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = "Dismiss",
                  tint = InkPrimary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { triggerReadAttendance() },
        shape = RoundedCornerShape(24.dp),
        containerColor = InkPrimary,
        contentColor = CardWhite,
        icon = {
          Icon(
            imageVector = Icons.Outlined.Assessment,
            contentDescription = "Sync ERP icon",
            tint = CardWhite
          )
        },
        text = {
          Text(
            text = if (navStatus is ErpNavStatus.InProgress) "Navigating..." else "Sync ERP",
            style = BodyStyle.copy(color = CardWhite)
          )
        },
        modifier = Modifier
          .testTag("read_attendance_fab")
          .padding(bottom = 16.dp)
      )
    },
    floatingActionButtonPosition = FabPosition.End,
    contentWindowInsets = WindowInsets.safeDrawing
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      AndroidView(
        modifier = Modifier
          .fillMaxSize()
          .testTag("erp_webview"),
        factory = { ctx ->
          WebView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT
            )

            settings.apply {
              javaScriptEnabled = true
              domStorageEnabled = true
              databaseEnabled = true
              useWideViewPort = true
              loadWithOverviewMode = true
              cacheMode = WebSettings.LOAD_DEFAULT
              setSupportZoom(true)
              builtInZoomControls = true
              displayZoomControls = false
              mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }

            webViewClient = object : WebViewClient() {
              override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
              ): Boolean {
                return false
              }

              @Suppress("DEPRECATION")
              override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                return false
              }

              override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                isLoading = true
                canGoBack = view?.canGoBack() == true
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                isLoading = false
                canGoBack = view?.canGoBack() == true

                if (view != null && url?.contains("mastersofterp.in") == true) {
                  view.evaluateJavascript(
                    """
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
                    """.trimIndent()
                  ) { result ->
                    val state = result?.trim()?.removeSurrounding("\"") ?: ""
                    when (state) {
                      "LOGGED_IN" -> {
                        storage.setErpSessionValid(true)
                        AttendanceForegroundService.clearSessionExpiredNotification(context)
                        AttendanceForegroundService.start(context)
                        if (!isSyncingProfile && navStatus !is ErpNavStatus.InProgress) {
                          val currentStored = storage.getStudentProfile()
                          val forceRefresh = hasPendingProfileSync ||
                            !currentStored.isAvailable ||
                            currentStored.course.isBlank() ||
                            currentStored.department.isBlank()
                          profileSyncJob?.cancel()
                          profileSyncJob = coroutineScope.launch {
                            isSyncingProfile = true
                            try {
                              ErpNavigator.syncProfileIfNeeded(
                                webView = view,
                                storage = storage,
                                forceRefresh = forceRefresh
                              )
                            } finally {
                              hasPendingProfileSync = false
                              isSyncingProfile = false
                            }
                          }
                        }
                      }
                      "LOGIN_PAGE" -> {
                        cancelProfileSync()
                        storage.clearStudentProfile()
                        hasPendingProfileSync = true
                        if (storage.isErpSessionValid() || AttendanceForegroundService.isRunning) {
                          AttendanceForegroundService.handleSessionExpired(context)
                        }
                      }
                    }
                  }
                }
              }

              override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                canGoBack = view?.canGoBack() == true
              }
            }

            webChromeClient = object : WebChromeClient() {
              override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                progress = newProgress / 100f
                isLoading = newProgress < 100
                canGoBack = view?.canGoBack() == true
              }
            }

            loadUrl(PORTAL_URL)
            webViewInstance = this
          }
        },
        update = { webView ->
          webViewInstance = webView
        }
      )

      if (isLoading && progress < 1f) {
        LinearProgressIndicator(
          progress = { progress },
          color = InkPrimary,
          trackColor = CardBorder,
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .align(Alignment.TopCenter)
        )
      }

      if (isReadingAttendance) {
        LinearProgressIndicator(
          color = InkPrimary,
          trackColor = CardBorder,
          modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .align(Alignment.TopCenter)
        )
      }
    }
  }

  if (friendlyErrorMessage != null || showNoAttendanceDialog) {
    val messageText = friendlyErrorMessage ?: "Open the attendance page first, then tap again"
    AlertDialog(
      onDismissRequest = {
        friendlyErrorMessage = null
        showNoAttendanceDialog = false
      },
      modifier = Modifier.testTag("no_attendance_dialog"),
      shape = RadiusCard,
      containerColor = CardWhite,
      title = { Text(text = "Attendance", style = TitleStyle) },
      text = {
        Text(
          text = messageText,
          style = BodyStyle
        )
      },
      confirmButton = {
        TextButton(onClick = {
          friendlyErrorMessage = null
          showNoAttendanceDialog = false
        }) {
          Text("OK", style = BodyStyle.copy(color = InkPrimary))
        }
      }
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      cancelProfileSync()
      cancelNavigation()
      webViewInstance?.stopLoading()
      webViewInstance?.destroy()
      webViewInstance = null
    }
  }
}
