package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BearEntity
import com.example.domain.BearStatsCalculator
import com.example.domain.BristolChart
import com.example.domain.LocalDay
import com.example.domain.LocationInsights
import com.example.ui.BearTrackerViewModel
import com.example.ui.components.BearEntryCard
import com.example.ui.components.DeleteBearDialog
import com.example.ui.components.QuietWoodsEmptyCard

private const val INITIAL_HISTORY_LOAD = 8
private const val HISTORY_LOAD_STEP = 10

@Composable
fun HistoryStatsScreen(
    viewModel: BearTrackerViewModel,
    onEditBearClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val allBears by viewModel.allBears.collectAsStateWithLifecycle()
    val filteredBears by viewModel.filteredHistoryBears.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedBristol by viewModel.selectedBristolFilter.collectAsStateWithLifecycle()
    val locationInsights by viewModel.locationInsights.collectAsStateWithLifecycle()
    val homePlace by viewModel.homePlace.collectAsStateWithLifecycle()
    val workPlace by viewModel.workPlace.collectAsStateWithLifecycle()

    var chartYear by remember { mutableIntStateOf(LocalDay.today().year) }
    var bearPendingDelete by remember { mutableStateOf<BearEntity?>(null) }
    var loadedLimit by remember(searchQuery, selectedBristol) {
        mutableIntStateOf(INITIAL_HISTORY_LOAD)
    }

    val displayedBears = remember(filteredBears, loadedLimit) {
        if (filteredBears.size <= loadedLimit) filteredBears else filteredBears.subList(0, loadedLimit)
    }
    val remainingCount = (filteredBears.size - displayedBears.size).coerceAtLeast(0)

    val listState = rememberLazyListState()
    val shouldLoadMore by remember(remainingCount) {
        derivedStateOf {
            if (remainingCount <= 0) return@derivedStateOf false
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore, remainingCount) {
        if (shouldLoadMore && remainingCount > 0) {
            loadedLimit += HISTORY_LOAD_STEP
        }
    }

    val monthlyCounts = remember(allBears, chartYear) {
        BearStatsCalculator.monthlyCountsForYear(allBears, chartYear)
    }
    val bristolDist = remember(allBears) {
        BearStatsCalculator.bristolDistribution(allBears)
    }
    val hourlyDist = remember(allBears) {
        BearStatsCalculator.hourlyDistribution(allBears)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item(key = "history_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "${allBears.size} total",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Charts & Location Insights section (when there are logged bears)
            if (allBears.isNotEmpty()) {
                item(key = "location_insights") {
                    LocationInsightsCard(
                        insights = locationInsights,
                        hasConfiguredHomeOrWork = homePlace != null || workPlace != null
                    )
                }

                item(key = "chart_monthly") {
                    MonthlyBearsChartCard(
                        year = chartYear,
                        monthlyCounts = monthlyCounts,
                        onPrevYear = { chartYear-- },
                        onNextYear = { chartYear++ }
                    )
                }

                item(key = "chart_bristol") {
                    BristolDistributionChartCard(distribution = bristolDist)
                }

                item(key = "chart_hourly") {
                    HourlyBearsChartCard(hourlyCounts = hourlyDist)
                }
            }

            // Search & Bristol filter bar
            item(key = "search_filter_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = { Text(stringResource(R.string.history_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_cancel)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "filter_all") {
                            FilterChip(
                                selected = selectedBristol == null,
                                onClick = { viewModel.selectBristolFilter(null) },
                                label = { Text(stringResource(R.string.filter_all_types)) },
                                modifier = Modifier.testTag("filter_bristol_all")
                            )
                        }
                        items((1..7).toList(), key = { "filter_$it" }) { type ->
                            FilterChip(
                                selected = selectedBristol == type,
                                onClick = { viewModel.selectBristolFilter(type) },
                                label = { Text(stringResource(R.string.label_bristol_type_num, type)) },
                                modifier = Modifier.testTag("filter_bristol_$type")
                            )
                        }
                    }
                }
            }

            // Bear History List
            if (allBears.isEmpty()) {
                item(key = "history_empty") {
                    QuietWoodsEmptyCard(
                        title = stringResource(R.string.history_empty_title),
                        subtitle = stringResource(R.string.history_empty_subtitle)
                    )
                }
            } else if (filteredBears.isEmpty()) {
                item(key = "history_no_match") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.history_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(
                    items = displayedBears,
                    key = { "history_${it.id}" },
                    contentType = { "bear_card" }
                ) { bear ->
                    BearEntryCard(
                        bear = bear,
                        showDate = true,
                        onEdit = { onEditBearClick(bear.id) },
                        onDelete = { bearPendingDelete = bear }
                    )
                }

                if (remainingCount > 0) {
                    item(key = "history_load_more", contentType = "load_more") {
                        OutlinedButton(
                            onClick = { loadedLimit += HISTORY_LOAD_STEP },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("history_show_more_button")
                        ) {
                            Text(text = stringResource(R.string.map_show_more, remainingCount))
                        }
                    }
                }
            }
        }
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
private fun MonthlyBearsChartCard(
    year: Int,
    monthlyCounts: List<Pair<String, Int>>,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit
) {
    val maxVal = (monthlyCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.chart_bears_per_month),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevYear) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous year"
                        )
                    }
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onNextYear) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next year"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                monthlyCounts.forEach { (label, count) ->
                    val fraction = count.toFloat() / maxVal.toFloat()
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (count > 0) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(trackColor),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((84f * fraction).coerceAtLeast(8f).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(barColor)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BristolDistributionChartCard(
    distribution: List<Pair<Int, Int>>
) {
    val maxVal = (distribution.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.chart_bristol_distribution),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(2.dp))

            distribution.forEach { (type, count) ->
                val info = BristolChart.infoFor(type)
                val fraction = count.toFloat() / maxVal.toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "T$type",
                        style = MaterialTheme.typography.labelMedium,
                        color = info.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(26.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(trackColor)
                    ) {
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction.coerceAtLeast(0.05f))
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(info.accentColor)
                            )
                        }
                    }
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyBearsChartCard(
    hourlyCounts: List<Pair<Int, Int>>
) {
    val maxVal = (hourlyCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.chart_bears_by_hour),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val count = hourlyCounts.size.coerceAtLeast(1)
                val gap = 4.dp.toPx()
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                hourlyCounts.forEachIndexed { idx, (_, value) ->
                    val x = idx * (barWidth + gap)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner
                    )
                    if (value > 0) {
                        val barH = (size.height * (value.toFloat() / maxVal.toFloat()))
                            .coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("12a", "6a", "12p", "6p", "11p").forEach { tick ->
                    Text(
                        text = tick,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LocationInsightsCard(
    insights: LocationInsights,
    hasConfiguredHomeOrWork: Boolean
) {
    val total = insights.totalBears.coerceAtLeast(1)
    val homePct = ((insights.homeCount * 100.0) / total).toInt()
    val workPct = ((insights.workCount * 100.0) / total).toInt()
    val maxAreaCount = (insights.topOutsideAreas.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_location_insights_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.history_locations_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // At Home & At Work stat tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LocationRoleStatTile(
                    label = stringResource(R.string.history_at_home),
                    count = insights.homeCount,
                    percent = homePct,
                    icon = Icons.Filled.Home,
                    accent = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f)
                )
                LocationRoleStatTile(
                    label = stringResource(R.string.history_at_work),
                    count = insights.workCount,
                    percent = workPct,
                    icon = Icons.Filled.Work,
                    accent = MaterialTheme.colorScheme.secondary,
                    container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                )
            }

            // Most popular areas outside Home & Work
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.history_popular_outside_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (insights.topOutsideAreas.isEmpty()) {
                    Text(
                        text = stringResource(R.string.history_popular_outside_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    insights.topOutsideAreas.forEach { area ->
                        val fraction = (area.count.toFloat() / maxAreaCount.toFloat()).coerceAtLeast(0.08f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = area.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = area.count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(trackColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.tertiary)
                                )
                            }
                        }
                    }
                }
            }

            if (!hasConfiguredHomeOrWork) {
                Text(
                    text = stringResource(R.string.history_home_work_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LocationRoleStatTile(
    label: String,
    count: Int,
    percent: Int,
    icon: ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
