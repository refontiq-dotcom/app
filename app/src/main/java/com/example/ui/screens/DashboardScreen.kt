package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RoomEntity
import com.example.domain.BookingUtils
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: SejouraUiState,
    onSelectAccommodation: (String?) -> Unit,
    onCheckIn: (BookingEntity, ClientEntity?, RoomEntity) -> Unit,
    onCheckOut: (BookingEntity, RoomEntity, String, Long) -> Unit,
    onRecordPayment: (BookingEntity, Long, String, String) -> Unit,
    onProcessRequest: (com.example.data.model.ServiceRequestEntity, Boolean) -> Unit,
    onOpenBookings: () -> Unit,
    onOpenClientProfile: (String) -> Unit,
    onOpenGuestPortal: () -> Unit
) {
    val ext = LocalSejouraColors.current
    val kpis = state.kpis
    val todayStr = remember { LocalDate.now().toString() }

    val roomMap = remember(state.rooms) { state.rooms.associateBy { it.id } }
    val roomTypeMap = remember(state.roomTypes) { state.roomTypes.associateBy { it.id } }
    val clientMap = remember(state.clients) { state.clients.associateBy { it.id } }
    val accMap = remember(state.accommodations) { state.accommodations.associateBy { it.id } }

    // Daily movements: arrivals today, departures today, plus any active overdue stays
    val dailyMovements = remember(state.filteredBookings, todayStr) {
        state.filteredBookings.filter { b ->
            (b.checkInDate == todayStr && b.status in listOf("confirmed", "checked_in")) ||
                (b.checkOutDate == todayStr && b.status in listOf("checked_in", "checked_out")) ||
                BookingUtils.isBookingOverdue(b.status, b.checkOutDate, todayStr)
        }
    }

    val pendingRequests = remember(state.serviceRequests) {
        state.serviceRequests.filter { it.status == "pending" }
    }

    var selectedMovement by remember { mutableStateOf<BookingEntity?>(null) }
    var paymentTarget by remember { mutableStateOf<BookingEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.horizontalGradient(listOf(SejouraNavy, SejouraNavyLight))
                    )
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Bonjour, ${state.prefs.loggedInUserName.ifBlank { "Gérant" }}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            "${state.prefs.companyName} · ${roleLabel(state.userRole)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SejouraGoldLight
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenGuestPortal,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = SejouraGold.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("dashboard_guest_portal_btn")
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Portail Client")
                    }
                }
            }
        }

        // Residence Filter
        item {
            AccommodationFilterBar(
                accommodations = state.accommodations,
                selectedId = state.prefs.activeAccommodationId,
                onSelect = onSelectAccommodation
            )
        }

        // Overstay Alert Banner
        if (kpis.overdueCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBookings() },
                    shape = MaterialTheme.shapes.medium,
                    color = ext.dangerContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = ext.danger)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${kpis.overdueCount} séjour(s) en dépassement",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.danger
                            )
                            Text(
                                "Date de départ dépassée — prolongez ou effectuez le check-out.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.danger.copy(alpha = 0.85f)
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ext.danger)
                    }
                }
            }
        }

        // 2x2 KPI Bento Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = "Occupation",
                        value = "${kpis.occupancyRatePercent}%",
                        subtitle = "${kpis.occupiedRooms}/${kpis.totalRooms} chambres",
                        icon = Icons.Rounded.Bed,
                        accentColor = Sky500,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Recettes du jour",
                        value = state.formatMoney(kpis.dailyRevenueXof),
                        subtitle = "Encaissements validés",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = Emerald500,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = "Mouvements",
                        value = "${kpis.expectedCheckins} arr. · ${kpis.expectedCheckouts} dép.",
                        subtitle = "Aujourd'hui",
                        icon = Icons.Rounded.SwapHoriz,
                        accentColor = SejouraGold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Ménage",
                        value = "${kpis.cleaningPending} à faire",
                        subtitle = "${kpis.cleaningDone} terminée(s)",
                        icon = Icons.Rounded.CleaningServices,
                        accentColor = Amber500,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Room Status Breakdown Card
        item {
            SejouraCard {
                Text("État du parc chambres", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                val total = kpis.totalRooms.coerceAtLeast(1).toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (kpis.availableRooms > 0) {
                        Box(Modifier.weight(kpis.availableRooms / total).fillMaxHeight().background(Emerald500))
                    }
                    if (kpis.occupiedRooms > 0) {
                        Box(Modifier.weight(kpis.occupiedRooms / total).fillMaxHeight().background(Crimson500))
                    }
                    if (kpis.cleaningRooms > 0) {
                        Box(Modifier.weight(kpis.cleaningRooms / total).fillMaxHeight().background(Amber500))
                    }
                    if (kpis.alertRooms > 0) {
                        Box(Modifier.weight(kpis.alertRooms / total).fillMaxHeight().background(Violet500))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot("Libres", kpis.availableRooms, Emerald500)
                    LegendDot("Occupées", kpis.occupiedRooms, Crimson500)
                    LegendDot("Ménage", kpis.cleaningRooms, Amber500)
                    LegendDot("Alerte", kpis.alertRooms, Violet500)
                }
            }
        }

        // Pending Service / Extension Requests from Guest Portal
        if (pendingRequests.isNotEmpty()) {
            item {
                SejouraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Demandes Portail Client (${pendingRequests.size})", style = MaterialTheme.typography.titleMedium)
                        StatusPill("En direct", ext.gold, ext.gold.copy(alpha = 0.14f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        pendingRequests.forEach { req ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${req.clientName} · Ch. ${req.roomNumber}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            when (req.requestType) {
                                                "extension" -> "Prolongation"
                                                "cleaning" -> "Ménage"
                                                "linen" -> "Linge"
                                                else -> "Assistance"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.gold
                                        )
                                    }
                                    if (req.message.isNotBlank()) {
                                        Text(req.message, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                    }
                                    if (!req.requestedDate.isNullOrBlank()) {
                                        Text("Nouvelle date souhaitée : ${req.requestedDate}", style = MaterialTheme.typography.labelMedium, color = Sky500)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onProcessRequest(req, false) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Refuser") }
                                        Button(
                                            onClick = { onProcessRequest(req, true) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Valider") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Movements Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mouvements du jour", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onOpenBookings) {
                    Text("Tout voir")
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (dailyMovements.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.EventAvailable,
                    title = "Aucun mouvement prévu aujourd'hui",
                    subtitle = "Les arrivées, départs et prolongations apparaîtront ici.",
                    actionLabel = "Ouvrir Réservations",
                    onAction = onOpenBookings
                )
            }
        } else {
            items(dailyMovements, key = { it.id }) { booking ->
                val client = clientMap[booking.clientId]
                val room = roomMap[booking.roomId]
                val acc = accMap[booking.accommodationId]
                val isOverdue = BookingUtils.isBookingOverdue(booking.status, booking.checkOutDate, todayStr)
                val isArrival = booking.checkInDate == todayStr && booking.status == "confirmed"

                SejouraCard(
                    onClick = { selectedMovement = booking },
                    modifier = Modifier.testTag("movement_card_${booking.bookingCode}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isArrival) Sky500.copy(alpha = 0.14f) else Amber500.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isArrival) Icons.Rounded.Login else Icons.Rounded.Logout,
                                    contentDescription = null,
                                    tint = if (isArrival) Sky500 else Amber500
                                )
                            }
                            Column {
                                Text(
                                    client?.fullName ?: "Client",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Ch. ${room?.roomNumber ?: "?"} · ${acc?.name ?: ""} · ${booking.bookingCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        BookingStatusBadge(booking.status, isOverdue)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${booking.checkInDate} → ${booking.checkOutDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(state.formatMoney(booking.totalAmount), style = MaterialTheme.typography.titleSmall)
                            PaymentStatusBadge(booking.paymentStatus)
                        }
                    }
                }
            }
        }
    }

    // Movement Action Sheet (Client Drawer equivalent)
    selectedMovement?.let { booking ->
        val client = clientMap[booking.clientId]
        val room = roomMap[booking.roomId]
        val roomType = room?.let { roomTypeMap[it.roomTypeId] }
        val balanceDue = (booking.totalAmount - booking.amountPaid).coerceAtLeast(0L)

        ModalBottomSheet(onDismissRequest = { selectedMovement = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(client?.fullName ?: "Client", style = MaterialTheme.typography.titleLarge)
                        Text("${booking.bookingCode} · Ch. ${room?.roomNumber ?: "?"} (${roomType?.name ?: ""})", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    if (client != null) {
                        ClientScorePill(client.scoreTier, client.reliabilityScore)
                    }
                }

                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total séjour (${booking.nightsCount} nuits)", color = ext.textMuted)
                    Text(state.formatMoney(booking.totalAmount), fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Déjà payé", color = ext.textMuted)
                    Text(state.formatMoney(booking.amountPaid), color = ext.success, fontWeight = FontWeight.SemiBold)
                }
                if (balanceDue > 0L) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Reste à payer", color = ext.danger)
                        Text(state.formatMoney(balanceDue), color = ext.danger, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (client != null) {
                        OutlinedButton(
                            onClick = {
                                selectedMovement = null
                                onOpenClientProfile(client.id)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Fiche client") }
                    }
                    if (balanceDue > 0L) {
                        OutlinedButton(
                            onClick = {
                                paymentTarget = booking
                                selectedMovement = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Encaisser") }
                    }
                }

                if (booking.status == "confirmed" && room != null) {
                    Button(
                        onClick = {
                            onCheckIn(booking, client, room)
                            selectedMovement = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Effectuer le Check-in")
                    }
                } else if (booking.status == "checked_in" && room != null) {
                    Button(
                        onClick = {
                            onCheckOut(booking, room, roomType?.name ?: "Chambre", balanceDue)
                            selectedMovement = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (balanceDue > 0) "Solder (${state.formatMoney(balanceDue)}) & Check-out" else "Effectuer le Check-out")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    paymentTarget?.let { booking ->
        QuickPaymentDialog(
            booking = booking,
            formatMoney = state::formatMoney,
            onDismiss = { paymentTarget = null },
            onConfirm = { amount, method, operator ->
                onRecordPayment(booking, amount, method, operator)
                paymentTarget = null
            }
        )
    }
}

@Composable
private fun LegendDot(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text("$label ($count)", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun QuickPaymentDialog(
    booking: BookingEntity,
    formatMoney: (Long) -> String,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, method: String, operator: String) -> Unit
) {
    val due = (booking.totalAmount - booking.amountPaid).coerceAtLeast(0L)
    var amountText by remember { mutableStateOf(due.toString()) }
    var method by remember { mutableStateOf("cash") }
    var operator by remember { mutableStateOf("wave") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enregistrer un paiement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Reste dû : ${formatMoney(due)}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Montant (FCFA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cash" to "Espèces", "mobile_money" to "Mobile Money", "bank" to "Virement").forEach { (key, lbl) ->
                        FilterChip(
                            selected = method == key,
                            onClick = { method = key },
                            label = { Text(lbl) }
                        )
                    }
                }
                if (method == "mobile_money") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("wave" to "Wave", "orange_money" to "Orange", "mtn" to "MTN").forEach { (key, lbl) ->
                            FilterChip(
                                selected = operator == key,
                                onClick = { operator = key },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                if (amt > 0L) onConfirm(amt, method, if (method == "mobile_money") operator else "")
            }) { Text("Valider") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
