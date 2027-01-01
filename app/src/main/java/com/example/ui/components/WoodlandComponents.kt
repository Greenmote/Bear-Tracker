package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BearEntity
import com.example.domain.BearDateFormatter
import com.example.domain.BristolChart

/**
 * Custom bear paw print drawn cleanly with Compose Canvas so it stays crisp at any scale.
 */
@Composable
fun PawPrintIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Main lower paw pad
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.22f, h * 0.48f),
            size = Size(w * 0.56f, h * 0.42f)
        )
        // Four cute bear toe pads fanned across the top
        rotate(degrees = -22f, pivot = Offset(w * 0.19f, h * 0.37f)) {
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.10f, h * 0.26f),
                size = Size(w * 0.18f, h * 0.23f)
            )
        }
        rotate(degrees = -8f, pivot = Offset(w * 0.39f, h * 0.24f)) {
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.30f, h * 0.12f),
                size = Size(w * 0.19f, h * 0.24f)
            )
        }
        rotate(degrees = 8f, pivot = Offset(w * 0.61f, h * 0.24f)) {
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.51f, h * 0.12f),
                size = Size(w * 0.19f, h * 0.24f)
            )
        }
        rotate(degrees = 22f, pivot = Offset(w * 0.81f, h * 0.37f)) {
            drawOval(
                color = tint,
                topLeft = Offset(w * 0.72f, h * 0.26f),
                size = Size(w * 0.18f, h * 0.23f)
            )
        }
    }
}

/**
 * Playful, tasteful woodland-styled visual shape illustrating each Bristol type (1 through 7).
 */
@Composable
fun BristolIllustration(
    bristolType: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = BristolChart.infoFor(bristolType).accentColor,
    highlightColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val type = bristolType.coerceIn(1, 7)

        when (type) {
            1 -> {
                // Separate hard lumps, like acorns/nuts
                val centers = listOf(
                    Offset(w * 0.25f, h * 0.36f) to w * 0.12f,
                    Offset(w * 0.50f, h * 0.28f) to w * 0.11f,
                    Offset(w * 0.74f, h * 0.38f) to w * 0.12f,
                    Offset(w * 0.35f, h * 0.66f) to w * 0.13f,
                    Offset(w * 0.64f, h * 0.67f) to w * 0.12f
                )
                centers.forEach { (center, r) ->
                    drawCircle(color = accentColor, radius = r, center = center)
                    drawCircle(
                        color = highlightColor.copy(alpha = 0.28f),
                        radius = r * 0.32f,
                        center = Offset(center.x - r * 0.28f, center.y - r * 0.28f)
                    )
                }
            }
            2 -> {
                // Sausage-shaped but lumpy (clustered overlapping rounded segments)
                val lumps = listOf(
                    Offset(w * 0.20f, h * 0.52f) to w * 0.13f,
                    Offset(w * 0.33f, h * 0.44f) to w * 0.15f,
                    Offset(w * 0.48f, h * 0.54f) to w * 0.15f,
                    Offset(w * 0.63f, h * 0.45f) to w * 0.15f,
                    Offset(w * 0.78f, h * 0.53f) to w * 0.13f
                )
                lumps.forEach { (center, r) ->
                    drawCircle(color = accentColor, radius = r, center = center)
                }
                lumps.forEach { (center, r) ->
                    drawCircle(
                        color = highlightColor.copy(alpha = 0.24f),
                        radius = r * 0.3f,
                        center = Offset(center.x - r * 0.22f, center.y - r * 0.3f)
                    )
                }
            }
            3 -> {
                // Sausage with cracks on the surface
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(w * 0.12f, h * 0.34f),
                    size = Size(w * 0.76f, h * 0.32f),
                    cornerRadius = CornerRadius(h * 0.16f, h * 0.16f)
                )
                val crackStroke = Stroke(width = w * 0.028f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val cracks = listOf(
                    Path().apply {
                        moveTo(w * 0.30f, h * 0.36f)
                        lineTo(w * 0.34f, h * 0.48f)
                        lineTo(w * 0.29f, h * 0.58f)
                    },
                    Path().apply {
                        moveTo(w * 0.52f, h * 0.64f)
                        lineTo(w * 0.49f, h * 0.50f)
                        lineTo(w * 0.55f, h * 0.40f)
                    },
                    Path().apply {
                        moveTo(w * 0.70f, h * 0.37f)
                        lineTo(w * 0.68f, h * 0.52f)
                        lineTo(w * 0.73f, h * 0.62f)
                    }
                )
                cracks.forEach { path ->
                    drawPath(path, color = highlightColor.copy(alpha = 0.55f), style = crackStroke)
                }
            }
            4 -> {
                // Smooth, soft curved sausage/snake
                val path = Path().apply {
                    moveTo(w * 0.16f, h * 0.60f)
                    cubicTo(
                        w * 0.32f, h * 0.22f,
                        w * 0.64f, h * 0.78f,
                        w * 0.84f, h * 0.40f
                    )
                }
                drawPath(
                    path = path,
                    color = accentColor,
                    style = Stroke(width = h * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val shine = Path().apply {
                    moveTo(w * 0.22f, h * 0.51f)
                    cubicTo(
                        w * 0.35f, h * 0.25f,
                        w * 0.60f, h * 0.66f,
                        w * 0.78f, h * 0.37f
                    )
                }
                drawPath(
                    path = shine,
                    color = highlightColor.copy(alpha = 0.32f),
                    style = Stroke(width = h * 0.055f, cap = StrokeCap.Round)
                )
            }
            5 -> {
                // Soft blobs with clear-cut edges
                val blobs = listOf(
                    Triple(Offset(w * 0.14f, h * 0.32f), Size(w * 0.28f, h * 0.26f), h * 0.12f),
                    Triple(Offset(w * 0.52f, h * 0.26f), Size(w * 0.32f, h * 0.26f), h * 0.12f),
                    Triple(Offset(w * 0.26f, h * 0.60f), Size(w * 0.26f, h * 0.24f), h * 0.11f),
                    Triple(Offset(w * 0.58f, h * 0.58f), Size(w * 0.28f, h * 0.25f), h * 0.11f)
                )
                blobs.forEach { (topLeft, sz, cr) ->
                    drawRoundRect(
                        color = accentColor,
                        topLeft = topLeft,
                        size = sz,
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
            }
            6 -> {
                // Fluffy pieces with ragged edges, mushy
                val puffs = listOf(
                    Offset(w * 0.25f, h * 0.44f) to w * 0.12f,
                    Offset(w * 0.34f, h * 0.36f) to w * 0.10f,
                    Offset(w * 0.38f, h * 0.52f) to w * 0.11f,
                    Offset(w * 0.55f, h * 0.40f) to w * 0.13f,
                    Offset(w * 0.64f, h * 0.33f) to w * 0.09f,
                    Offset(w * 0.68f, h * 0.48f) to w * 0.11f,
                    Offset(w * 0.48f, h * 0.66f) to w * 0.10f,
                    Offset(w * 0.59f, h * 0.68f) to w * 0.09f,
                    Offset(w * 0.22f, h * 0.65f) to w * 0.07f,
                    Offset(w * 0.78f, h * 0.62f) to w * 0.07f
                )
                puffs.forEach { (center, r) ->
                    drawCircle(color = accentColor.copy(alpha = 0.88f), radius = r, center = center)
                }
            }
            else -> {
                // 7: Watery, no solid pieces, entirely liquid (gentle woodland ripples)
                val wave1 = Path().apply {
                    moveTo(w * 0.12f, h * 0.44f)
                    quadraticTo(w * 0.28f, h * 0.28f, w * 0.44f, h * 0.44f)
                    quadraticTo(w * 0.60f, h * 0.60f, w * 0.76f, h * 0.44f)
                    quadraticTo(w * 0.84f, h * 0.36f, w * 0.90f, h * 0.42f)
                }
                val wave2 = Path().apply {
                    moveTo(w * 0.16f, h * 0.66f)
                    quadraticTo(w * 0.32f, h * 0.52f, w * 0.50f, h * 0.66f)
                    quadraticTo(w * 0.68f, h * 0.80f, w * 0.84f, h * 0.64f)
                }
                drawPath(
                    path = wave1,
                    color = accentColor,
                    style = Stroke(width = h * 0.11f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = wave2,
                    color = accentColor.copy(alpha = 0.65f),
                    style = Stroke(width = h * 0.09f, cap = StrokeCap.Round)
                )
                drawCircle(color = accentColor, radius = w * 0.055f, center = Offset(w * 0.30f, h * 0.22f))
                drawCircle(color = accentColor.copy(alpha = 0.8f), radius = w * 0.045f, center = Offset(w * 0.68f, h * 0.26f))
            }
        }
    }
}

@Composable
fun BearEntryCard(
    bear: BearEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val bristol = BristolChart.infoFor(bear.bristolType)
    val timeLabel = if (showDate) {
        BearDateFormatter.formatShortDateTime(bear.dateTime)
    } else {
        BearDateFormatter.formatDisplayTime(bear.dateTime)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("bear_card_${bear.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Bristol visual badge
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(bristol.accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                BristolIllustration(
                    bristolType = bear.bristolType,
                    accentColor = bristol.accentColor,
                    modifier = Modifier.size(width = 44.dp, height = 28.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.label_bristol_type_num, bear.bristolType),
                    style = MaterialTheme.typography.labelSmall,
                    color = bristol.accentColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = bristol.accentColor.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = bristol.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = bristol.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!bear.placeName.isNullOrBlank() || bear.hasCoordinates) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = bear.placeName?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.map_no_place_name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!bear.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = bear.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 48.dp touch-target edit & delete actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_bear_${bear.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.edit_bear),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_bear_${bear.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete_bear),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun QuietWoodsEmptyCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_quiet_woods_1798763045557)
    } else {
        null
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = R.drawable.img_quiet_woods_1798763045557,
                contentDescription = title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun DeleteBearDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.delete_bear_confirm_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_bear_confirm_body),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_bear")
            ) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_bear")
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
