package com.example.ui.screens

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.SavedPlaceEntity
import com.example.data.location.LocationService
import com.example.data.location.PlaceSearchResult
import com.example.domain.BearDateFormatter
import com.example.domain.BristolChart
import com.example.domain.LocalDay
import com.example.ui.BearTrackerViewModel
import com.example.ui.RecentPlace
import com.example.ui.components.BristolIllustration
import com.example.ui.components.PawPrintIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogBearScreen(
    viewModel: BearTrackerViewModel,
    editBearId: Long?,
    initialPackedDay: Int?,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEditing = editBearId != null && editBearId > 0L

    val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
    val recentPlaces by viewModel.recentPlaces.collectAsStateWithLifecycle()

    var isLoaded by remember(editBearId) { mutableStateOf(!isEditing) }
    var existingCreatedAt by remember(editBearId) { mutableStateOf<Long?>(null) }

    val defaultMillis = remember(initialPackedDay) {
        if (initialPackedDay != null && initialPackedDay > 0) {
            val day = LocalDay.fromPackedInt(initialPackedDay)
            val now = Calendar.getInstance()
            BearDateFormatter.combineDateAndTime(
                year = day.year,
                month = day.month,
                dayOfMonth = day.dayOfMonth,
                hour = now.get(Calendar.HOUR_OF_DAY),
                minute = now.get(Calendar.MINUTE)
            )
        } else {
            System.currentTimeMillis()
        }
    }

    var dateTimeMillis by remember(editBearId) { mutableLongStateOf(defaultMillis) }
    var bristolType by remember(editBearId) { mutableIntStateOf(4) }
    var placeName by remember(editBearId) { mutableStateOf("") }
    var latitude by remember(editBearId) { mutableStateOf<Double?>(null) }
    var longitude by remember(editBearId) { mutableStateOf<Double?>(null) }
    var notes by remember(editBearId) { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var locationFeedback by remember { mutableStateOf<String?>(null) }
    var showPlaceSearchDialog by remember { mutableStateOf(false) }

    LaunchedEffect(editBearId) {
        if (isEditing && editBearId != null) {
            val existing = viewModel.getBearById(editBearId)
            if (existing != null) {
                dateTimeMillis = existing.dateTime
                bristolType = existing.bristolType
                placeName = existing.placeName.orEmpty()
                latitude = existing.latitude
                longitude = existing.longitude
                notes = existing.notes.orEmpty()
                existingCreatedAt = existing.createdAt
            }
            isLoaded = true
        }
    }

    // Find whether the current named location is already saved with the same name & coordinates
    val matchingSavedPlace = remember(placeName, latitude, longitude, savedPlaces) {
        val trimmed = placeName.trim()
        if (trimmed.isEmpty()) return@remember null
        savedPlaces.firstOrNull { saved ->
            val nameMatch = saved.name.equals(trimmed, ignoreCase = true)
            val coordsMatch = if (latitude == null && longitude == null) {
                saved.latitude == null && saved.longitude == null
            } else if (saved.latitude != null && saved.longitude != null && latitude != null && longitude != null) {
                abs(saved.latitude - latitude!!) < 0.0002 && abs(saved.longitude - longitude!!) < 0.0002
            } else {
                false
            }
            nameMatch && coordsMatch
        }
    }

    fun fetchCurrentLocation() {
        isLocating = true
        locationFeedback = null
        scope.launch {
            val resolved = LocationService.captureCurrentLocation(context)
            isLocating = false
            if (resolved != null) {
                latitude = resolved.latitude
                longitude = resolved.longitude
                if (!resolved.placeName.isNullOrBlank()) {
                    placeName = resolved.placeName
                }
            } else {
                locationFeedback = context.getString(R.string.location_unavailable)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentLocation()
        } else {
            locationFeedback = context.getString(R.string.location_denied_fallback)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.log_screen_title_edit
                            else R.string.log_screen_title_new
                        ),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("log_bear_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (isLoaded) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveBear(
                                    existingId = editBearId,
                                    dateTime = dateTimeMillis,
                                    bristolType = bristolType,
                                    placeName = placeName,
                                    latitude = latitude,
                                    longitude = longitude,
                                    notes = notes,
                                    existingCreatedAt = existingCreatedAt,
                                    onSaved = onNavigateBack
                                )
                            },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_bear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isEditing) R.string.action_update else R.string.action_save
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val bristolInfo = BristolChart.infoFor(bristolType)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Date & Time row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("pick_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = stringResource(R.string.label_date),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = BearDateFormatter.formatDisplayDate(dateTimeMillis),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("pick_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = stringResource(R.string.label_time),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = BearDateFormatter.formatDisplayTime(dateTimeMillis),
                            maxLines = 1
                        )
                    }
                }

                // 2. Compact Bristol stool chart slider card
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
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_bristol_chart),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = bristolInfo.accentColor.copy(alpha = 0.18f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = stringResource(R.string.label_bristol_type_num, bristolType),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = bristolInfo.accentColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 96.dp, height = 62.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(bristolInfo.accentColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                BristolIllustration(
                                    bristolType = bristolType,
                                    accentColor = bristolInfo.accentColor,
                                    modifier = Modifier.size(width = 78.dp, height = 48.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bristolInfo.shortLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = bristolInfo.accentColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = bristolInfo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Slider(
                            value = bristolType.toFloat(),
                            onValueChange = { raw ->
                                bristolType = raw.roundToInt().coerceIn(1, 7)
                            },
                            valueRange = 1f..7f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = bristolInfo.accentColor,
                                activeTrackColor = bristolInfo.accentColor,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bristol_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            (1..7).forEach { num ->
                                val selected = num == bristolType
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) bristolInfo.accentColor
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable { bristolType = num }
                                        .testTag("bristol_step_$num"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = num.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Location (optional) section with GPS, Search Dialog, Saved & Recent quick picks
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.label_location_optional),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (placeName.isNotBlank()) {
                                val savedMatch = matchingSavedPlace
                                if (savedMatch != null && savedMatch.isSystemRole) {
                                    // Home & Work cannot be unsaved from the Add/Edit Bear screen
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("protected_role_location_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (savedMatch.isHome) Icons.Filled.Home else Icons.Filled.Work,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = savedMatch.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                } else if (savedMatch != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.deleteSavedPlace(savedMatch)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.toast_location_unsaved, savedMatch.name),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("save_location_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bookmark,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.label_location_saved))
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            val nameToSave = placeName.trim()
                                            viewModel.saveNamedPlace(nameToSave, latitude, longitude)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.toast_location_saved, nameToSave),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("save_location_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.action_save_location))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (LocationService.hasLocationPermission(context)) {
                                        fetchCurrentLocation()
                                    } else {
                                        showLocationRationale = true
                                    }
                                },
                                enabled = !isLocating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("use_my_location_button")
                            ) {
                                if (isLocating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_locating),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_use_my_location),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showPlaceSearchDialog = true },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("toggle_search_place_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.action_search_place))
                            }
                        }

                        // Quick-pick chips for Saved & Recent locations
                        if (savedPlaces.isNotEmpty() || recentPlaces.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = savedPlaces,
                                    key = { "saved_chip_${it.id}" }
                                ) { saved ->
                                    AssistChip(
                                        onClick = {
                                            placeName = saved.name
                                            latitude = saved.latitude
                                            longitude = saved.longitude
                                            locationFeedback = null
                                        },
                                        label = {
                                            Text(
                                                text = saved.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            val chipIcon = when {
                                                saved.isHome -> Icons.Filled.Home
                                                saved.isWork -> Icons.Filled.Work
                                                else -> Icons.Filled.Bookmark
                                            }
                                            Icon(
                                                imageVector = chipIcon,
                                                contentDescription = null,
                                                tint = if (saved.isWork) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.testTag("saved_place_chip_${saved.id}")
                                    )
                                }
                                items(
                                    items = recentPlaces,
                                    key = { "recent_chip_${it.name}" }
                                ) { recent ->
                                    AssistChip(
                                        onClick = {
                                            placeName = recent.name
                                            latitude = recent.latitude
                                            longitude = recent.longitude
                                            locationFeedback = null
                                        },
                                        label = {
                                            Text(
                                                text = recent.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("recent_place_chip_${recent.name}")
                                    )
                                }
                            }
                        }

                        if (!locationFeedback.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = locationFeedback!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = placeName,
                            onValueChange = { placeName = it },
                            label = { Text(stringResource(R.string.label_place_name)) },
                            placeholder = { Text(stringResource(R.string.hint_place_name)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                if (placeName.isNotBlank()) {
                                    IconButton(onClick = { placeName = "" }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_cancel),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("place_name_input")
                        )

                        if (latitude != null && longitude != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        PawPrintIcon(
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.label_pinned_coords,
                                                latitude!!,
                                                longitude!!
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            latitude = null
                                            longitude = null
                                        },
                                        modifier = Modifier.testTag("clear_pin_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.action_clear_pin),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Optional Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.label_notes_optional)) },
                    placeholder = { Text(stringResource(R.string.hint_notes)) },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_input")
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    // Dedicated Place Search Dialog — search input at top, results clearly visible right beneath it!
    if (showPlaceSearchDialog) {
        PlaceSearchDialog(
            initialQuery = placeName,
            savedPlaces = savedPlaces,
            recentPlaces = recentPlaces,
            onSelectPlace = { name, lat, lon ->
                placeName = name
                latitude = lat
                longitude = lon
                locationFeedback = null
                showPlaceSearchDialog = false
            },
            onDeleteSavedPlace = { saved ->
                viewModel.deleteSavedPlace(saved)
            },
            onDismiss = { showPlaceSearchDialog = false }
        )
    }

    // Location permission rationale dialog
    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            title = { Text(stringResource(R.string.location_rationale_title)) },
            text = { Text(stringResource(R.string.location_rationale_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.testTag("allow_location_rationale_button")
                ) {
                    Text(stringResource(R.string.location_rationale_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationRationale = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Date picker dialog
    if (showDatePicker) {
        val localCal = remember(dateTimeMillis) {
            Calendar.getInstance().apply { timeInMillis = dateTimeMillis }
        }
        val initialUtcMillis = remember(dateTimeMillis) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(
                    localCal.get(Calendar.YEAR),
                    localCal.get(Calendar.MONTH),
                    localCal.get(Calendar.DAY_OF_MONTH)
                )
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedUtc = datePickerState.selectedDateMillis
                        if (selectedUtc != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = selectedUtc
                            }
                            dateTimeMillis = BearDateFormatter.combineDateAndTime(
                                year = utcCal.get(Calendar.YEAR),
                                month = utcCal.get(Calendar.MONTH),
                                dayOfMonth = utcCal.get(Calendar.DAY_OF_MONTH),
                                hour = BearDateFormatter.hourOfDay(dateTimeMillis),
                                minute = BearDateFormatter.minuteOfHour(dateTimeMillis)
                            )
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_date_button")
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time picker dialog
    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = BearDateFormatter.hourOfDay(dateTimeMillis),
            initialMinute = BearDateFormatter.minuteOfHour(dateTimeMillis)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.label_time)) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val day = LocalDay.fromTimestamp(dateTimeMillis)
                        dateTimeMillis = BearDateFormatter.combineDateAndTime(
                            year = day.year,
                            month = day.month,
                            dayOfMonth = day.dayOfMonth,
                            hour = timePickerState.hour,
                            minute = timePickerState.minute
                        )
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("confirm_time_button")
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PlaceSearchDialog(
    initialQuery: String,
    savedPlaces: List<SavedPlaceEntity>,
    recentPlaces: List<RecentPlace>,
    onSelectPlace: (name: String, latitude: Double?, longitude: Double?) -> Unit,
    onDeleteSavedPlace: (SavedPlaceEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    suspend fun performSearch(text: String) {
        val trimmed = text.trim()
        if (trimmed.length < 2) {
            results = emptyList()
            feedback = null
            isSearching = false
            return
        }
        isSearching = true
        feedback = null
        val outcome = LocationService.searchPlaces(context, trimmed)
        isSearching = false
        outcome.onSuccess { list ->
            results = list
            if (list.isEmpty()) {
                feedback = context.getString(R.string.search_no_results)
            }
        }.onFailure {
            results = emptyList()
            feedback = context.getString(R.string.search_error)
        }
    }

    // Automatic debounced search as the user types
    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            results = emptyList()
            feedback = null
            isSearching = false
            return@LaunchedEffect
        }
        delay(450L)
        performSearch(trimmed)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .heightIn(max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.search_dialog_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_search_dialog_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_cancel)
                            )
                        }
                    }

                    // Search field right at the top so results below are always unobstructed
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.hint_search_place)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                scope.launch { performSearch(query) }
                            }
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.action_cancel),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            scope.launch { performSearch(query) }
                                        },
                                        modifier = Modifier.testTag("execute_place_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = stringResource(R.string.action_search_place)
                                        )
                                    }
                                }
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("place_search_input")
                    )

                    // Scrollable results + Saved / Recent locations immediately visible
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!feedback.isNullOrBlank()) {
                            item(key = "search_feedback") {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = feedback!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        if (results.isNotEmpty()) {
                            items(
                                items = results,
                                key = { "res_${it.title}_${it.latitude}_${it.longitude}" }
                            ) { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectPlace(item.title, item.latitude, item.longitude)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (query.trim().length < 2) {
                            if (savedPlaces.isNotEmpty()) {
                                item(key = "dialog_saved_header") {
                                    Text(
                                        text = stringResource(R.string.label_saved_locations),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                    )
                                }
                                items(
                                    items = savedPlaces,
                                    key = { "dialog_saved_${it.id}" }
                                ) { saved ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectPlace(saved.name, saved.latitude, saved.longitude)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val rowIcon = when {
                                                saved.isHome -> Icons.Filled.Home
                                                saved.isWork -> Icons.Filled.Work
                                                else -> Icons.Filled.Bookmark
                                            }
                                            Icon(
                                                imageVector = rowIcon,
                                                contentDescription = null,
                                                tint = if (saved.isWork) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = saved.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val secondaryText = saved.address?.takeIf { it.isNotBlank() }
                                                    ?: if (saved.hasCoordinates) {
                                                        stringResource(
                                                            R.string.label_pinned_coords,
                                                            saved.latitude!!,
                                                            saved.longitude!!
                                                        )
                                                    } else null
                                                if (secondaryText != null) {
                                                    Text(
                                                        text = secondaryText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (!saved.isSystemRole) {
                                                IconButton(
                                                    onClick = { onDeleteSavedPlace(saved) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Delete,
                                                        contentDescription = stringResource(R.string.action_remove_saved_location),
                                                        tint = MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (recentPlaces.isNotEmpty()) {
                                item(key = "dialog_recent_header") {
                                    Text(
                                        text = stringResource(R.string.label_recent_locations),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                items(
                                    items = recentPlaces,
                                    key = { "dialog_recent_${it.name}" }
                                ) { recent ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectPlace(recent.name, recent.latitude, recent.longitude)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = recent.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (recent.latitude != null && recent.longitude != null) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.label_pinned_coords,
                                                            recent.latitude,
                                                            recent.longitude
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (savedPlaces.isEmpty() && recentPlaces.isEmpty()) {
                                item(key = "dialog_prompt") {
                                    Text(
                                        text = stringResource(R.string.search_dialog_prompt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
