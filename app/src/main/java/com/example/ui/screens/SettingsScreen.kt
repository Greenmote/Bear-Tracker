package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.export.BearExportService
import com.example.data.export.BearImportService
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedPlaceRole
import com.example.data.location.LocationService
import com.example.data.location.PlaceSearchResult
import com.example.data.preferences.AppColorTheme
import com.example.data.preferences.DarkModePreference
import com.example.ui.BearTrackerViewModel
import com.example.ui.ImportSummary
import com.example.ui.theme.previewColorsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: BearTrackerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allBears by viewModel.allBears.collectAsStateWithLifecycle()
    val themeSettings by viewModel.themeSettings.collectAsStateWithLifecycle()
    val homePlace by viewModel.homePlace.collectAsStateWithLifecycle()
    val workPlace by viewModel.workPlace.collectAsStateWithLifecycle()

    val effectiveDark = when (themeSettings.darkMode) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    var importSummaryDialog by remember { mutableStateOf<ImportSummary?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var editingRole by remember { mutableStateOf<String?>(null) }

    // Save (SAF) Export launchers
    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BearExportService.MIME_XLSX)
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            BearExportService.writeXlsx(allBears, out)
                            true
                        } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    context.getString(if (ok) R.string.export_saved_success else R.string.export_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BearExportService.MIME_CSV)
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            BearExportService.writeCsv(allBears, out)
                            true
                        } ?: false
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    context.getString(if (ok) R.string.export_saved_success else R.string.export_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun handleImportUri(uri: android.net.Uri, preferExcel: Boolean) {
        isImporting = true
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BearImportService.parseStream(stream, preferExcel = preferExcel)
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (parsed == null) {
                isImporting = false
                Toast.makeText(
                    context,
                    context.getString(R.string.import_error),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                val summary = viewModel.importBears(parsed.bears, parsed.skippedRows)
                isImporting = false
                importSummaryDialog = summary
            }
        }
    }

    // Open (SAF) Import launchers — zero storage permissions needed
    val importXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handleImportUri(uri, preferExcel = true)
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handleImportUri(uri, preferExcel = false)
    }

    fun shareExport(isExcel: Boolean) {
        if (allBears.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.export_empty_error), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            val intent = withContext(Dispatchers.IO) {
                try {
                    BearExportService.createShareIntent(context, allBears, isExcel)
                } catch (_: Exception) {
                    null
                }
            }
            if (intent != null) {
                context.startActivity(intent)
            } else {
                Toast.makeText(context, context.getString(R.string.export_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "settings_header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Home & Work Locations Card
            item(key = "home_and_work_card") {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_places_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = stringResource(R.string.settings_places_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        RoleLocationRow(
                            title = stringResource(R.string.label_home),
                            icon = Icons.Filled.Home,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconContainer = MaterialTheme.colorScheme.primaryContainer,
                            place = homePlace,
                            onSetClick = { editingRole = SavedPlaceRole.HOME },
                            onClearClick = { viewModel.clearHomeLocation() },
                            testTagPrefix = "settings_home"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        RoleLocationRow(
                            title = stringResource(R.string.label_work),
                            icon = Icons.Filled.Work,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                            place = workPlace,
                            onSetClick = { editingRole = SavedPlaceRole.WORK },
                            onClearClick = { viewModel.clearWorkLocation() },
                            testTagPrefix = "settings_work"
                        )
                    }
                }
            }

            // Colour Theme & Appearance Card
            item(key = "appearance_and_themes") {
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_appearance_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val modes = listOf(
                            DarkModePreference.SYSTEM to R.string.settings_mode_system,
                            DarkModePreference.LIGHT to R.string.settings_mode_light,
                            DarkModePreference.DARK to R.string.settings_mode_dark
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { index, (mode, labelRes) ->
                                SegmentedButton(
                                    selected = themeSettings.darkMode == mode,
                                    onClick = { viewModel.setDarkMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = modes.size
                                    ),
                                    modifier = Modifier.testTag("dark_mode_${mode.storageKey}")
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val themes = remember {
                            listOf(
                                ThemeOptionMeta(
                                    theme = AppColorTheme.WOODLAND,
                                    nameRes = R.string.theme_woodland_name,
                                    descRes = R.string.theme_woodland_desc
                                ),
                                ThemeOptionMeta(
                                    theme = AppColorTheme.DYNAMIC_WALLPAPER,
                                    nameRes = R.string.theme_wallpaper_name,
                                    descRes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        R.string.theme_wallpaper_desc
                                    } else {
                                        R.string.theme_wallpaper_unavailable
                                    },
                                    isDynamic = true
                                ),
                                ThemeOptionMeta(
                                    theme = AppColorTheme.MOSS_PINE,
                                    nameRes = R.string.theme_moss_name,
                                    descRes = R.string.theme_moss_desc
                                ),
                                ThemeOptionMeta(
                                    theme = AppColorTheme.AUTUMN_MAPLE,
                                    nameRes = R.string.theme_autumn_name,
                                    descRes = R.string.theme_autumn_desc
                                ),
                                ThemeOptionMeta(
                                    theme = AppColorTheme.MISTY_MEADOW,
                                    nameRes = R.string.theme_meadow_name,
                                    descRes = R.string.theme_meadow_desc
                                ),
                                ThemeOptionMeta(
                                    theme = AppColorTheme.HONEY_BIRCH,
                                    nameRes = R.string.theme_honey_name,
                                    descRes = R.string.theme_honey_desc
                                )
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            themes.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { option ->
                                        val isEnabled = !option.isDynamic || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                        ThemeSwatchCard(
                                            option = option,
                                            selected = themeSettings.colorTheme == option.theme,
                                            darkPreview = effectiveDark,
                                            enabled = isEnabled,
                                            onClick = { viewModel.setColorTheme(option.theme) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export Card
            item(key = "settings_export_card") {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.export_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val hasData = allBears.isNotEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { shareExport(isExcel = true) },
                                enabled = hasData,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_share_excel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.export_share_excel))
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (!hasData) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.export_empty_error),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        saveXlsxLauncher.launch(BearExportService.suggestedXlsxFileName())
                                    }
                                },
                                enabled = hasData,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_save_excel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.export_save_excel))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { shareExport(isExcel = false) },
                                enabled = hasData,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_share_csv_button")
                            ) {
                                Text(text = stringResource(R.string.export_share_csv))
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!hasData) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.export_empty_error),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        saveCsvLauncher.launch(BearExportService.suggestedCsvFileName())
                                    }
                                },
                                enabled = hasData,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_save_csv_button")
                            ) {
                                Text(text = stringResource(R.string.export_save_csv))
                            }
                        }
                    }
                }
            }

            // Import Card
            item(key = "settings_import_card") {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.FileUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.import_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = stringResource(R.string.import_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    importXlsxLauncher.launch(
                                        arrayOf(
                                            BearExportService.MIME_XLSX,
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                },
                                enabled = !isImporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_excel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.import_excel_button))
                            }

                            OutlinedButton(
                                onClick = {
                                    importCsvLauncher.launch(
                                        arrayOf(
                                            BearExportService.MIME_CSV,
                                            "text/comma-separated-values",
                                            "application/csv",
                                            "text/plain",
                                            "*/*"
                                        )
                                    )
                                },
                                enabled = !isImporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_csv_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.import_csv_button))
                            }
                        }
                    }
                }
            }
        }
    }

    // Set Home or Work Location Picker Dialog
    editingRole?.let { role ->
        val isHome = role == SavedPlaceRole.HOME
        RoleLocationPickerDialog(
            title = stringResource(
                if (isHome) R.string.dialog_set_home_title else R.string.dialog_set_work_title
            ),
            initialAddress = (if (isHome) homePlace?.address else workPlace?.address).orEmpty(),
            onPicked = { address, lat, lon ->
                if (isHome) {
                    viewModel.setHomeLocation(address, lat, lon)
                    Toast.makeText(context, context.getString(R.string.toast_home_saved), Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.setWorkLocation(address, lat, lon)
                    Toast.makeText(context, context.getString(R.string.toast_work_saved), Toast.LENGTH_SHORT).show()
                }
                editingRole = null
            },
            onDismiss = { editingRole = null }
        )
    }

    importSummaryDialog?.let { summary ->
        val mainLine = when (summary.importedCount) {
            0 -> stringResource(R.string.import_result_none)
            1 -> stringResource(R.string.import_result_added_one)
            else -> stringResource(R.string.import_result_added, summary.importedCount)
        }
        val details = buildList {
            add(mainLine)
            if (summary.duplicateCount > 0) {
                add(stringResource(R.string.import_result_duplicates, summary.duplicateCount))
            }
            if (summary.skippedInvalidCount > 0) {
                add(stringResource(R.string.import_result_invalid, summary.skippedInvalidCount))
            }
        }.joinToString("\n")

        AlertDialog(
            onDismissRequest = { importSummaryDialog = null },
            title = { Text(stringResource(R.string.import_result_title)) },
            text = { Text(details) },
            confirmButton = {
                TextButton(
                    onClick = { importSummaryDialog = null },
                    modifier = Modifier.testTag("import_result_done_button")
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }
}

@Composable
private fun RoleLocationRow(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    place: SavedPlaceEntity?,
    onSetClick: () -> Unit,
    onClearClick: () -> Unit,
    testTagPrefix: String
) {
    val subtitle = when {
        place == null -> stringResource(R.string.label_location_not_set)
        !place.address.isNullOrBlank() -> place.address
        place.hasCoordinates -> stringResource(R.string.label_pinned_coords, place.latitude!!, place.longitude!!)
        else -> title
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (place != null) {
            IconButton(
                onClick = onClearClick,
                modifier = Modifier.testTag("${testTagPrefix}_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_clear_location),
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        FilledTonalButton(
            onClick = onSetClick,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("${testTagPrefix}_set_button")
        ) {
            Text(
                text = stringResource(
                    if (place == null) R.string.action_set_location else R.string.action_change_location
                )
            )
        }
    }
}

@Composable
private fun RoleLocationPickerDialog(
    title: String,
    initialAddress: String,
    onPicked: (address: String?, latitude: Double?, longitude: Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var query by remember { mutableStateOf(initialAddress) }
    var isLocating by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showLocationRationale by remember { mutableStateOf(false) }

    fun fetchGps() {
        isLocating = true
        feedback = null
        scope.launch {
            val resolved = LocationService.captureCurrentLocation(context)
            isLocating = false
            if (resolved != null) {
                onPicked(resolved.placeName, resolved.latitude, resolved.longitude)
            } else {
                feedback = context.getString(R.string.location_unavailable)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGps()
        } else {
            feedback = context.getString(R.string.location_denied_fallback)
        }
    }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_cancel)
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (LocationService.hasLocationPermission(context)) {
                                fetchGps()
                            } else {
                                showLocationRationale = true
                            }
                        },
                        enabled = !isLocating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("role_picker_use_gps_button")
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.action_locating))
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.action_use_my_location))
                        }
                    }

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
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_cancel),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("role_picker_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!feedback.isNullOrBlank()) {
                            item(key = "role_feedback") {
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

                        items(
                            items = results,
                            key = { "role_res_${it.title}_${it.latitude}_${it.longitude}" }
                        ) { item ->
                            val fullAddress = listOf(item.title, item.subtitle)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPicked(fullAddress, item.latitude, item.longitude)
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
                    }
                }
            }
        }
    }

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
                    }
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
}

private data class ThemeOptionMeta(
    val theme: AppColorTheme,
    val nameRes: Int,
    val descRes: Int,
    val isDynamic: Boolean = false
)

@Composable
private fun ThemeSwatchCard(
    option: ThemeOptionMeta,
    selected: Boolean,
    darkPreview: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = previewColorsFor(option.theme, darkPreview)
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("theme_option_${option.theme.storageKey}"),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preview.primary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (option.isDynamic) {
                            Icon(
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = (-6).dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preview.secondary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = (-12).dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preview.surface)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }

                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column {
                Text(
                    text = stringResource(option.nameRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(option.descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
