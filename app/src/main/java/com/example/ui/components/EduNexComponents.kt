package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseDanger
import java.text.NumberFormat
import java.util.Locale

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class BadgeTone { SUCCESS, WARNING, DANGER, INFO }

@Composable
fun StatusPillBadge(
    label: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    val color = when (tone) {
        BadgeTone.SUCCESS -> EmeraldSuccess
        BadgeTone.WARNING -> AmberWarning
        BadgeTone.DANGER -> RoseDanger
        BadgeTone.INFO -> MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_school),
                contentDescription = title,
                modifier = Modifier
                    .height(140.dp)
                    .fillMaxWidth(0.65f)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}

fun verificationBadgeLabel(status: com.example.data.model.VerificationStatus, strings: com.example.localization.AppStrings): String =
    when (status) {
        com.example.data.model.VerificationStatus.APPROVED -> strings.verificationApprovedBadge
        com.example.data.model.VerificationStatus.UNDER_REVIEW -> strings.verificationUnderReviewBadge
        com.example.data.model.VerificationStatus.MORE_INFO_REQUIRED -> strings.verificationMoreInfoBadge
        com.example.data.model.VerificationStatus.REJECTED -> strings.verificationRejectedBadge
        com.example.data.model.VerificationStatus.SUSPENDED -> strings.verificationSuspendedBadge
        com.example.data.model.VerificationStatus.PENDING -> strings.verificationPendingBadge
    }

fun verificationBadgeTone(status: com.example.data.model.VerificationStatus): BadgeTone =
    when (status) {
        com.example.data.model.VerificationStatus.APPROVED -> BadgeTone.SUCCESS
        com.example.data.model.VerificationStatus.PENDING,
        com.example.data.model.VerificationStatus.UNDER_REVIEW,
        com.example.data.model.VerificationStatus.MORE_INFO_REQUIRED -> BadgeTone.WARNING
        com.example.data.model.VerificationStatus.REJECTED,
        com.example.data.model.VerificationStatus.SUSPENDED -> BadgeTone.DANGER
    }

data class ChartSeriesPoint(
    val label: String,
    val value: Float,
    val color: Color
)

@Composable
fun SaaSBarChartCard(
    title: String,
    points: List<ChartSeriesPoint>,
    emptyLabel: String,
    modifier: Modifier = Modifier,
    valueFormatter: (Float) -> String = { it.toInt().toString() }
) {
    val maxVal = points.maxOfOrNull { it.value } ?: 0f
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (points.isEmpty() || maxVal <= 0f) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val count = points.size
                    val slotWidth = size.width / count.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.56f).coerceAtMost(48.dp.toPx())
                    val usableHeight = size.height - 8.dp.toPx()
                    points.forEachIndexed { index, pt ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = androidx.compose.ui.geometry.Offset(left, 4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(barWidth, usableHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        val barH = ((pt.value / maxVal).coerceIn(0f, 1f)) * usableHeight
                        if (barH > 0f) {
                            drawRoundRect(
                                color = pt.color,
                                topLeft = androidx.compose.ui.geometry.Offset(left, usableHeight - barH + 4.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(barWidth, barH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx())
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    points.forEach { pt ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = valueFormatter(pt.value),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SaaSDonutChartCard(
    title: String,
    slices: List<ChartSeriesPoint>,
    centerLabel: String,
    emptyLabel: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (slices.isEmpty() || total <= 0f) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(110.dp)) {
                            val stroke = 20.dp.toPx()
                            var startAngle = -90f
                            slices.forEach { slice ->
                                val sweep = (slice.value / total) * 360f
                                if (sweep > 0f) {
                                    drawArc(
                                        color = slice.color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = stroke,
                                            cap = androidx.compose.ui.graphics.StrokeCap.Butt
                                        )
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        slices.forEach { slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(slice.color)
                                    )
                                    Text(
                                        text = slice.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = slice.value.toInt().toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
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
fun SaaSTrendLineChartCard(
    title: String,
    points: List<ChartSeriesPoint>,
    lineColor: Color,
    emptyLabel: String,
    modifier: Modifier = Modifier,
    valueFormatter: (Float) -> String = { it.toInt().toString() }
) {
    val maxVal = points.maxOfOrNull { it.value } ?: 0f
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (points.isEmpty()) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    val safeMax = maxVal.coerceAtLeast(1f)
                    val padY = 12.dp.toPx()
                    val padX = 14.dp.toPx()
                    val chartH = (size.height - padY * 2).coerceAtLeast(10f)
                    val chartW = (size.width - padX * 2).coerceAtLeast(10f)

                    drawLine(
                        color = gridColor,
                        start = androidx.compose.ui.geometry.Offset(padX, padY + chartH),
                        end = androidx.compose.ui.geometry.Offset(padX + chartW, padY + chartH),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = gridColor,
                        start = androidx.compose.ui.geometry.Offset(padX, padY + chartH / 2f),
                        end = androidx.compose.ui.geometry.Offset(padX + chartW, padY + chartH / 2f),
                        strokeWidth = 1.dp.toPx()
                    )

                    val stepX = if (points.size <= 1) 0f else chartW / (points.size - 1)
                    val offsets = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) padX + chartW / 2f else padX + idx * stepX
                        val y = padY + chartH - ((pt.value / safeMax).coerceIn(0f, 1f) * chartH)
                        androidx.compose.ui.geometry.Offset(x, y)
                    }
                    if (offsets.size >= 2) {
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(offsets.first().x, offsets.first().y)
                            offsets.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 3.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        )
                    }
                    offsets.forEach { off ->
                        drawCircle(color = lineColor, radius = 5.dp.toPx(), center = off)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(valueFormatter(pt.value), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaginationBar(
    currentPage: Int,
    totalItems: Int,
    pageSize: Int,
    onPageChange: (Int) -> Unit,
    isHindi: Boolean,
    modifier: Modifier = Modifier
) {
    if (totalItems <= pageSize) return
    val totalPages = ((totalItems - 1) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            enabled = safePage > 0,
            onClick = { onPageChange((safePage - 1).coerceAtLeast(0)) }
        ) {
            Text(if (isHindi) "पिछला" else "Previous")
        }
        Text(
            text = if (isHindi) "पृष्ठ ${safePage + 1} / $totalPages ($totalItems)" else "Page ${safePage + 1} of $totalPages ($totalItems)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            enabled = safePage < totalPages - 1,
            onClick = { onPageChange((safePage + 1).coerceAtMost(totalPages - 1)) }
        ) {
            Text(if (isHindi) "अगला" else "Next")
        }
    }
}

@Composable
fun ComingSoonModuleCard(
    moduleTitle: String,
    comingSoonTitle: String,
    comingSoonDesc: String,
    icon: ImageVector,
    backLabel: String,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = moduleTitle,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            StatusPillBadge(label = "COMING SOON", tone = BadgeTone.INFO)
            Text(
                text = moduleTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = comingSoonTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = comingSoonDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onBackToDashboard) {
                Text(backLabel)
            }
        }
    }
}

