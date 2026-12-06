package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AssetCondition
import com.example.data.MaintenanceCategory
import com.example.data.PmFrequency
import com.example.data.WorkOrderPriority
import com.example.data.WorkOrderStatus
import com.example.i18n.AppStrings
import com.example.i18n.LocalStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

fun MaintenanceCategory.icon(): ImageVector = when (this) {
    MaintenanceCategory.REFRIGERATION -> Icons.Filled.Kitchen
    MaintenanceCategory.HVAC -> Icons.Filled.AcUnit
    MaintenanceCategory.ELECTRICAL -> Icons.Filled.Bolt
    MaintenanceCategory.IT_SYSTEMS -> Icons.Filled.Router
    MaintenanceCategory.RACKING_DOORS -> Icons.Filled.Warehouse
    MaintenanceCategory.PLUMBING -> Icons.Filled.WaterDrop
    MaintenanceCategory.FIRE_SAFETY -> Icons.Filled.LocalFireDepartment
    MaintenanceCategory.GENERAL -> Icons.Filled.Build
}

fun MaintenanceCategory.label(strings: AppStrings): String = when (this) {
    MaintenanceCategory.REFRIGERATION -> strings.catRefrigeration
    MaintenanceCategory.HVAC -> strings.catHvac
    MaintenanceCategory.ELECTRICAL -> strings.catElectrical
    MaintenanceCategory.IT_SYSTEMS -> strings.catItSystems
    MaintenanceCategory.RACKING_DOORS -> strings.catRackingDoors
    MaintenanceCategory.PLUMBING -> strings.catPlumbing
    MaintenanceCategory.FIRE_SAFETY -> strings.catFireSafety
    MaintenanceCategory.GENERAL -> strings.catGeneral
}

fun WorkOrderPriority.label(strings: AppStrings): String = when (this) {
    WorkOrderPriority.EMERGENCY -> strings.prioEmergency
    WorkOrderPriority.HIGH -> strings.prioHigh
    WorkOrderPriority.MEDIUM -> strings.prioMedium
    WorkOrderPriority.LOW -> strings.prioLow
}

fun WorkOrderStatus.label(strings: AppStrings): String = when (this) {
    WorkOrderStatus.OPEN -> strings.statusOpen
    WorkOrderStatus.IN_PROGRESS -> strings.statusInProgress
    WorkOrderStatus.RESOLVED -> strings.statusResolved
    WorkOrderStatus.CLOSED -> strings.statusClosed
}

fun PmFrequency.label(strings: AppStrings): String = when (this) {
    PmFrequency.DAILY -> strings.freqDaily
    PmFrequency.WEEKLY -> strings.freqWeekly
    PmFrequency.MONTHLY -> strings.freqMonthly
    PmFrequency.QUARTERLY -> strings.freqQuarterly
}

fun AssetCondition.label(strings: AppStrings): String = when (this) {
    AssetCondition.OPERATIONAL -> strings.condOperational
    AssetCondition.NEEDS_SERVICE -> strings.condNeedsService
    AssetCondition.OUT_OF_ORDER -> strings.condOutOfOrder
}

@Composable
fun priorityColors(priority: WorkOrderPriority): Pair<Color, Color> {
    val sc = LocalStatusColors.current
    return when (priority) {
        WorkOrderPriority.EMERGENCY -> sc.emergencyContainer to sc.emergency
        WorkOrderPriority.HIGH -> sc.warningContainer to sc.warning
        WorkOrderPriority.MEDIUM -> sc.inProgressContainer to sc.inProgress
        WorkOrderPriority.LOW -> sc.neutralContainer to sc.neutral
    }
}

@Composable
fun statusColors(status: WorkOrderStatus): Pair<Color, Color> {
    val sc = LocalStatusColors.current
    return when (status) {
        WorkOrderStatus.OPEN -> sc.warningContainer to sc.warning
        WorkOrderStatus.IN_PROGRESS -> sc.inProgressContainer to sc.inProgress
        WorkOrderStatus.RESOLVED -> sc.operationalContainer to sc.operational
        WorkOrderStatus.CLOSED -> sc.neutralContainer to sc.neutral
    }
}

@Composable
fun conditionColors(condition: AssetCondition): Pair<Color, Color> {
    val sc = LocalStatusColors.current
    return when (condition) {
        AssetCondition.OPERATIONAL -> sc.operationalContainer to sc.operational
        AssetCondition.NEEDS_SERVICE -> sc.warningContainer to sc.warning
        AssetCondition.OUT_OF_ORDER -> sc.emergencyContainer to sc.emergency
    }
}

fun formatRelativeDue(nextDueEpochMs: Long, strings: AppStrings): Pair<String, Boolean> {
    val diffMs = nextDueEpochMs - System.currentTimeMillis()
    val dayMs = 24L * 60L * 60L * 1000L
    return when {
        diffMs < 0L -> strings.dueOverdue to true
        diffMs < dayMs -> strings.dueToday to false
        else -> {
            val days = ceil(diffMs.toDouble() / dayMs.toDouble()).toInt().coerceAtLeast(1)
            String.format(Locale.US, strings.dueInDays, days) to false
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
    return formatter.format(date)
}

@Composable
fun LanguageToggleChip(
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val strings = LocalStrings.current
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.22f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = strings.toggleLanguageLabel,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = strings.toggleLanguageLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    monospace: Boolean = false
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = if (monospace) {
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CategoryIconBadge(
    category: MaintenanceCategory,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = category.icon(),
            contentDescription = category.label(LocalStrings.current),
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    accentContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

@Composable
fun LoadingStateBox(
    message: String = LocalStrings.current.loadingData,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = strings.errorLoadingData,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = strings.errorLoadingData,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}
