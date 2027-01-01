package com.example.ui.screens

import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Point
import android.graphics.Typeface
import android.view.MotionEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.BearEntity
import com.example.data.preferences.DarkModePreference
import com.example.domain.BearDateFormatter
import com.example.domain.BristolChart
import com.example.ui.BearTrackerViewModel
import com.example.ui.components.BearEntryCard
import com.example.ui.components.BristolIllustration
import com.example.ui.components.DeleteBearDialog
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.io.File
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToLong

private const val INITIAL_MAP_LIST_LOAD = 8
private const val MAP_LIST_LOAD_STEP = 10

private enum class MapSheetTab {
    IN_VIEW,
    ALL_PINNED,
    UNPINNED
}

private data class BearPinCluster(
    val key: String,
    val latitude: Double,
    val longitude: Double,
    val bears: List<BearEntity>
) {
    val count: Int get() = bears.size
    val displayPlace: String?
        get() = bears.firstNotNullOfOrNull { it.placeName?.takeIf(String::isNotBlank) }
}

private data class VisibleBounds(
    val north: Double,
    val south: Double,
    val east: Double,
    val west: Double
) {
    fun contains(lat: Double, lon: Double): Boolean {
        val latOk = lat in south..north
        val lonOk = if (west <= east) {
            lon in west..east
        } else {
            // Antimeridian wrap
            lon >= west || lon <= east
        }
        return latOk && lonOk
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BearMapScreen(
    viewModel: BearTrackerViewModel,
    onEditBearClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current.density

    val allBears by viewModel.allBears.collectAsStateWithLifecycle()
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val isDarkMap = when (themeSettings.darkMode) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    val pinnedBears = remember(allBears) { allBears.filter { it.hasCoordinates } }
    val unpinnedBears = remember(allBears) { allBears.filter { !it.hasCoordinates } }

    // Group bears logged at the same coordinates (~11m tolerance) into pin clusters
    val clusters = remember(pinnedBears) {
        pinnedBears
            .groupBy { bear ->
                val latKey = (bear.latitude!! * 10_000.0).roundToLong()
                val lonKey = (bear.longitude!! * 10_000.0).roundToLong()
                "$latKey,$lonKey"
            }
            .map { (key, list) ->
                val sorted = list.sortedByDescending { it.dateTime }
                val avgLat = sorted.map { it.latitude!! }.average()
                val avgLon = sorted.map { it.longitude!! }.average()
                BearPinCluster(
                    key = key,
                    latitude = avgLat,
                    longitude = avgLon,
                    bears = sorted
                )
            }
    }

    var selectedClusterKey by remember { mutableStateOf<String?>(null) }
    val selectedCluster = remember(clusters, selectedClusterKey) {
        clusters.firstOrNull { it.key == selectedClusterKey }
    }

    var activeTab by remember { mutableStateOf(MapSheetTab.IN_VIEW) }
    var visibleBounds by remember { mutableStateOf<VisibleBounds?>(null) }
    var loadedLimit by remember(activeTab) { mutableIntStateOf(INITIAL_MAP_LIST_LOAD) }
    var bearPendingDelete by remember { mutableStateOf<BearEntity?>(null) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var hasAppliedInitialBounds by remember { mutableStateOf(false) }

    val inViewBears = remember(pinnedBears, visibleBounds) {
        val bounds = visibleBounds ?: return@remember pinnedBears
        pinnedBears.filter { bounds.contains(it.latitude!!, it.longitude!!) }
    }

    // Configure osmdroid once for fast multi-threaded tile caching in cacheDir (zero storage permissions)
    remember(context) {
        val config = Configuration.getInstance()
        config.userAgentValue = context.packageName
        val baseDir = File(context.cacheDir, "osmdroid")
        val tileDir = File(baseDir, "tiles")
        baseDir.mkdirs()
        tileDir.mkdirs()
        config.osmdroidBasePath = baseDir
        config.osmdroidTileCache = tileDir
        config.tileDownloadThreads = 4
        config.tileFileSystemThreads = 4
        config.cacheMapTileCount = 24
        true
    }

    val pinFillColor = MaterialTheme.colorScheme.secondary.toArgb()
    val pinSelectedFillColor = MaterialTheme.colorScheme.tertiary.toArgb()
    val pinTextColor = MaterialTheme.colorScheme.onSecondary.toArgb()
    val pinSelectedTextColor = MaterialTheme.colorScheme.onTertiary.toArgb()
    val pinBorderColor = MaterialTheme.colorScheme.surface.toArgb()

    // Single lightweight Canvas overlay for all pins (fast viewport-culled drawing, zero Marker churn)
    val pinsOverlay = remember(density) {
        BearPinsOverlay(
            density = density,
            onClusterSelected = { key -> selectedClusterKey = key }
        )
    }

    // Sync overlay data & colors cleanly without recreating the overlay
    LaunchedEffect(
        clusters,
        selectedClusterKey,
        pinFillColor,
        pinSelectedFillColor,
        pinTextColor,
        pinSelectedTextColor,
        pinBorderColor
    ) {
        pinsOverlay.updateStyle(
            fillColor = pinFillColor,
            selectedFillColor = pinSelectedFillColor,
            textColor = pinTextColor,
            selectedTextColor = pinSelectedTextColor,
            borderColor = pinBorderColor
        )
        pinsOverlay.updateClusters(clusters, selectedClusterKey)
        mapViewRef?.invalidate()
    }

    val mapLoadingBgColor = MaterialTheme.colorScheme.surfaceContainer.toArgb()
    val mapLoadingLineColor = MaterialTheme.colorScheme.outlineVariant.toArgb()

    // Apply dark or light map tile appearance reactively whenever app theme changes
    LaunchedEffect(isDarkMap, mapLoadingBgColor, mapLoadingLineColor, mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        applyMapTheme(mv, isDarkMap, mapLoadingBgColor, mapLoadingLineColor)
    }

    // If Room emits pinned bears right after first composition, jump immediately (no animation/delay)
    LaunchedEffect(clusters.isNotEmpty(), mapViewRef) {
        val mv = mapViewRef ?: return@LaunchedEffect
        if (!hasAppliedInitialBounds && clusters.isNotEmpty()) {
            snapCameraToClusters(mv, clusters)
            hasAppliedInitialBounds = true
            val bb = mv.boundingBox
            visibleBounds = VisibleBounds(bb.latNorth, bb.latSouth, bb.lonEast, bb.lonWest)
        }
    }

    DisposableEffect(lifecycleOwner, mapViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    val listForActiveTab = when (activeTab) {
        MapSheetTab.IN_VIEW -> inViewBears
        MapSheetTab.ALL_PINNED -> pinnedBears
        MapSheetTab.UNPINNED -> unpinnedBears
    }
    val displayedItems = remember(listForActiveTab, loadedLimit) {
        if (listForActiveTab.size <= loadedLimit) listForActiveTab else listForActiveTab.subList(0, loadedLimit)
    }
    val remainingCount = (listForActiveTab.size - displayedItems.size).coerceAtLeast(0)

    val sheetListState = rememberLazyListState()
    val shouldLoadMore by remember(remainingCount) {
        derivedStateOf {
            if (remainingCount <= 0) return@derivedStateOf false
            val layoutInfo = sheetListState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(activeTab) {
        sheetListState.scrollToItem(0)
    }

    LaunchedEffect(shouldLoadMore, remainingCount) {
        if (shouldLoadMore && remainingCount > 0) {
            loadedLimit += MAP_LIST_LOAD_STEP
        }
    }

    BottomSheetScaffold(
        modifier = modifier.fillMaxSize(),
        scaffoldState = scaffoldState,
        sheetPeekHeight = 148.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        sheetShadowElevation = 6.dp,
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // Compact filter tabs (In view / All pinned / No pin)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "tab_in_view") {
                            FilterChip(
                                selected = activeTab == MapSheetTab.IN_VIEW,
                                onClick = { activeTab = MapSheetTab.IN_VIEW },
                                label = {
                                    Text(stringResource(R.string.map_tab_in_view, inViewBears.size))
                                },
                                modifier = Modifier.testTag("map_tab_in_view")
                            )
                        }
                        item(key = "tab_all_pinned") {
                            FilterChip(
                                selected = activeTab == MapSheetTab.ALL_PINNED,
                                onClick = { activeTab = MapSheetTab.ALL_PINNED },
                                label = {
                                    Text(stringResource(R.string.map_tab_all_pinned, pinnedBears.size))
                                },
                                modifier = Modifier.testTag("map_tab_all_pinned")
                            )
                        }
                        if (unpinnedBears.isNotEmpty()) {
                            item(key = "tab_unpinned") {
                                FilterChip(
                                    selected = activeTab == MapSheetTab.UNPINNED,
                                    onClick = { activeTab = MapSheetTab.UNPINNED },
                                    label = {
                                        Text(stringResource(R.string.map_tab_unpinned, unpinnedBears.size))
                                    },
                                    modifier = Modifier.testTag("map_tab_unpinned")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Progressively lazy-loaded list of bears below the map (8 initial, +10 as you scroll)
                LazyColumn(
                    state = sheetListState,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (displayedItems.isEmpty()) {
                        item(key = "sheet_empty", contentType = "empty") {
                            val message = when (activeTab) {
                                MapSheetTab.IN_VIEW -> if (pinnedBears.isEmpty()) {
                                    stringResource(R.string.map_empty_pins)
                                } else {
                                    stringResource(R.string.map_empty_in_view)
                                }
                                MapSheetTab.ALL_PINNED -> stringResource(R.string.map_empty_pins)
                                MapSheetTab.UNPINNED -> stringResource(R.string.map_empty_pins)
                            }
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else if (activeTab == MapSheetTab.UNPINNED) {
                        items(
                            items = displayedItems,
                            key = { "unpinned_${it.id}" },
                            contentType = { "unpinned_row" }
                        ) { bear ->
                            UnpinnedBearRow(
                                bear = bear,
                                onAddPin = { onEditBearClick(bear.id) }
                            )
                        }
                    } else {
                        items(
                            items = displayedItems,
                            key = { "pinned_${it.id}" },
                            contentType = { "bear_card" }
                        ) { bear ->
                            BearEntryCard(
                                bear = bear,
                                showDate = true,
                                onEdit = { onEditBearClick(bear.id) },
                                onDelete = { bearPendingDelete = bear },
                                onClick = {
                                    val latKey = (bear.latitude!! * 10_000.0).roundToLong()
                                    val lonKey = (bear.longitude!! * 10_000.0).roundToLong()
                                    selectedClusterKey = "$latKey,$lonKey"
                                    mapViewRef?.let { mv ->
                                        val targetZoom = max(mv.zoomLevelDouble, 15.0)
                                        mv.controller.setZoom(targetZoom)
                                        mv.controller.setCenter(GeoPoint(bear.latitude, bear.longitude))
                                    }
                                }
                            )
                        }
                    }

                    if (remainingCount > 0) {
                        item(key = "show_more", contentType = "load_more") {
                            OutlinedButton(
                                onClick = { loadedLimit += MAP_LIST_LOAD_STEP },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("map_show_more_button")
                            ) {
                                Text(text = stringResource(R.string.map_show_more, remainingCount))
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Full-screen interactive OpenStreetMap (no parent scroll interception!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bear_osm_map"),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        isFlingEnabled = true
                        isTilesScaledToDpi = true
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        minZoomLevel = 2.5
                        maxZoomLevel = 19.5

                        // Add fast custom pin overlay & apply current light/dark map styling immediately
                        overlays.add(pinsOverlay)
                        applyMapTheme(this, isDarkMap, mapLoadingBgColor, mapLoadingLineColor)

                        // Snap immediately on load — zero scroll/zoom animation delay
                        if (clusters.isNotEmpty()) {
                            snapCameraToClusters(this, clusters)
                            hasAppliedInitialBounds = true
                        } else {
                            controller.setZoom(3.5)
                            controller.setCenter(GeoPoint(39.8, -98.5))
                        }

                        // Debounced viewport listener (fires only after panning/zooming settles)
                        addMapListener(
                            DelayedMapListener(
                                object : MapListener {
                                    override fun onScroll(event: ScrollEvent?): Boolean {
                                        val bb = boundingBox
                                        visibleBounds = VisibleBounds(
                                            bb.latNorth,
                                            bb.latSouth,
                                            bb.lonEast,
                                            bb.lonWest
                                        )
                                        return false
                                    }

                                    override fun onZoom(event: ZoomEvent?): Boolean {
                                        val bb = boundingBox
                                        visibleBounds = VisibleBounds(
                                            bb.latNorth,
                                            bb.latSouth,
                                            bb.lonEast,
                                            bb.lonWest
                                        )
                                        return false
                                    }
                                },
                                220L
                            )
                        )

                        mapViewRef = this
                    }
                },
                onRelease = { mapView ->
                    mapView.onPause()
                    mapView.onDetach()
                    if (mapViewRef == mapView) mapViewRef = null
                }
            )

            // Floating Fit-All recenter button in top right
            if (clusters.isNotEmpty()) {
                FilledTonalIconButton(
                    onClick = {
                        selectedClusterKey = null
                        mapViewRef?.let { snapCameraToClusters(it, clusters) }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = stringResource(R.string.map_recenter)
                    )
                }
            }

            // Floating bear detail card when a pin (single or multi-bear spot) is tapped
            AnimatedVisibility(
                visible = selectedCluster != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                selectedCluster?.let { cluster ->
                    PinClusterDetailCard(
                        cluster = cluster,
                        onEditBear = onEditBearClick,
                        onDismiss = { selectedClusterKey = null }
                    )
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

/**
 * Computes and snaps the MapView camera synchronously to show all clusters with zero scroll/zoom animation delay.
 */
private fun snapCameraToClusters(mapView: MapView, clusters: List<BearPinCluster>) {
    if (clusters.isEmpty()) return
    if (clusters.size == 1) {
        val single = clusters.first()
        mapView.controller.setZoom(14.5)
        mapView.controller.setCenter(GeoPoint(single.latitude, single.longitude))
        return
    }

    var minLat = Double.POSITIVE_INFINITY
    var maxLat = Double.NEGATIVE_INFINITY
    var minLon = Double.POSITIVE_INFINITY
    var maxLon = Double.NEGATIVE_INFINITY
    for (c in clusters) {
        if (c.latitude < minLat) minLat = c.latitude
        if (c.latitude > maxLat) maxLat = c.latitude
        if (c.longitude < minLon) minLon = c.longitude
        if (c.longitude > maxLon) maxLon = c.longitude
    }

    val centerLat = (minLat + maxLat) / 2.0
    val centerLon = (minLon + maxLon) / 2.0
    val latSpan = (maxLat - minLat).coerceAtLeast(0.002)
    val lonSpan = (maxLon - minLon).coerceAtLeast(0.002)
    val span = max(latSpan * 1.4, lonSpan * 1.4)
    val zoom = (ln(360.0 / span) / ln(2.0)).coerceIn(3.0, 15.5)

    mapView.controller.setZoom(zoom)
    mapView.controller.setCenter(GeoPoint(centerLat, centerLon))
}

/**
 * Applies a hue-preserving dark mode ColorMatrix filter to OSMDroid map tiles when the app is in dark mode,
 * keeping water deep blue and parks forest green while turning bright paper backgrounds into dark charcoal.
 */
private fun applyMapTheme(
    mapView: MapView,
    isDarkMode: Boolean,
    loadingBgColor: Int,
    loadingLineColor: Int
) {
    val tilesOverlay = mapView.overlayManager.tilesOverlay
    tilesOverlay.loadingBackgroundColor = loadingBgColor
    tilesOverlay.loadingLineColor = loadingLineColor
    if (isDarkMode) {
        // 1. Invert RGB lightness
        val invert = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        // 2. Rotate hue 180 degrees to restore natural blue water & green woodland hues
        val hueRotate180 = ColorMatrix(
            floatArrayOf(
                -0.574f, 1.43f, 0.144f, 0f, 0f,
                0.426f, 0.43f, 0.144f, 0f, 0f,
                0.426f, 1.43f, -0.856f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        // 3. Soften contrast slightly & lift deep black to warm charcoal
        val soften = ColorMatrix(
            floatArrayOf(
                0.86f, 0f, 0f, 0f, 18f,
                0f, 0.86f, 0f, 0f, 20f,
                0f, 0f, 0.88f, 0f, 22f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        invert.postConcat(hueRotate180)
        invert.postConcat(soften)
        tilesOverlay.setColorFilter(ColorMatrixColorFilter(invert))
    } else {
        tilesOverlay.setColorFilter(null)
    }
    mapView.invalidate()
}

/**
 * High-performance custom OSMDroid Overlay that draws simplified circular pins directly on the hardware Canvas,
 * with viewport culling and count badges for locations with multiple bears.
 */
private class BearPinsOverlay(
    private val density: Float,
    private val onClusterSelected: (String?) -> Unit
) : Overlay() {

    private var clusters: List<BearPinCluster> = emptyList()
    private var selectedKey: String? = null
    private val reusablePoint = Point()

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(52, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val selectedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    private val innerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val selectedInnerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val countTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 12.5f * density
    }
    private val selectedCountTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 12.5f * density
    }

    fun updateStyle(
        fillColor: Int,
        selectedFillColor: Int,
        textColor: Int,
        selectedTextColor: Int,
        borderColor: Int
    ) {
        fillPaint.color = fillColor
        selectedFillPaint.color = selectedFillColor
        countTextPaint.color = textColor
        innerDotPaint.color = textColor
        selectedCountTextPaint.color = selectedTextColor
        selectedInnerDotPaint.color = selectedTextColor
        borderPaint.color = borderColor
    }

    fun updateClusters(newClusters: List<BearPinCluster>, newSelectedKey: String?) {
        clusters = newClusters
        selectedKey = newSelectedKey
    }

    override fun draw(canvas: Canvas, projection: org.osmdroid.views.Projection) {
        if (clusters.isEmpty()) return

        val bb: BoundingBox = projection.boundingBox
        val padLat = (bb.latNorth - bb.latSouth) * 0.15
        val padLon = abs(bb.lonEast - bb.lonWest) * 0.15
        val minLat = bb.latSouth - padLat
        val maxLat = bb.latNorth + padLat

        var selectedCluster: BearPinCluster? = null

        for (cluster in clusters) {
            if (cluster.latitude < minLat || cluster.latitude > maxLat) continue
            if (bb.lonWest <= bb.lonEast) {
                if (cluster.longitude < bb.lonWest - padLon || cluster.longitude > bb.lonEast + padLon) {
                    continue
                }
            }
            if (cluster.key == selectedKey) {
                selectedCluster = cluster
                continue
            }
            drawSinglePin(canvas, projection, cluster, isSelected = false)
        }

        // Draw selected pin on top
        selectedCluster?.let { drawSinglePin(canvas, projection, it, isSelected = true) }
    }

    private fun drawSinglePin(
        canvas: Canvas,
        projection: org.osmdroid.views.Projection,
        cluster: BearPinCluster,
        isSelected: Boolean
    ) {
        projection.toPixels(GeoPoint(cluster.latitude, cluster.longitude), reusablePoint)
        val x = reusablePoint.x.toFloat()
        val y = reusablePoint.y.toFloat()

        val baseRadius = when {
            cluster.count >= 100 -> 19f * density
            cluster.count > 1 -> 16f * density
            else -> 11.5f * density
        }
        val radius = if (isSelected) baseRadius + 3f * density else baseRadius

        // Subtle drop shadow
        canvas.drawCircle(x, y + 2f * density, radius, shadowPaint)
        // Main simplified circle pin
        canvas.drawCircle(x, y, radius, if (isSelected) selectedFillPaint else fillPaint)
        // Clean light ring border
        canvas.drawCircle(x, y, radius, borderPaint)

        if (cluster.count > 1) {
            val label = if (cluster.count > 99) "99+" else cluster.count.toString()
            val textPaint = if (isSelected) selectedCountTextPaint else countTextPaint
            val textOffset = -(textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(label, x, y + textOffset, textPaint)
        } else {
            // Minimalist crisp center dot for single-bear pin
            canvas.drawCircle(
                x,
                y,
                3.2f * density,
                if (isSelected) selectedInnerDotPaint else innerDotPaint
            )
        }
    }

    override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
        val tapX = e.x
        val tapY = e.y
        val hitRadiusSq = (30f * density) * (30f * density)
        val projection = mapView.projection

        var closestKey: String? = null
        var closestDistSq = hitRadiusSq

        for (cluster in clusters) {
            projection.toPixels(GeoPoint(cluster.latitude, cluster.longitude), reusablePoint)
            val dx = reusablePoint.x - tapX
            val dy = reusablePoint.y - tapY
            val distSq = dx * dx + dy * dy
            if (distSq <= closestDistSq) {
                closestDistSq = distSq
                closestKey = cluster.key
            }
        }

        if (closestKey != null) {
            onClusterSelected(closestKey)
            return true
        }
        if (selectedKey != null) {
            onClusterSelected(null)
            return true
        }
        return false
    }
}

@Composable
private fun PinClusterDetailCard(
    cluster: BearPinCluster,
    onEditBear: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var calloutLimit by remember(cluster.key) { mutableIntStateOf(INITIAL_MAP_LIST_LOAD) }
    val visibleClusterBears = remember(cluster.bears, calloutLimit) {
        if (cluster.bears.size <= calloutLimit) cluster.bears else cluster.bears.subList(0, calloutLimit)
    }
    val remainingClusterCount = (cluster.bears.size - visibleClusterBears.size).coerceAtLeast(0)
    val calloutListState = rememberLazyListState()
    val shouldLoadMoreCluster by remember(remainingClusterCount) {
        derivedStateOf {
            if (remainingClusterCount <= 0) return@derivedStateOf false
            val layoutInfo = calloutListState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMoreCluster, remainingClusterCount) {
        if (shouldLoadMoreCluster && remainingClusterCount > 0) {
            calloutLimit += MAP_LIST_LOAD_STEP
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_pin_callout"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 12.dp)
        ) {
            // Header: place name + bear count + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cluster.displayPlace ?: stringResource(R.string.map_no_place_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (cluster.count == 1) {
                            stringResource(R.string.map_cluster_count_one)
                        } else {
                            stringResource(R.string.map_cluster_count_many, cluster.count)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_pin_callout")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Details for single bear or progressively lazy-loaded list for multiple bears at the same spot
            LazyColumn(
                state = calloutListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = visibleClusterBears,
                    key = { "callout_${it.id}" },
                    contentType = { "callout_bear" }
                ) { bear ->
                    val bristol = BristolChart.infoFor(bear.bristolType)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onEditBear(bear.id) }
                            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(bristol.accentColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            BristolIllustration(
                                bristolType = bear.bristolType,
                                accentColor = bristol.accentColor,
                                modifier = Modifier.size(width = 34.dp, height = 22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${BearDateFormatter.formatDisplayDate(bear.dateTime)} • ${BearDateFormatter.formatDisplayTime(bear.dateTime)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Bristol Type ${bear.bristolType} • ${bristol.shortLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = bristol.accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!bear.notes.isNullOrBlank()) {
                                Text(
                                    text = bear.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onEditBear(bear.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.edit_bear),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                if (remainingClusterCount > 0) {
                    item(key = "callout_load_more", contentType = "load_more") {
                        OutlinedButton(
                            onClick = { calloutLimit += MAP_LIST_LOAD_STEP },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("map_callout_show_more_button")
                        ) {
                            Text(text = stringResource(R.string.map_show_more, remainingClusterCount))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnpinnedBearRow(
    bear: BearEntity,
    onAddPin: () -> Unit
) {
    val bristol = BristolChart.infoFor(bear.bristolType)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAddPin)
            .testTag("unpinned_bear_${bear.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = BearDateFormatter.formatShortDateTime(bear.dateTime),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.label_bristol_type_num, bear.bristolType),
                        style = MaterialTheme.typography.labelSmall,
                        color = bristol.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (!bear.placeName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = bear.placeName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onAddPin,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_pin_button_${bear.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddLocationAlt,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.map_add_pin))
            }
        }
    }
}
