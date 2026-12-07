package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BackgroundSoft
import com.example.ui.theme.BodyStyle
import com.example.ui.theme.CaptionStyle
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.LargeNumberStyle
import com.example.ui.theme.PastelBlue
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelYellow
import com.example.ui.theme.StatusNormal
import com.example.ui.theme.StatusOrange
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SubheadStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TitleStyle
import kotlin.math.roundToInt

@Composable
fun AttendanceTrendScreen(
  savedData: SavedAttendanceData?,
  targetPercent: Int,
  trendPoints: List<TrendDataPoint>,
  onBack: () -> Unit,
  onOpenBunkCalc: () -> Unit,
  modifier: Modifier = Modifier
) {
  var selectedIndex by remember { mutableIntStateOf(if (trendPoints.isNotEmpty()) trendPoints.size - 1 else -1) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(BackgroundSoft)
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Header
    item {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onBack) {
          Icon(
            imageVector = Icons.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkPrimary
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "30-Day Trend",
          style = TitleStyle
        )
      }
    }

    if (savedData == null || savedData.subjects.isEmpty() || trendPoints.size < 2) {
      item {
        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, CardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(text = "Trend appears after a few syncs", style = SubheadStyle)
            Text(
              text = "Sync attendance from the ERP portal at least twice to track your consistency graph over time.",
              style = BodyStyle
            )
          }
        }
      }
    } else {
      // Summary Statistics Row
      item {
        val currentPercent = trendPoints.lastOrNull()?.percent ?: savedData.overallPercent
        val avgPercent = trendPoints.map { it.percent }.average().toFloat()
        val highestPoint = trendPoints.maxByOrNull { it.percent }
        val lowestPoint = trendPoints.minByOrNull { it.percent }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          PastelTile(
            title = "Current",
            value = String.format("%.1f%%", currentPercent),
            backgroundColor = PastelBlue,
            modifier = Modifier.weight(1f)
          )
          PastelTile(
            title = "30-Day Avg",
            value = String.format("%.1f%%", avgPercent),
            backgroundColor = PastelYellow,
            modifier = Modifier.weight(1f)
          )
          PastelTile(
            title = "Target",
            value = "$targetPercent%",
            backgroundColor = PastelLilac,
            modifier = Modifier.weight(1f)
          )
        }
      }

      // Interactive Line Graph Card
      item {
        val selectedPoint = if (selectedIndex in trendPoints.indices) trendPoints[selectedIndex] else trendPoints.last()

        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, CardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("attendance_trend_graph_card")
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column {
                Text(text = "Attendance Consistency", style = SubheadStyle)
                Text(
                  text = "${selectedPoint.dateFormatted}: ${String.format("%.1f%%", selectedPoint.percent)} (${selectedPoint.present}/${selectedPoint.total})",
                  style = CaptionStyle.copy(color = InkPrimary)
                )
              }

              Box(
                modifier = Modifier
                  .background(
                    if (selectedPoint.percent >= targetPercent) PastelBlue else PastelYellow,
                    RadiusSmall
                  )
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = if (selectedPoint.percent >= targetPercent) "On Track" else "Under Target",
                  style = CaptionStyle.copy(
                    color = if (selectedPoint.percent >= targetPercent) StatusNormal else StatusOrange
                  )
                )
              }
            }

            // Canvas Line Chart
            AttendanceTrendCanvas(
              points = trendPoints,
              targetPercent = targetPercent,
              selectedIndex = selectedIndex,
              onSelectIndex = { selectedIndex = it },
              modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
            )

            // X-Axis Date Labels
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              val firstDate = trendPoints.first().dateFormatted
              val lastDate = trendPoints.last().dateFormatted

              Text(text = firstDate, style = CaptionStyle)
              if (trendPoints.size > 2) {
                val midDate = trendPoints[trendPoints.size / 2].dateFormatted
                Text(text = midDate, style = CaptionStyle)
              }
              Text(text = lastDate, style = CaptionStyle)
            }
          }
        }
      }

      // Insights & Breakdown Card
      item {
        val daysAboveTarget = trendPoints.count { it.percent >= targetPercent }
        val highestPoint = trendPoints.maxByOrNull { it.percent }
        val lowestPoint = trendPoints.minByOrNull { it.percent }
        val firstPercent = trendPoints.firstOrNull()?.percent ?: 0f
        val latestPercent = trendPoints.lastOrNull()?.percent ?: 0f
        val netChange = latestPercent - firstPercent

        Card(
          shape = RadiusCard,
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, CardBorder),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text(text = "Consistency Insights", style = SubheadStyle)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(text = "Days Above Target ($targetPercent%)", style = BodyStyle.copy(color = TextMuted))
              Text(text = "$daysAboveTarget of ${trendPoints.size} syncs", style = BodyStyle)
            }

            if (highestPoint != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(text = "Highest Attendance", style = BodyStyle.copy(color = TextMuted))
                Text(
                  text = "${String.format("%.1f%%", highestPoint.percent)} (${highestPoint.dateFormatted})",
                  style = BodyStyle
                )
              }
            }

            if (lowestPoint != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(text = "Lowest Attendance", style = BodyStyle.copy(color = TextMuted))
                Text(
                  text = "${String.format("%.1f%%", lowestPoint.percent)} (${lowestPoint.dateFormatted})",
                  style = BodyStyle
                )
              }
            }

            HorizontalDivider(color = CardBorder)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(text = "Overall Net Trend", style = BodyStyle.copy(color = TextMuted))
              Text(
                text = String.format("%+.1f%%", netChange),
                style = BodyStyle.copy(
                  color = if (netChange >= 0) StatusNormal else StatusOrange
                )
              )
            }
          }
        }
      }

      // Quick action: Open Bunk Calculator
      item {
        Button(
          onClick = onOpenBunkCalc,
          shape = RadiusSmall,
          colors = ButtonDefaults.buttonColors(
            containerColor = InkPrimary,
            contentColor = CardWhite
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
        ) {
          Icon(
            imageVector = Icons.Outlined.Calculate,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = "Open Bunk Calculator", style = BodyStyle.copy(color = CardWhite))
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
fun AttendanceTrendCanvas(
  points: List<TrendDataPoint>,
  targetPercent: Int,
  selectedIndex: Int,
  onSelectIndex: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .pointerInput(points) {
        detectTapGestures { offset ->
          val stepX = size.width / (points.size - 1).coerceAtLeast(1)
          val idx = (offset.x / stepX).roundToInt().coerceIn(0, points.size - 1)
          onSelectIndex(idx)
        }
      }
      .pointerInput(points) {
        detectDragGestures { change, _ ->
          val stepX = size.width / (points.size - 1).coerceAtLeast(1)
          val idx = (change.position.x / stepX).roundToInt().coerceIn(0, points.size - 1)
          onSelectIndex(idx)
        }
      }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      if (points.isEmpty()) return@Canvas

      val minY = 0f
      val maxY = 100f
      val rangeY = maxY - minY

      fun getY(percent: Float): Float {
        val normalized = (percent - minY) / rangeY
        return h - (normalized * h)
      }

      fun getX(index: Int): Float {
        return (index.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
      }

      // 1. Draw Grid Lines (25%, 50%, 75%, 100%)
      val gridLevels = listOf(25f, 50f, 75f, 100f)
      val dashPathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

      gridLevels.forEach { lvl ->
        val y = getY(lvl)
        drawLine(
          color = CardBorder,
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = 1.dp.toPx()
        )
      }

      // 2. Target Line
      val targetY = getY(targetPercent.toFloat())
      drawLine(
        color = StatusOrange,
        start = Offset(0f, targetY),
        end = Offset(w, targetY),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = dashPathEffect
      )

      // 3. Connect Points Path
      val linePath = Path()
      points.forEachIndexed { i, p ->
        val x = getX(i)
        val y = getY(p.percent)
        if (i == 0) {
          linePath.moveTo(x, y)
        } else {
          linePath.lineTo(x, y)
        }
      }

      drawPath(
        path = linePath,
        color = InkPrimary,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
      )

      // 4. Draw Small Data Dots
      points.forEachIndexed { i, p ->
        val x = getX(i)
        val y = getY(p.percent)
        drawCircle(
          color = InkPrimary,
          radius = 2.5.dp.toPx(),
          center = Offset(x, y)
        )
      }

      // 5. Highlight Selected Point
      if (selectedIndex in points.indices) {
        val selX = getX(selectedIndex)
        val selY = getY(points[selectedIndex].percent)

        // Vertical guide line
        drawLine(
          color = TextMuted.copy(alpha = 0.5f),
          start = Offset(selX, 0f),
          end = Offset(selX, h),
          strokeWidth = 1.dp.toPx(),
          pathEffect = dashPathEffect
        )

        // Outer halo
        drawCircle(
          color = PastelBlue,
          radius = 8.dp.toPx(),
          center = Offset(selX, selY)
        )

        // Inner solid dot
        drawCircle(
          color = InkPrimary,
          radius = 4.dp.toPx(),
          center = Offset(selX, selY)
        )
      }
    }
  }
}
