package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccommodationEntity
import com.example.ui.theme.LocalSejouraColors
import com.example.ui.theme.Violet500

@Composable
fun SejouraCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalSejouraColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun KpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalSejouraColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.textSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BookingStatusBadge(status: String, isOverdue: Boolean = false) {
    val ext = LocalSejouraColors.current
    val (label, fg, bg) = when {
        isOverdue -> Triple("En retard", ext.danger, ext.dangerContainer)
        status == "checked_in" -> Triple("En séjour", ext.success, ext.successContainer)
        status == "confirmed" -> Triple("Confirmée", ext.info, ext.infoContainer)
        status == "checked_out" -> Triple("Terminée", ext.textMuted, MaterialTheme.colorScheme.surfaceVariant)
        status == "cancelled" -> Triple("Annulée", ext.danger, ext.dangerContainer)
        status == "no_show" -> Triple("No-show", ext.warning, ext.warningContainer)
        else -> Triple(status, ext.textMuted, MaterialTheme.colorScheme.surfaceVariant)
    }
    StatusPill(label, fg, bg)
}

@Composable
fun PaymentStatusBadge(status: String) {
    val ext = LocalSejouraColors.current
    val (label, fg, bg) = when (status) {
        "paid" -> Triple("Payé", ext.success, ext.successContainer)
        "partial" -> Triple("Partiel", ext.warning, ext.warningContainer)
        else -> Triple("Impayé", ext.danger, ext.dangerContainer)
    }
    StatusPill(label, fg, bg)
}

@Composable
fun RoomStatusBadge(status: String) {
    val ext = LocalSejouraColors.current
    val (label, fg, bg) = when (status) {
        "available" -> Triple("Libre", ext.success, ext.successContainer)
        "occupied" -> Triple("Occupée", ext.danger, ext.dangerContainer)
        "cleaning" -> Triple("Ménage", ext.warning, ext.warningContainer)
        "maintenance" -> Triple("Maintenance", Violet500, Violet500.copy(alpha = 0.14f))
        "alert" -> Triple("Alerte", ext.danger, ext.dangerContainer)
        else -> Triple(status, ext.textMuted, MaterialTheme.colorScheme.surfaceVariant)
    }
    StatusPill(label, fg, bg)
}

@Composable
fun ClientScorePill(tier: String, score: Int) {
    val ext = LocalSejouraColors.current
    val (label, color, bg) = when (tier) {
        "excellent" -> Triple("Excellent · $score", ext.success, ext.successContainer)
        "bon" -> Triple("Bon · $score", ext.info, ext.infoContainer)
        "moyen" -> Triple("Moyen · $score", ext.warning, ext.warningContainer)
        else -> Triple("À surveiller · $score", ext.danger, ext.dangerContainer)
    }
    StatusPill(label, color, bg)
}

@Composable
fun AccommodationFilterBar(
    accommodations: List<AccommodationEntity>,
    selectedId: String?,
    onSelect: (String?) -> Unit
) {
    if (accommodations.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedId == null,
            onClick = { onSelect(null) },
            label = { Text("Tous (${accommodations.size})") },
            leadingIcon = { Icon(Icons.Rounded.Apartment, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag("filter_all_accommodations")
        )
        accommodations.forEach { acc ->
            FilterChip(
                selected = selectedId == acc.id,
                onClick = { onSelect(acc.id) },
                label = { Text(acc.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("filter_acc_${acc.id}")
            )
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val ext = LocalSejouraColors.current
    SejouraCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ext.gold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ext.gold, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

fun roleLabel(role: String): String = when (role) {
    "admin_residence" -> "Administrateur"
    "receptionniste" -> "Réceptionniste"
    "menagere" -> "Gouvernante / Ménage"
    else -> role
}

fun paymentMethodLabel(method: String, operator: String = ""): String = when (method) {
    "cash" -> "Espèces"
    "mobile_money" -> when (operator) {
        "wave" -> "Wave"
        "orange_money" -> "Orange Money"
        "mtn" -> "MTN MoMo"
        "moov" -> "Moov Money"
        else -> "Mobile Money"
    }
    "pi_spi" -> "Pi-SPI"
    "bank" -> "Virement"
    else -> "Autre"
}

fun expenseCategoryLabel(category: String): String = when (category) {
    "salaries" -> "Salaires"
    "utilities" -> "Eau / Électricité"
    "maintenance" -> "Maintenance"
    "supplies" -> "Fournitures"
    "marketing" -> "Marketing"
    "rent" -> "Loyer"
    "taxes" -> "Taxes"
    else -> "Autre"
}
