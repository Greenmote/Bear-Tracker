package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BearEntity
import com.example.domain.BearDateFormatter
import com.example.domain.CalendarSummaryStats
import com.example.domain.LocalDay
import com.example.domain.MonthKey
import com.example.ui.BearTrackerViewModel
import com.example.ui.components.BearEntryCard
import com.example.ui.components.DeleteBearDialog
import com.example.ui.components.PawPrintIcon
import com.example.ui.components.QuietWoodsEmptyCard
import java.util.Locale

@Composable
fun CalendarScreen(
    viewModel: BearTrackerViewModel,
    onLogBearClick: (LocalDay) -> Unit,
    onEditBearClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedMonth by viewModel.displayedMonth.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
    val bearsByDay by viewModel.bearsByDay.collectAsStateWithLifecycle()
    val selectedDayBears by viewModel.selectedDayBears.collectAsStateWithLifecycle()
    val stats by viewModel.summaryStats.collectAsStateWithLifecycle()

    val today = remember { LocalDay.today() }
    val todayMonth = remember(today) { MonthKey(today.year, today.month) }
    val isOnToday = selectedDay == today && displayedMonth == todayMonth
    var bearPendingDelete by remember { mutableStateOf<BearEntity?>(null) }

    val listState = rememberLazyListState()
    var isFabExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                if (index == 0 && offset <= 12) {
                    isFabExpanded = true
                } else {
                    val scrollingDown = index > prevIndex || (index == prevIndex && offset > prevOffset + 6)
                    val scrollingUp = index < prevIndex || (index == prevIndex && offset < prevOffset - 6)
                    if (scrollingDown) {
                        isFabExpanded = false
                    } else if (scrollingUp) {
                        isFabExpanded = true
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Woodland Header & Top Stats
            item(key = "header_stats") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = BearDateFormatter.formatDisplayDay(today),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(
                            visible = !isOnToday,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.goToToday() },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("calendar_today_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Today,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.calendar_today))
                            }
                        }
                    }

                    StatsSummaryStrip(stats = stats)
                }
            }

            // Month Calendar Card
            item(key = "month_calendar") {
                WoodlandMonthCalendarCard(
                    monthKey = displayedMonth,
                    selectedDay = selectedDay,
                    today = today,
                    bearsByDay = bearsByDay,
                    onPreviousMonth = viewModel::goToPreviousMonth,
                    onNextMonth = viewModel::goToNextMonth,
                    onDayClick = viewModel::selectDay
                )
            }

            // Selected Day Header
            item(key = "selected_day_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = BearDateFormatter.formatDisplayDay(selectedDay),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (selectedDayBears.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (selectedDayBears.size == 1) {
                                    stringResource(R.string.bears_visited_one)
                                } else {
                                    stringResource(R.string.bears_visited_many, selectedDayBears.size)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Selected Day Bear List or Cozy Empty State
            if (selectedDayBears.isEmpty()) {
                item(key = "empty_day") {
                    QuietWoodsEmptyCard(
                        title = stringResource(R.string.empty_day_title),
                        subtitle = stringResource(R.string.empty_day_subtitle)
                    )
                }
            } else {
                items(
                    items = selectedDayBears,
                    key = { it.id }
                ) { bear ->
                    BearEntryCard(
                        bear = bear,
                        onEdit = { onEditBearClick(bear.id) },
                        onDelete = { bearPendingDelete = bear }
                    )
                }
            }
        }

        // Prominent "Log a bear" Extended FAB that smoothly shrinks to a "+" button when scrolling down
        ExtendedFloatingActionButton(
            onClick = { onLogBearClick(selectedDay) },
            expanded = isFabExpanded,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.log_a_bear)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.log_a_bear),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("log_a_bear_fab")
        )
    }

    bearPendingDelete?.let { target ->
        DeleteBearDialog(
            onConfirm = {
                viewModel.deleteBear(target)
                bearPendingDelete = null
            },
            onDismiss = { bearPendingDelete = null }
        )
    }
}

@Composable
private fun StatsSummaryStrip(stats: CalendarSummaryStats) {
    val avgText = stats.averageBristol?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "—"
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
        )
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPill(
                    label = stringResource(R.string.stat_this_month),
                    value = stats.bearsThisMonth.toString(),
                    icon = Icons.Outlined.CalendarMonth,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = stringResource(R.string.stat_this_year),
                    value = stats.bearsThisYear.toString(),
                    icon = Icons.Outlined.Spa,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPill(
                    label = stringResource(R.string.stat_avg_bristol),
                    value = avgText,
                    icon = null,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatPill(
                    label = stringResource(R.string.stat_streak),
                    value = stringResource(R.string.stat_streak_days, stats.currentStreakDays),
                    icon = Icons.Outlined.LocalFireDepartment,
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    icon: ImageVector?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.88f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    PawPrintIcon(
                        modifier = Modifier.size(17.dp),
                        tint = accent
                    )
                }
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WoodlandMonthCalendarCard(
    monthKey: MonthKey,
    selectedDay: LocalDay,
    today: LocalDay,
    bearsByDay: Map<LocalDay, List<BearEntity>>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDay) -> Unit
) {
    val daysOfWeek = remember { listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") }
    val leadingBlanks = remember(monthKey) { monthKey.leadingEmptyCellsSundayFirst() }
    val totalDays = remember(monthKey) { monthKey.daysInMonth() }
    val totalCells = remember(leadingBlanks, totalDays) {
        val raw = leadingBlanks + totalDays
        ((raw + 6) / 7) * 7
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            // Month navigation header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.calendar_prev_month)
                    )
                }

                Text(
                    text = monthKey.formattedTitle(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.calendar_next_month)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                daysOfWeek.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar weeks
            val rowCount = totalCells / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (week in 0 until rowCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = week * 7 + col
                            val dayNumber = cellIndex - leadingBlanks + 1
                            if (dayNumber in 1..totalDays) {
                                val day = LocalDay(monthKey.year, monthKey.month, dayNumber)
                                val count = bearsByDay[day]?.size ?: 0
                                CalendarDayCell(
                                    dayNumber = dayNumber,
                                    bearCount = count,
                                    isToday = day == today,
                                    isSelected = day == selectedDay,
                                    onClick = { onDayClick(day) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    bearCount: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        bearCount > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }

    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    val pawTint = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.primary
    }

    val todayBorder = if (isToday && !isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
    } else {
        null
    }

    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .then(
                if (todayBorder != null) {
                    Modifier.border(todayBorder, RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag("calendar_day_$dayNumber"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected || bearCount > 0) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
            if (bearCount > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    PawPrintIcon(
                        modifier = Modifier.size(11.dp),
                        tint = pawTint
                    )
                    if (bearCount > 1) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = bearCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
