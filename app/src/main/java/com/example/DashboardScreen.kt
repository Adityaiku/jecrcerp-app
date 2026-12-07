package com.example

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AccentButter
import com.example.ui.theme.AccentLilac
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentSky
import com.example.ui.theme.BigPercentageStyle
import com.example.ui.theme.BodyStyle
import com.example.ui.theme.CaptionStyle
import com.example.ui.theme.HeroNumberStyle
import com.example.ui.theme.LargeNumberStyle
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SubheadStyle
import com.example.ui.theme.TitleStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

val RadiusSmall = RoundedCornerShape(16.dp)
val RadiusCard = RoundedCornerShape(24.dp)
val RadiusPill = RoundedCornerShape(32.dp)

enum class DashboardTab(val title: String, val icon: ImageVector) {
  Home("Home", Icons.Outlined.Home),
  Attendance("Attendance", Icons.Outlined.CheckCircle),
  Timetable("Timetable", Icons.Outlined.CalendarToday),
  Assignments("Assignments", Icons.Outlined.Assignment),
  Profile("Profile", Icons.Outlined.Person)
}

// ---------------------------------------------------------------------------
// PRESS SCALE MODIFIER WITH SPRING RETURN AND HAPTIC FEEDBACK
// ---------------------------------------------------------------------------
@Composable
fun Modifier.springPressFeedback(
  enabled: Boolean = true,
  onClick: (() -> Unit)? = null
): Modifier {
  val haptic = LocalHapticFeedback.current
  val scale = remember { Animatable(1f) }
  val scope = rememberCoroutineScope()

  return this
    .graphicsLayer {
      scaleX = scale.value
      scaleY = scale.value
    }
    .pointerInput(enabled) {
      if (!enabled) return@pointerInput
      detectTapGestures(
        onPress = {
          scope.launch {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scale.animateTo(0.96f, spring(stiffness = Spring.StiffnessMediumLow))
          }
          val success = tryAwaitRelease()
          scope.launch {
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
          }
          if (success && onClick != null) {
            onClick()
          }
        }
      )
    }
}

// ---------------------------------------------------------------------------
// PRIMARY & SECONDARY PILL BUTTONS
// ---------------------------------------------------------------------------
@Composable
fun PrimaryPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = Icons.AutoMirrored.Outlined.ArrowForward
) {
  val colors = LocalAppColors.current
  val btnBg = if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)
  val btnText = if (colors.isDark) Color(0xFF14141A) else Color(0xFFFFFFFF)

  Box(
    modifier = modifier
      .height(48.dp)
      .springPressFeedback(onClick = onClick)
      .background(btnBg, RadiusPill)
      .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      Text(
        text = text,
        style = SubheadStyle.copy(color = btnText, fontWeight = FontWeight.SemiBold)
      )
      if (icon != null) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = btnText,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

@Composable
fun OutlinedPillButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null
) {
  val colors = LocalAppColors.current

  Box(
    modifier = modifier
      .height(40.dp)
      .springPressFeedback(onClick = onClick)
      .border(BorderStroke(1.dp, colors.cardBorder), RadiusPill)
      .background(colors.card, RadiusPill)
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.ink,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = text,
        style = CaptionStyle.copy(color = colors.ink, fontWeight = FontWeight.Medium)
      )
    }
  }
}

// ---------------------------------------------------------------------------
// MAIN DASHBOARD SCREEN
// ---------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
  viewModel: DashboardViewModel,
  onOpenErp: (showHint: Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalAppColors.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var isBunkCalcOpen by remember { mutableStateOf(false) }
  var isTrendGraphOpen by remember { mutableStateOf(false) }
  var showAvatarPickerSheet by remember { mutableStateOf(false) }
  var showRecentUpdatesSheet by remember { mutableStateOf(false) }

  BackHandler(enabled = isBunkCalcOpen) { isBunkCalcOpen = false }
  BackHandler(enabled = isTrendGraphOpen) { isTrendGraphOpen = false }

  val savedData by viewModel.savedData.collectAsState()
  val targetAttendance by viewModel.targetAttendance.collectAsState()
  val studentProfile by viewModel.studentProfile.collectAsState()
  val avatarIndex by viewModel.avatarIndex.collectAsState()
  val isDarkMode by viewModel.isDarkMode.collectAsState()
  val recentChanges by viewModel.recentChanges.collectAsState()
  val erpStatus by viewModel.erpStatus.collectAsState()

  val overallPercent = savedData?.overallPercent ?: 0f
  val currentExpression = remember(overallPercent, targetAttendance, savedData) {
    if (savedData == null) AvatarExpression.NEUTRAL
    else getExpressionForAttendance(overallPercent, targetAttendance)
  }

  // Avatar bottom sheet picker
  if (showAvatarPickerSheet) {
    ModalBottomSheet(
      onDismissRequest = { showAvatarPickerSheet = false },
      containerColor = colors.card,
      shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
      AvatarPickerSheetContent(
        selectedAvatar = avatarIndex,
        currentExpression = currentExpression,
        onSelectAvatar = { index ->
          viewModel.updateAvatar(index)
          showAvatarPickerSheet = false
        }
      )
    }
  }

  // Recent activity log bottom sheet
  if (showRecentUpdatesSheet) {
    ModalBottomSheet(
      onDismissRequest = { showRecentUpdatesSheet = false },
      containerColor = colors.card,
      shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
      RecentUpdatesSheetContent(
        recentChanges = recentChanges,
        onClose = { showRecentUpdatesSheet = false }
      )
    }
  }

  if (isBunkCalcOpen) {
    BunkCalculatorScreen(
      savedData = savedData,
      targetPercent = targetAttendance,
      onBack = { isBunkCalcOpen = false }
    )
  } else if (isTrendGraphOpen) {
    AttendanceTrendScreen(
      savedData = savedData,
      targetPercent = targetAttendance,
      trendPoints = viewModel.getThirtyDayTrend(),
      onBack = { isTrendGraphOpen = false },
      onOpenBunkCalc = {
        isTrendGraphOpen = false
        isBunkCalcOpen = true
      }
    )
  } else {
    Scaffold(
      modifier = modifier
        .fillMaxSize()
        .background(colors.background),
      containerColor = colors.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        FloatingBottomBar(
          selectedTab = selectedTab,
          onTabSelected = { selectedTab = it }
        )
      }
    ) { paddingValues ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues)
      ) {
        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = {
            if (targetState > initialState) {
              (slideInHorizontally(animationSpec = tween(300, easing = FastOutSlowInEasing)) { width -> width / 3 } +
                fadeIn(animationSpec = tween(300)))
                .togetherWith(
                  slideOutHorizontally(animationSpec = tween(300, easing = FastOutSlowInEasing)) { width -> -width / 3 } +
                    fadeOut(animationSpec = tween(300))
                )
            } else {
              (slideInHorizontally(animationSpec = tween(300, easing = FastOutSlowInEasing)) { width -> -width / 3 } +
                fadeIn(animationSpec = tween(300)))
                .togetherWith(
                  slideOutHorizontally(animationSpec = tween(300, easing = FastOutSlowInEasing)) { width -> width / 3 } +
                    fadeOut(animationSpec = tween(300))
                )
            }
          },
          label = "tab_crossfade"
        ) { tabIndex ->
          when (DashboardTab.entries[tabIndex]) {
            DashboardTab.Home -> HomeScreen(
              savedData = savedData,
              studentProfile = studentProfile,
              targetAttendance = targetAttendance,
              avatarIndex = avatarIndex,
              expression = currentExpression,
              lastSyncedText = viewModel.getLastSyncedFormatted(),
              lowAttendanceCount = viewModel.lowAttendanceCount,
              recentChanges = recentChanges,
              erpStatus = erpStatus,
              onAvatarClick = { showAvatarPickerSheet = true },
              onBellClick = { showRecentUpdatesSheet = true },
              onOpenSync = { onOpenErp(true) },
              onOpenBunkCalc = { isBunkCalcOpen = true },
              onOpenTrendGraph = { isTrendGraphOpen = true },
              onNavigateToAttendance = { selectedTab = 1 }
            )
            DashboardTab.Attendance -> AttendanceScreen(
              savedData = savedData,
              targetAttendance = targetAttendance,
              lastSyncedText = viewModel.getLastSyncedFormatted(),
              onOpenSync = { onOpenErp(true) },
              onOpenBunkCalc = { isBunkCalcOpen = true },
              onOpenTrendGraph = { isTrendGraphOpen = true }
            )
            DashboardTab.Timetable -> TimetableScreen(
              avatarIndex = avatarIndex,
              expression = currentExpression,
              onOpenErp = { onOpenErp(false) }
            )
            DashboardTab.Assignments -> AssignmentsScreen(
              avatarIndex = avatarIndex,
              expression = currentExpression,
              onOpenErp = { onOpenErp(false) }
            )
            DashboardTab.Profile -> ProfileScreen(
              studentProfile = studentProfile,
              targetAttendance = targetAttendance,
              avatarIndex = avatarIndex,
              expression = currentExpression,
              isDarkMode = isDarkMode,
              onAvatarClick = { showAvatarPickerSheet = true },
              onUpdateTarget = { viewModel.updateTargetAttendance(it) },
              onToggleDarkMode = { viewModel.toggleDarkMode(it) },
              onOpenErp = { onOpenErp(false) }
            )
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// FLOATING BLACK PILL BOTTOM BAR (24dp Radius, 16dp Margin, Spring Sliding Indicator)
// ---------------------------------------------------------------------------
@Composable
fun FloatingBottomBar(
  selectedTab: Int,
  onTabSelected: (Int) -> Unit
) {
  val haptic = LocalHapticFeedback.current
  val barBg = Color(0xFF14141A)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp)
      .shadow(elevation = 12.dp, shape = RadiusCard, spotColor = Color(0x33000000))
      .background(barBg, RadiusCard)
      .border(BorderStroke(1.dp, Color(0xFF262633)), RadiusCard)
      .padding(horizontal = 8.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      DashboardTab.entries.forEachIndexed { index, tab ->
        val isSelected = selectedTab == index

        val indicatorAlpha by animateFloatAsState(
          targetValue = if (isSelected) 1f else 0f,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          label = "bottom_indicator_alpha"
        )

        Box(
          modifier = Modifier
            .weight(if (isSelected) 1.4f else 1f)
            .height(44.dp)
            .clip(RadiusPill)
            .background(Color(0xFF262633).copy(alpha = indicatorAlpha))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onTabSelected(index)
            },
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = tab.title,
              tint = if (isSelected) Color(0xFFF4F2F8) else Color(0xFF8E8E9B),
              modifier = Modifier.size(20.dp)
            )

            AnimatedVisibility(
              visible = isSelected,
              enter = fadeIn() + slideInHorizontally(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
              exit = fadeOut()
            ) {
              Row {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = tab.title,
                  style = CaptionStyle.copy(
                    color = Color(0xFFF4F2F8),
                    fontWeight = FontWeight.SemiBold
                  ),
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 1. HOME SCREEN
// ---------------------------------------------------------------------------
@Composable
fun HomeScreen(
  savedData: SavedAttendanceData?,
  studentProfile: StudentProfile,
  targetAttendance: Int,
  avatarIndex: Int,
  expression: AvatarExpression,
  lastSyncedText: String,
  lowAttendanceCount: Int,
  recentChanges: List<AttendanceActivityEvent>,
  erpStatus: ErpStatusUiState,
  onAvatarClick: () -> Unit,
  onBellClick: () -> Unit,
  onOpenSync: () -> Unit,
  onOpenBunkCalc: () -> Unit,
  onOpenTrendGraph: () -> Unit,
  onNavigateToAttendance: () -> Unit
) {
  val colors = LocalAppColors.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(8.dp))
      // Header: Avatar, Name, Roll Chip, Bell Icon with badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          CharacterAvatar(
            avatarIndex = avatarIndex,
            expression = expression,
            size = 48.dp,
            onClick = onAvatarClick
          )

          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val displayName = studentProfile.name.ifBlank { "Student" }
            Text(
              text = "Hi, $displayName",
              style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
            )
            if (studentProfile.rollNumber.isNotBlank()) {
              Box(
                modifier = Modifier
                  .background(colors.card, RadiusSmall)
                  .border(BorderStroke(1.dp, colors.cardBorder), RadiusSmall)
                  .padding(horizontal = 8.dp, vertical = 2.dp)
              ) {
                Text(
                  text = studentProfile.rollNumber,
                  style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp)
                )
              }
            }
          }
        }

        // Bell Icon with unread badge if recent changes exist
        Box(
          modifier = Modifier
            .size(40.dp)
            .springPressFeedback(onClick = onBellClick)
            .border(BorderStroke(1.dp, colors.cardBorder), CircleShape)
            .background(colors.card, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = "Notifications",
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
          )

          if (recentChanges.isNotEmpty()) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp)
                .size(8.dp)
                .background(AccentRed, CircleShape)
            )
          }
        }
      }
    }

    // Week Strip with animated day selection
    item {
      WeekStrip()
    }

    // Compact ERP Status Card
    item {
      ErpStatusCard(erpStatus = erpStatus)
    }

    if (savedData == null || savedData.subjects.isEmpty()) {
      item {
        EmptyAttendanceCard(onSyncClick = onOpenSync)
      }
    } else {
      // Sync status bar
      item {
        SyncStatusBar(lastSyncedText = lastSyncedText, onSyncClick = onOpenSync)
      }

      // Hero Card: "Next class" with flat pastel circular accents
      item {
        HeroNextClassCard(onOpenBunkCalc = onOpenBunkCalc)
      }

      // Large Overall Attendance Card with Animated Split Ring & Counting Number
      item {
        LargeOverallAttendanceCard(
          savedData = savedData,
          targetAttendance = targetAttendance,
          onCardClick = onNavigateToAttendance
        )
      }

      // 3 Pastel Stat Tiles
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          PastelTile(
            title = "Present",
            value = "${savedData.totalPresent}",
            sub = "Classes attended",
            backgroundColor = AccentSky,
            modifier = Modifier.weight(1f)
          )
          PastelTile(
            title = "Absent",
            value = "${savedData.totalAbsent}",
            sub = "Classes missed",
            backgroundColor = AccentButter,
            modifier = Modifier.weight(1f)
          )
          PastelTile(
            title = "Target",
            value = "$targetAttendance%",
            sub = "Goal threshold",
            backgroundColor = AccentMint,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Action Cards: 30-Day Trend & Bunk Calculator
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          QuickActionCard(
            title = "30-Day Trend",
            subtitle = "Consistency graph",
            icon = Icons.Outlined.ShowChart,
            accentColor = AccentLilac,
            onClick = onOpenTrendGraph,
            modifier = Modifier.weight(1f)
          )
          QuickActionCard(
            title = "Bunk Calc",
            subtitle = "Safe skip advisor",
            icon = Icons.Outlined.Calculate,
            accentColor = AccentSky,
            onClick = onOpenBunkCalc,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Recent Activity Card
      item {
        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = colors.card),
          border = BorderStroke(1.dp, colors.cardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_activity_card")
            .clickable { onBellClick() }
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Recent Activity",
                style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
              )
              if (recentChanges.isNotEmpty()) {
                Text(
                  text = "View all",
                  style = CaptionStyle.copy(color = AccentOrange, fontWeight = FontWeight.SemiBold)
                )
              }
            }

            if (recentChanges.isEmpty()) {
              Text(
                text = "No changes yet. Changes appear after your next sync.",
                style = CaptionStyle.copy(color = colors.textMuted)
              )
            } else {
              recentChanges.take(3).forEach { event ->
                val (_, accentColor) = eventBadgeColors(event.eventType)
                val dateHeading = remember(event.timestamp) { event.dateHeading() }
                val timeLabel = remember(event.timestamp) { event.formattedTime() }
                val whenText = if (dateHeading == "Today") timeLabel else "$dateHeading, $timeLabel"

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .background(accentColor, CircleShape)
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Text(
                      text = event.subjectName,
                      style = CaptionStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = "${event.eventType.label} \u2022 ${event.changeText}",
                      style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Text(
                    text = whenText,
                    style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp)
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

// ---------------------------------------------------------------------------
// HERO "NEXT CLASS" CARD (Black #14141A, 2 Flat Pastel Circles in Background)
// ---------------------------------------------------------------------------
@Composable
fun HeroNextClassCard(onOpenBunkCalc: () -> Unit) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RadiusCard)
      .background(Color(0xFF14141A))
      .border(BorderStroke(1.dp, Color(0xFF262633)), RadiusCard)
  ) {
    // 2 Flat pastel decorative circles in background
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = AccentSky.copy(alpha = 0.22f),
        radius = 80.dp.toPx(),
        center = Offset(size.width - 20.dp.toPx(), 20.dp.toPx())
      )
      drawCircle(
        color = AccentLilac.copy(alpha = 0.18f),
        radius = 60.dp.toPx(),
        center = Offset(size.width - 90.dp.toPx(), size.height - 10.dp.toPx())
      )
    }

    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .background(AccentButter, RadiusSmall)
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = "NEXT CLASS",
            style = CaptionStyle.copy(color = Color(0xFF14141A), fontWeight = FontWeight.Bold)
          )
        }

        Text(
          text = "Today",
          style = CaptionStyle.copy(color = Color(0xFF8E8E9B))
        )
      }

      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Timetable not connected",
        style = SubheadStyle.copy(color = Color(0xFFF4F2F8), fontWeight = FontWeight.SemiBold)
      )
      Text(
        text = "Attendance tracking is live from ERP. Check your bunk capacity before skipping.",
        style = BodyStyle.copy(color = Color(0xFF8E8E9B))
      )
    }
  }
}

// ---------------------------------------------------------------------------
// LARGE OVERALL ATTENDANCE CARD (Animated Split Ring, Counting Number, Target Tick)
// ---------------------------------------------------------------------------
@Composable
fun LargeOverallAttendanceCard(
  savedData: SavedAttendanceData,
  targetAttendance: Int,
  onCardClick: () -> Unit
) {
  val colors = LocalAppColors.current
  val percent = savedData.overallPercent

  // Animated sweep for ring chart
  val animatedSweep = remember { Animatable(0f) }
  LaunchedEffect(percent) {
    animatedSweep.animateTo(
      targetValue = (percent / 100f).coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
    )
  }

  // Counting number animation
  val animatedCount = remember { Animatable(0f) }
  LaunchedEffect(percent) {
    animatedCount.animateTo(
      targetValue = percent,
      animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
    )
  }

  val statusColor = AttendanceCalculator.getStatusColor(percent, targetAttendance)
  val overallAdvice = AttendanceCalculator.getAdviceText(
    present = savedData.totalPresent,
    total = savedData.totalClasses,
    targetPercent = targetAttendance
  )

  Card(
    shape = RadiusCard,
    colors = CardDefaults.cardColors(containerColor = colors.card),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    border = BorderStroke(1.dp, colors.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .springPressFeedback(onClick = onCardClick)
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Overall Attendance",
            style = CaptionStyle.copy(color = colors.textMuted, fontWeight = FontWeight.Medium)
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = String.format("%.1f%%", animatedCount.value),
            style = HeroNumberStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${savedData.totalPresent} attended of ${savedData.totalClasses} classes (${savedData.subjects.size} subjects)",
            style = CaptionStyle.copy(color = colors.textMuted)
          )
        }

        // Animated Split Ring with present/absent segments and target tick
        Box(
          modifier = Modifier.size(96.dp),
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.size(96.dp)) {
            val strokeWidth = 10.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Background Track
            drawCircle(
              color = colors.cardBorder,
              radius = radius,
              center = center,
              style = Stroke(width = strokeWidth)
            )

            // Present Segment (animated)
            val currentSweep = animatedSweep.value * 360f
            if (currentSweep > 0f) {
              drawArc(
                color = statusColor,
                startAngle = -90f,
                sweepAngle = currentSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
              )
            }

            // Target Marker Tick
            val targetAngle = (-90f + (targetAttendance.toFloat() / 100f) * 360f) * (Math.PI / 180.0)
            val markerOuterX = center.x + (radius + strokeWidth / 2f + 2.dp.toPx()) * Math.cos(targetAngle).toFloat()
            val markerOuterY = center.y + (radius + strokeWidth / 2f + 2.dp.toPx()) * Math.sin(targetAngle).toFloat()
            val markerInnerX = center.x + (radius - strokeWidth / 2f - 2.dp.toPx()) * Math.cos(targetAngle).toFloat()
            val markerInnerY = center.y + (radius - strokeWidth / 2f - 2.dp.toPx()) * Math.sin(targetAngle).toFloat()

            drawLine(
              color = colors.ink,
              start = Offset(markerInnerX, markerInnerY),
              end = Offset(markerOuterX, markerOuterY),
              strokeWidth = 3.dp.toPx()
            )
          }

          // Center target badge
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "GOAL",
              style = CaptionStyle.copy(fontSize = 9.sp, color = colors.textMuted, fontWeight = FontWeight.Bold)
            )
            Text(
              text = "$targetAttendance%",
              style = CaptionStyle.copy(fontSize = 11.sp, color = colors.ink, fontWeight = FontWeight.Bold)
            )
          }
        }
      }

      HorizontalDivider(color = colors.cardBorder)

      // One-line verdict
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .background(statusColor, CircleShape)
          )
          Text(
            text = overallAdvice,
            style = CaptionStyle.copy(color = statusColor, fontWeight = FontWeight.SemiBold)
          )
        }

        Icon(
          imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
          contentDescription = null,
          tint = colors.textMuted,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// PASTEL STAT TILE (Overloaded with default values to satisfy all usages)
// ---------------------------------------------------------------------------
@Composable
fun PastelTile(
  title: String,
  value: String,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
  sub: String = "",
  borderColor: Color? = null,
  isSmallValue: Boolean = false
) {
  Box(
    modifier = modifier
      .background(backgroundColor, RadiusCard)
      .then(if (borderColor != null) Modifier.border(BorderStroke(1.dp, borderColor), RadiusCard) else Modifier)
      .padding(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = CaptionStyle.copy(color = Color(0xFF14141A), fontWeight = FontWeight.Bold)
      )
      Text(
        text = value,
        style = if (isSmallValue) SubheadStyle.copy(color = Color(0xFF14141A)) else LargeNumberStyle.copy(color = Color(0xFF14141A), fontWeight = FontWeight.Bold)
      )
      if (sub.isNotBlank()) {
        Text(
          text = sub,
          style = CaptionStyle.copy(color = Color(0xFF14141A).copy(alpha = 0.7f), fontSize = 11.sp)
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// QUICK ACTION CARD
// ---------------------------------------------------------------------------
@Composable
fun QuickActionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalAppColors.current

  Card(
    shape = RadiusCard,
    colors = CardDefaults.cardColors(containerColor = colors.card),
    border = BorderStroke(1.dp, colors.cardBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = modifier.springPressFeedback(onClick = onClick)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .background(accentColor, RadiusSmall),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color(0xFF14141A),
          modifier = Modifier.size(20.dp)
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
        )
        Text(
          text = subtitle,
          style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp)
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// WEEK STRIP COMPONENT (Horizontal Scroll with Animated Selection)
// ---------------------------------------------------------------------------
@Composable
fun WeekStrip() {
  val colors = LocalAppColors.current
  val today = remember { LocalDate.now() }
  val monday = remember { today.with(DayOfWeek.MONDAY) }
  val days = remember { (0..6).map { monday.plusDays(it.toLong()) } }
  var selectedDate by remember { mutableStateOf(today) }

  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    items(days) { date ->
      val isSelected = date == selectedDate
      val isToday = date == today
      val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
      val dayNum = date.dayOfMonth.toString()

      val itemBg = if (isSelected) (if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)) else colors.card
      val textColor = if (isSelected) (if (colors.isDark) Color(0xFF14141A) else Color(0xFFFFFFFF)) else colors.ink
      val subTextColor = if (isSelected) (if (colors.isDark) Color(0xFF14141A).copy(alpha = 0.7f) else Color(0xFFFFFFFF).copy(alpha = 0.7f)) else colors.textMuted

      Box(
        modifier = Modifier
          .clip(RadiusSmall)
          .background(itemBg)
          .border(
            BorderStroke(
              1.dp,
              if (isSelected) itemBg else colors.cardBorder
            ),
            RadiusSmall
          )
          .clickable { selectedDate = date }
          .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Text(
            text = dayName,
            style = CaptionStyle.copy(color = subTextColor, fontWeight = FontWeight.Medium)
          )
          Text(
            text = dayNum,
            style = SubheadStyle.copy(color = textColor, fontWeight = FontWeight.Bold)
          )
          if (isToday) {
            Box(
              modifier = Modifier
                .padding(top = 2.dp)
                .size(4.dp)
                .background(if (isSelected) textColor else AccentOrange, CircleShape)
            )
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 2. ATTENDANCE SCREEN (Sticky Filter Chips, Expandable Subject Cards with What-if Slider)
// ---------------------------------------------------------------------------
@Composable
fun AttendanceScreen(
  savedData: SavedAttendanceData?,
  targetAttendance: Int,
  lastSyncedText: String,
  onOpenSync: () -> Unit,
  onOpenBunkCalc: () -> Unit,
  onOpenTrendGraph: () -> Unit
) {
  val colors = LocalAppColors.current
  var filterIndex by remember { mutableIntStateOf(0) } // 0: All, 1: Safe, 2: At risk
  var expandedSubjectCode by remember { mutableStateOf<String?>(null) }

  val subjects = savedData?.subjects ?: emptyList()
  val filteredSubjects = remember(subjects, filterIndex, targetAttendance) {
    when (filterIndex) {
      1 -> subjects.filter { it.percent >= targetAttendance }
      2 -> subjects.filter { it.percent < targetAttendance }
      else -> subjects
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Attendance",
          style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedPillButton(
            text = "30-Day Trend",
            icon = Icons.Outlined.ShowChart,
            onClick = onOpenTrendGraph
          )
        }
      }
    }

    if (savedData == null || savedData.subjects.isEmpty()) {
      item {
        EmptyAttendanceCard(onSyncClick = onOpenSync)
      }
    } else {
      // Sticky header with overall % and filter chips
      item {
        SyncStatusBar(lastSyncedText = lastSyncedText, onSyncClick = onOpenSync)
      }

      item {
        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = colors.card),
          border = BorderStroke(1.dp, colors.cardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Overall Percentage",
                  style = CaptionStyle.copy(color = colors.textMuted)
                )
                Text(
                  text = savedData.overallPercentFormatted,
                  style = BigPercentageStyle.copy(
                    color = AttendanceCalculator.getStatusColor(savedData.overallPercent, targetAttendance)
                  )
                )
              }

              OutlinedPillButton(
                text = "Bunk Calc",
                icon = Icons.Outlined.Calculate,
                onClick = onOpenBunkCalc
              )
            }

            // Filter chips
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val filters = listOf("All (${subjects.size})", "Safe (${subjects.count { it.percent >= targetAttendance }})", "At risk (${subjects.count { it.percent < targetAttendance }})")
              filters.forEachIndexed { idx, label ->
                val isSelected = filterIndex == idx
                val chipBg = if (isSelected) (if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)) else colors.card
                val chipText = if (isSelected) (if (colors.isDark) Color(0xFF14141A) else Color(0xFFFFFFFF)) else colors.ink

                Box(
                  modifier = Modifier
                    .clip(RadiusPill)
                    .background(chipBg)
                    .border(BorderStroke(1.dp, if (isSelected) chipBg else colors.cardBorder), RadiusPill)
                    .clickable { filterIndex = idx }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                  Text(
                    text = label,
                    style = CaptionStyle.copy(color = chipText, fontWeight = FontWeight.Medium)
                  )
                }
              }
            }
          }
        }
      }

      // Subject Cards with mini ring, animated progress bar, bunk advice pill, and tap-to-expand what-if slider
      itemsIndexed(filteredSubjects) { index, subject ->
        val isExpanded = expandedSubjectCode == subject.code
        SubjectAttendanceCard(
          subject = subject,
          targetAttendance = targetAttendance,
          isExpanded = isExpanded,
          onToggleExpand = {
            expandedSubjectCode = if (isExpanded) null else subject.code
          }
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

// ---------------------------------------------------------------------------
// SUBJECT ATTENDANCE CARD (Mini Ring, Animated Progress, Tap-to-Expand What-If Slider)
// ---------------------------------------------------------------------------
@Composable
fun SubjectAttendanceCard(
  subject: SubjectRecord,
  targetAttendance: Int,
  isExpanded: Boolean,
  onToggleExpand: () -> Unit
) {
  val colors = LocalAppColors.current
  val statusColor = AttendanceCalculator.getStatusColor(subject.percent, targetAttendance)
  val adviceText = AttendanceCalculator.getAdviceText(
    present = subject.present,
    total = subject.total,
    targetPercent = targetAttendance
  )

  var simulateAttendCount by remember { mutableFloatStateOf(0f) }
  var simulateSkipCount by remember { mutableFloatStateOf(0f) }

  val simPresent = subject.present + simulateAttendCount.toInt()
  val simTotal = subject.total + simulateAttendCount.toInt() + simulateSkipCount.toInt()
  val simPercent = if (simTotal > 0) (simPresent.toFloat() / simTotal * 100f) else subject.percent

  Card(
    shape = RadiusCard,
    colors = CardDefaults.cardColors(containerColor = colors.card),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    border = BorderStroke(1.dp, colors.cardBorder),
    modifier = Modifier
      .fillMaxWidth()
      .animateContentSize()
      .springPressFeedback(onClick = onToggleExpand)
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Mini Ring Chart
          Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
          ) {
            Canvas(modifier = Modifier.size(44.dp)) {
              val strokeWidth = 5.dp.toPx()
              drawCircle(
                color = colors.cardBorder,
                style = Stroke(width = strokeWidth)
              )
              val sweep = (subject.percent / 100f).coerceIn(0f, 1f) * 360f
              if (sweep > 0f) {
                drawArc(
                  color = statusColor,
                  startAngle = -90f,
                  sweepAngle = sweep,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
              }
            }
            Text(
              text = String.format("%.0f", subject.percent),
              style = CaptionStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.ink)
            )
          }

          Column {
            if (subject.code.isNotBlank()) {
              Box(
                modifier = Modifier
                  .background(colors.background, RadiusSmall)
                  .border(BorderStroke(1.dp, colors.cardBorder), RadiusSmall)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = subject.code,
                  style = CaptionStyle.copy(fontSize = 10.sp, color = colors.ink, fontWeight = FontWeight.SemiBold)
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
              text = subject.name,
              style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
            )
          }
        }

        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${subject.present} / ${subject.total}",
            style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
          )
          Text(
            text = subject.percentFormatted,
            style = CaptionStyle.copy(color = statusColor, fontWeight = FontWeight.SemiBold)
          )
        }
      }

      // Animated Progress Bar with marker at target
      AttendanceProgressBar(
        percent = subject.percent,
        targetPercent = targetAttendance,
        statusColor = statusColor
      )

      // Advice Pill & Tap to expand indicator
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .background(statusColor.copy(alpha = 0.12f), RadiusPill)
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = adviceText,
            style = CaptionStyle.copy(color = statusColor, fontWeight = FontWeight.SemiBold)
          )
        }

        Text(
          text = if (isExpanded) "Hide What-if" else "What-if Calc",
          style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp)
        )
      }

      // Expandable What-If Attendance Calculator
      if (isExpanded) {
        HorizontalDivider(color = colors.cardBorder)

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Simulate Future Classes",
            style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Attend next: ${simulateAttendCount.toInt()} classes",
              style = CaptionStyle.copy(color = colors.textMuted)
            )
            Slider(
              value = simulateAttendCount,
              onValueChange = { simulateAttendCount = it },
              valueRange = 0f..10f,
              steps = 9,
              modifier = Modifier.width(180.dp),
              colors = SliderDefaults.colors(
                thumbColor = colors.ink,
                activeTrackColor = colors.ink,
                inactiveTrackColor = colors.cardBorder
              )
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Skip next: ${simulateSkipCount.toInt()} classes",
              style = CaptionStyle.copy(color = colors.textMuted)
            )
            Slider(
              value = simulateSkipCount,
              onValueChange = { simulateSkipCount = it },
              valueRange = 0f..10f,
              steps = 9,
              modifier = Modifier.width(180.dp),
              colors = SliderDefaults.colors(
                thumbColor = AccentRed,
                activeTrackColor = AccentRed,
                inactiveTrackColor = colors.cardBorder
              )
            )
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(colors.background, RadiusSmall)
              .padding(12.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(
                  text = "Projected Result",
                  style = CaptionStyle.copy(color = colors.textMuted)
                )
                Text(
                  text = String.format("%.1f%%", simPercent),
                  style = SubheadStyle.copy(
                    color = AttendanceCalculator.getStatusColor(simPercent, targetAttendance),
                    fontWeight = FontWeight.Bold
                  )
                )
              }

              Text(
                text = "$simPresent / $simTotal classes",
                style = CaptionStyle.copy(color = colors.ink, fontWeight = FontWeight.Medium)
              )
            }
          }
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// PROGRESS BAR WITH ANIMATED FILL & TARGET MARKER LINE
// ---------------------------------------------------------------------------
@Composable
fun AttendanceProgressBar(
  percent: Float,
  targetPercent: Int,
  statusColor: Color,
  modifier: Modifier = Modifier
) {
  val colors = LocalAppColors.current
  val animatedProgress by animateFloatAsState(
    targetValue = (percent / 100f).coerceIn(0f, 1f),
    animationSpec = tween(600, easing = FastOutSlowInEasing),
    label = "progress_bar_anim"
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(10.dp)
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val cr = CornerRadius(16.dp.toPx())

      // Track
      drawRoundRect(color = colors.cardBorder, size = size, cornerRadius = cr)

      // Filled Progress
      val progressW = animatedProgress * w
      if (progressW > 0f) {
        drawRoundRect(
          color = statusColor,
          size = Size(progressW, h),
          cornerRadius = cr
        )
      }

      // Target marker line
      val targetX = (targetPercent.toFloat() / 100f).coerceIn(0f, 1f) * w
      drawLine(
        color = colors.ink,
        start = Offset(targetX, 0f),
        end = Offset(targetX, h),
        strokeWidth = 2.dp.toPx()
      )
    }
  }
}

// ---------------------------------------------------------------------------
// 3. BUNK CALCULATOR SCREEN (Big 52sp Hero Number, Color Transition on Target Crossing)
// ---------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BunkCalculatorScreen(
  savedData: SavedAttendanceData?,
  targetPercent: Int,
  onBack: () -> Unit
) {
  val colors = LocalAppColors.current
  val subjects = savedData?.subjects ?: emptyList()
  var selectedSubjectIndex by remember { mutableIntStateOf(-1) } // -1 means Overall
  var willAttendCount by remember { mutableIntStateOf(0) }
  var willSkipCount by remember { mutableIntStateOf(0) }

  val currentSubject = if (selectedSubjectIndex in subjects.indices) subjects[selectedSubjectIndex] else null
  val currentPresent = currentSubject?.present ?: (savedData?.totalPresent ?: 0)
  val currentTotal = currentSubject?.total ?: (savedData?.totalClasses ?: 0)
  val currentPercent = if (currentTotal > 0) (currentPresent.toFloat() / currentTotal * 100f) else 0f

  val (projectedPresent, projectedTotal) = AttendanceCalculator.projectAttendance(
    present = currentPresent,
    total = currentTotal,
    willAttend = willAttendCount,
    willSkip = willSkipCount
  )

  val projectedPercent = if (projectedTotal > 0) {
    (projectedPresent.toFloat() / projectedTotal * 100f)
  } else 0f

  val staysAbove = projectedPercent >= targetPercent
  val animatedStatusColor by animateColorAsState(
    targetValue = if (staysAbove) (if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)) else AccentRed,
    animationSpec = tween(400),
    label = "status_color_anim"
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .springPressFeedback(onClick = onBack)
            .border(BorderStroke(1.dp, colors.cardBorder), CircleShape)
            .background(colors.card, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = colors.ink,
            modifier = Modifier.size(20.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = "Bunk Calculator",
          style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )
      }
    }

    if (savedData == null || savedData.subjects.isEmpty()) {
      item {
        EmptyAttendanceCard(onSyncClick = onBack)
      }
    } else {
      // Horizontal Subject Chips selector
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            val isSelected = selectedSubjectIndex == -1
            val chipBg = if (isSelected) (if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)) else colors.card
            val chipText = if (isSelected) (if (colors.isDark) Color(0xFF14141A) else Color(0xFFFFFFFF)) else colors.ink

            Box(
              modifier = Modifier
                .clip(RadiusPill)
                .background(chipBg)
                .border(BorderStroke(1.dp, if (isSelected) chipBg else colors.cardBorder), RadiusPill)
                .clickable {
                  selectedSubjectIndex = -1
                  willAttendCount = 0
                  willSkipCount = 0
                }
                .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
              Text(
                text = "Overall",
                style = CaptionStyle.copy(color = chipText, fontWeight = FontWeight.SemiBold)
              )
            }
          }

          itemsIndexed(subjects) { idx, sub ->
            val isSelected = selectedSubjectIndex == idx
            val chipBg = if (isSelected) (if (colors.isDark) Color(0xFFF4F2F8) else Color(0xFF14141A)) else colors.card
            val chipText = if (isSelected) (if (colors.isDark) Color(0xFF14141A) else Color(0xFFFFFFFF)) else colors.ink

            Box(
              modifier = Modifier
                .clip(RadiusPill)
                .background(chipBg)
                .border(BorderStroke(1.dp, if (isSelected) chipBg else colors.cardBorder), RadiusPill)
                .clickable {
                  selectedSubjectIndex = idx
                  willAttendCount = 0
                  willSkipCount = 0
                }
                .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
              Text(
                text = sub.code.ifBlank { sub.name.take(12) },
                style = CaptionStyle.copy(color = chipText, fontWeight = FontWeight.SemiBold)
              )
            }
          }
        }
      }

      // Projected Result Card with Big Bold 52sp Hero Number
      item {
        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = colors.card),
          border = BorderStroke(1.dp, if (staysAbove) colors.cardBorder else AccentRed),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = currentSubject?.name ?: "Overall Projected Attendance",
                style = SubheadStyle.copy(color = colors.textMuted)
              )

              Box(
                modifier = Modifier
                  .background(if (staysAbove) AccentMint else AccentOrange, RadiusPill)
                  .padding(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text(
                  text = if (staysAbove) "Above Target" else "Below Target",
                  style = CaptionStyle.copy(color = Color(0xFF14141A), fontWeight = FontWeight.Bold)
                )
              }
            }

            Text(
              text = String.format("%.1f%%", projectedPercent),
              style = HeroNumberStyle.copy(color = animatedStatusColor, fontWeight = FontWeight.Bold)
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "$projectedPresent / $projectedTotal classes held",
                style = BodyStyle.copy(color = colors.ink)
              )

              val diff = projectedPercent - currentPercent
              val diffFormatted = String.format("%+.1f%%", diff)
              Text(
                text = "Net change: $diffFormatted",
                style = CaptionStyle.copy(
                  color = if (diff >= 0) colors.ink else AccentOrange,
                  fontWeight = FontWeight.SemiBold
                )
              )
            }
          }
        }
      }

      // Steppers: Attend and Skip with Circular +/- Buttons
      item {
        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = colors.card),
          border = BorderStroke(1.dp, colors.cardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Text(
              text = "Simulate Classes",
              style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
            )

            CircularStepperRow(
              label = "I will attend classes",
              count = willAttendCount,
              accentColor = colors.ink,
              onDecrement = { if (willAttendCount > 0) willAttendCount-- },
              onIncrement = { willAttendCount++ }
            )

            HorizontalDivider(color = colors.cardBorder)

            CircularStepperRow(
              label = "I will skip classes",
              count = willSkipCount,
              accentColor = AccentRed,
              onDecrement = { if (willSkipCount > 0) willSkipCount-- },
              onIncrement = { willSkipCount++ }
            )

            if (willAttendCount > 0 || willSkipCount > 0) {
              OutlinedPillButton(
                text = "Reset simulator",
                onClick = {
                  willAttendCount = 0
                  willSkipCount = 0
                },
                modifier = Modifier.align(Alignment.End)
              )
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(32.dp))
    }
  }
}

@Composable
fun CircularStepperRow(
  label: String,
  count: Int,
  accentColor: Color,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit
) {
  val colors = LocalAppColors.current

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = BodyStyle.copy(color = colors.ink, fontWeight = FontWeight.Medium)
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .springPressFeedback(onClick = onDecrement)
          .border(BorderStroke(1.dp, colors.cardBorder), CircleShape)
          .background(colors.card, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "-",
          style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )
      }

      Text(
        text = count.toString(),
        style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold),
        modifier = Modifier.width(28.dp),
        textAlign = TextAlign.Center
      )

      Box(
        modifier = Modifier
          .size(38.dp)
          .springPressFeedback(onClick = onIncrement)
          .border(BorderStroke(1.dp, colors.cardBorder), CircleShape)
          .background(colors.card, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "+",
          style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 4. TIMETABLE & ASSIGNMENTS SCREENS (Polished Empty State with Avatar & Flat Illustration)
// ---------------------------------------------------------------------------
@Composable
fun TimetableScreen(
  avatarIndex: Int,
  expression: AvatarExpression,
  onOpenErp: () -> Unit
) {
  val colors = LocalAppColors.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Timetable",
      style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
    )

    Card(
      shape = RadiusCard,
      colors = CardDefaults.cardColors(containerColor = colors.card),
      border = BorderStroke(1.dp, colors.cardBorder),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        CharacterAvatar(
          avatarIndex = avatarIndex,
          expression = expression,
          size = 72.dp
        )

        Text(
          text = "Timetable Not Connected",
          style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )

        Text(
          text = "Your real-time attendance sync is operational. Automated timetable extraction from the ERP portal is scheduled for the next release.",
          style = BodyStyle.copy(color = colors.textMuted, textAlign = TextAlign.Center)
        )

        PrimaryPillButton(
          text = "Open ERP portal",
          onClick = onOpenErp
        )
      }
    }
  }
}

@Composable
fun AssignmentsScreen(
  avatarIndex: Int,
  expression: AvatarExpression,
  onOpenErp: () -> Unit
) {
  val colors = LocalAppColors.current

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Assignments",
      style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
    )

    Card(
      shape = RadiusCard,
      colors = CardDefaults.cardColors(containerColor = colors.card),
      border = BorderStroke(1.dp, colors.cardBorder),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        CharacterAvatar(
          avatarIndex = avatarIndex,
          expression = expression,
          size = 72.dp
        )

        Text(
          text = "Assignments Not Connected",
          style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )

        Text(
          text = "Assignment submission deadlines and grading data will sync directly from the JECRC ERP portal once module integration is live.",
          style = BodyStyle.copy(color = colors.textMuted, textAlign = TextAlign.Center)
        )

        PrimaryPillButton(
          text = "Open ERP portal",
          onClick = onOpenErp
        )
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 5. PROFILE SCREEN (Avatar Tappable, Dark Mode Toggle, Target Slider, ERP Portal)
// ---------------------------------------------------------------------------
@Composable
fun ProfileScreen(
  studentProfile: StudentProfile,
  targetAttendance: Int,
  avatarIndex: Int,
  expression: AvatarExpression,
  isDarkMode: Boolean,
  onAvatarClick: () -> Unit,
  onUpdateTarget: (target: Int) -> Unit,
  onToggleDarkMode: (enabled: Boolean) -> Unit,
  onOpenErp: () -> Unit
) {
  val colors = LocalAppColors.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    item {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Profile & Settings",
        style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
      )
    }

    // Student Info Card with Large Avatar
    item {
      Card(
        shape = RadiusCard,
        colors = CardDefaults.cardColors(containerColor = colors.card),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            CharacterAvatar(
              avatarIndex = avatarIndex,
              expression = expression,
              size = 64.dp,
              onClick = onAvatarClick
            )

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = studentProfile.name.ifBlank { "Not Available" },
                style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "JECRC University",
                style = CaptionStyle.copy(color = colors.textMuted, fontSize = 11.sp)
              )
            }
          }

          HorizontalDivider(color = colors.cardBorder)

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("profile_details_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            ProfileFieldRow(
              label = "Name",
              value = studentProfile.name.ifBlank { "Not Available" }
            )
            ProfileFieldRow(
              label = "Roll Number",
              value = studentProfile.rollNumber.ifBlank { "Not Available" }
            )
            ProfileFieldRow(
              label = "Degree",
              value = studentProfile.course.ifBlank { "Not Available" }
            )
            ProfileFieldRow(
              label = "Branch",
              value = studentProfile.department.ifBlank { "Not Available" }
            )
          }
        }
      }
    }

    // Target Attendance Setting Slider (50% to 95%)
    item {
      Card(
        shape = RadiusCard,
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Target Attendance",
              style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
            )
            Box(
              modifier = Modifier
                .background(AccentButter, RadiusPill)
                .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
              Text(
                text = "$targetAttendance%",
                style = CaptionStyle.copy(color = Color(0xFF14141A), fontWeight = FontWeight.Bold)
              )
            }
          }

          Text(
            text = "Used across all subjects and bunk calculations (50% to 95%)",
            style = CaptionStyle.copy(color = colors.textMuted)
          )

          Slider(
            value = targetAttendance.toFloat(),
            onValueChange = { onUpdateTarget(it.toInt()) },
            valueRange = 50f..95f,
            steps = 44,
            colors = SliderDefaults.colors(
              thumbColor = colors.ink,
              activeTrackColor = colors.ink,
              inactiveTrackColor = colors.cardBorder
            )
          )
        }
      }
    }

    // Dark Mode Toggle Switch
    item {
      Card(
        shape = RadiusCard,
        colors = CardDefaults.cardColors(containerColor = colors.card),
        border = BorderStroke(1.dp, colors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .background(AccentLilac, RadiusSmall),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = if (isDarkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                contentDescription = null,
                tint = Color(0xFF14141A),
                modifier = Modifier.size(20.dp)
              )
            }

            Column {
              Text(
                text = "Dark Mode",
                style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
              )
              Text(
                text = if (isDarkMode) "Dark palette active" else "Light palette active",
                style = CaptionStyle.copy(color = colors.textMuted)
              )
            }
          }

          Switch(
            checked = isDarkMode,
            onCheckedChange = { onToggleDarkMode(it) },
            colors = SwitchDefaults.colors(
              checkedThumbColor = colors.card,
              checkedTrackColor = colors.ink,
              uncheckedThumbColor = colors.textMuted,
              uncheckedTrackColor = colors.cardBorder
            )
          )
        }
      }
    }

    // Open ERP Portal Button
    item {
      PrimaryPillButton(
        text = "Open ERP portal",
        onClick = onOpenErp,
        modifier = Modifier.fillMaxWidth()
      )
    }

    item {
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

// ---------------------------------------------------------------------------
// AVATAR PICKER BOTTOM SHEET CONTENT
// ---------------------------------------------------------------------------
@Composable
fun AvatarPickerSheetContent(
  selectedAvatar: Int,
  currentExpression: AvatarExpression,
  onSelectAvatar: (Int) -> Unit
) {
  val colors = LocalAppColors.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Text(
      text = "Choose Your Character",
      style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
    )

    Text(
      text = "Select one of 8 original cartoon avatars. The expression dynamically responds to your attendance!",
      style = BodyStyle.copy(color = colors.textMuted)
    )

    // 4x2 Grid of Avatars
    val avatars = AvatarType.entries
    for (row in 0 until 2) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
      ) {
        for (col in 0 until 4) {
          val index = row * 4 + col
          if (index < avatars.size) {
            val avatar = avatars[index]
            val isSelected = selectedAvatar == index

            val bounceScale = remember { Animatable(1f) }
            val scope = rememberCoroutineScope()

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .graphicsLayer {
                  scaleX = bounceScale.value
                  scaleY = bounceScale.value
                }
                .clickable {
                  scope.launch {
                    bounceScale.animateTo(1.2f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    bounceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    onSelectAvatar(index)
                  }
                }
            ) {
              Box(
                modifier = Modifier
                  .size(56.dp)
                  .then(
                    if (isSelected) Modifier.border(3.dp, colors.ink, CircleShape)
                    else Modifier
                  ),
                contentAlignment = Alignment.Center
              ) {
                CharacterAvatar(
                  avatarIndex = index,
                  expression = currentExpression,
                  size = 52.dp
                )
              }
              Text(
                text = avatar.displayName,
                style = CaptionStyle.copy(
                  color = if (isSelected) colors.ink else colors.textMuted,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
  }
}

// ---------------------------------------------------------------------------
// RECENT UPDATES SHEET CONTENT
// ---------------------------------------------------------------------------
private fun eventBadgeColors(eventType: AttendanceEventType): Pair<Color, Color> {
  return when (eventType) {
    AttendanceEventType.PRESENT_MARKED -> AccentMint to Color(0xFF135E39)
    AttendanceEventType.ABSENT_MARKED -> AccentRed.copy(alpha = 0.16f) to AccentRed
    AttendanceEventType.OD_MARKED -> AccentSky to Color(0xFF1D438A)
    AttendanceEventType.CLASSES_MARKED,
    AttendanceEventType.ATTENDANCE_CORRECTED -> AccentButter to Color(0xFF6B4E00)
  }
}

@Composable
fun RecentUpdatesSheetContent(
  recentChanges: List<AttendanceActivityEvent>,
  onClose: () -> Unit
) {
  val colors = LocalAppColors.current
  val groupedEvents = remember(recentChanges) {
    val today = LocalDate.now()
    recentChanges.groupBy { it.dateHeading(today = today) }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Attendance Activity Log",
          style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
        )
        if (recentChanges.isNotEmpty()) {
          Text(
            text = "Recent ${recentChanges.size} update${if (recentChanges.size == 1) "" else "s"} (last 30 days)",
            style = CaptionStyle.copy(color = colors.textMuted)
          )
        }
      }

      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("activity_log_close_button")
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = "Close",
          tint = colors.ink
        )
      }
    }

    if (recentChanges.isEmpty()) {
      Text(
        text = "No changes yet. Changes appear after your next sync.",
        style = BodyStyle.copy(color = colors.textMuted)
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 180.dp, max = 420.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        groupedEvents.forEach { (heading, events) ->
          item(key = "header_$heading") {
            Text(
              text = heading,
              style = CaptionStyle.copy(
                color = colors.textMuted,
                fontWeight = FontWeight.Bold
              ),
              modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
            )
          }

          items(items = events, key = { it.id }) { event ->
            val (badgeBg, badgeText) = eventBadgeColors(event.eventType)
            val timeLabel = remember(event.timestamp) { event.formattedTime() }

            Card(
              shape = RadiusSmall,
              colors = CardDefaults.cardColors(containerColor = colors.background),
              border = BorderStroke(1.dp, colors.cardBorder),
              elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top
                ) {
                  Text(
                    text = event.subjectName,
                    style = BodyStyle.copy(
                      color = colors.ink,
                      fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                      .weight(1f)
                      .padding(end = 8.dp)
                  )
                  Text(
                    text = timeLabel,
                    style = CaptionStyle.copy(color = colors.textMuted)
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .background(badgeBg, RadiusPill)
                      .padding(horizontal = 10.dp, vertical = 4.dp)
                  ) {
                    Text(
                      text = event.eventType.label,
                      style = CaptionStyle.copy(
                        color = badgeText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                      )
                    )
                  }

                  Text(
                    text = event.changeText,
                    style = CaptionStyle.copy(
                      color = colors.ink,
                      fontWeight = FontWeight.SemiBold
                    )
                  )
                }
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

// ---------------------------------------------------------------------------
// EMPTY ATTENDANCE CARD
// ---------------------------------------------------------------------------
@Composable
fun EmptyAttendanceCard(onSyncClick: () -> Unit) {
  val colors = LocalAppColors.current

  Card(
    shape = RadiusCard,
    colors = CardDefaults.cardColors(containerColor = colors.card),
    border = BorderStroke(1.dp, colors.cardBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = "No attendance synced yet",
        style = TitleStyle.copy(color = colors.ink, fontWeight = FontWeight.Bold)
      )
      Text(
        text = "Tap 'Sync ERP' on the portal to sync your latest attendance.",
        style = BodyStyle.copy(color = colors.textMuted)
      )
      PrimaryPillButton(
        text = "Sync attendance",
        onClick = onSyncClick
      )
    }
  }
}

// ---------------------------------------------------------------------------
// SYNC STATUS BAR (Rotating icon while syncing)
// ---------------------------------------------------------------------------
@Composable
fun SyncStatusBar(
  lastSyncedText: String,
  onSyncClick: () -> Unit,
  isSyncing: Boolean = false
) {
  val colors = LocalAppColors.current

  val rotation by rememberInfiniteTransition(label = "sync_spin").animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(1000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "sync_rotate"
  )

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = "Last synced: $lastSyncedText",
      style = CaptionStyle.copy(color = colors.textMuted)
    )

    Row(
      modifier = Modifier
        .clip(RadiusPill)
        .clickable { onSyncClick() }
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Outlined.Refresh,
        contentDescription = "Sync",
        tint = colors.ink,
        modifier = Modifier
          .size(14.dp)
          .then(if (isSyncing) Modifier.rotate(rotation) else Modifier)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "Sync",
        style = CaptionStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
      )
    }
  }
}

// ---------------------------------------------------------------------------
// COMPACT ERP STATUS CARD
// ---------------------------------------------------------------------------
@Composable
fun ErpStatusCard(
  erpStatus: ErpStatusUiState,
  modifier: Modifier = Modifier
) {
  val colors = LocalAppColors.current
  val targetIndicatorColor = when (erpStatus.state) {
    ErpConnectionState.CONNECTED -> Color(0xFF22C55E)
    ErpConnectionState.SYNCING -> Color(0xFFEAB308)
    ErpConnectionState.LOGIN_REQUIRED -> AccentRed
  }
  val indicatorColor by animateColorAsState(
    targetValue = targetIndicatorColor,
    animationSpec = tween(durationMillis = 250),
    label = "erp_status_indicator_color"
  )

  Card(
    shape = RadiusCard,
    colors = CardDefaults.cardColors(containerColor = colors.card),
    border = BorderStroke(1.dp, colors.cardBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("erp_status_card")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "ERP Status",
          style = SubheadStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .border(BorderStroke(1.dp, colors.cardBorder), RadiusPill)
            .background(colors.background, RadiusPill)
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .background(indicatorColor, CircleShape)
          )
          Text(
            text = erpStatus.state.label,
            style = CaptionStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Last synced:",
            style = CaptionStyle.copy(color = colors.textMuted)
          )
          Text(
            text = erpStatus.lastSyncedTime,
            style = BodyStyle.copy(color = colors.ink, fontWeight = FontWeight.SemiBold)
          )
        }

        if (erpStatus.isMonitoringInBackground) {
          Text(
            text = "Monitoring in background",
            style = CaptionStyle.copy(color = colors.textMuted)
          )
        }
      }
    }
  }
}

@Composable
private fun ProfileFieldRow(
  label: String,
  value: String
) {
  val colors = LocalAppColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = CaptionStyle.copy(color = colors.textMuted)
    )
    Text(
      text = value,
      style = BodyStyle.copy(
        color = if (value == "Not Available") colors.textMuted else colors.ink,
        fontWeight = if (value == "Not Available") FontWeight.Normal else FontWeight.SemiBold
      ),
      textAlign = TextAlign.End,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .weight(1f)
        .padding(start = 16.dp)
    )
  }
}
