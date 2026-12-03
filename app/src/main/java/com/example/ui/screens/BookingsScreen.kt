package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccommodationEntity
import com.example.data.model.BookingEntity
import com.example.data.model.ClientEntity
import com.example.data.model.RoomEntity
import com.example.data.model.RoomTypeEntity
import com.example.domain.BookingUtils
import com.example.domain.PricingEngine
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.LocalSejouraColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingsScreen(
    state: SejouraUiState,
    onCreateBooking: (
        acc: AccommodationEntity,
        room: RoomEntity,
        roomType: RoomTypeEntity,
        clientName: String,
        clientPhone: String,
        existingClientId: String?,
        checkIn: String,
        checkOut: String,
        pricePerNight: Long,
        deposit: Long,
        method: String,
        operator: String,
        guests: Int,
        notes: String
    ) -> Unit,
    onCheckIn: (BookingEntity, ClientEntity?, String, String, String, String, String, String) -> Unit,
    onRecordPayment: (BookingEntity, Long, String, String, String) -> Unit,
    onCheckOut: (BookingEntity, String, String, Long, String, String) -> Unit,
    onExtendStay: (BookingEntity, String) -> Unit,
    onCancelOrNoShow: (BookingEntity, String) -> Unit,
    onOpenClientProfile: (String) -> Unit
) {
    val ext = LocalSejouraColors.current
    val todayStr = remember { LocalDate.now().toString() }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val roomMap = remember(state.rooms) { state.rooms.associateBy { it.id } }
    val roomTypeMap = remember(state.roomTypes) { state.roomTypes.associateBy { it.id } }
    val clientMap = remember(state.clients) { state.clients.associateBy { it.id } }
    val accMap = remember(state.accommodations) { state.accommodations.associateBy { it.id } }

    val filtered = remember(state.filteredBookings, search, statusFilter, todayStr) {
        state.filteredBookings.filter { b ->
            val overdue = BookingUtils.isBookingOverdue(b.status, b.checkOutDate, todayStr)
            val statusOk = when (statusFilter) {
                "all" -> true
                "overdue" -> overdue
                else -> b.status == statusFilter
            }
            val clientName = clientMap[b.clientId]?.fullName ?: ""
            val roomNum = roomMap[b.roomId]?.roomNumber ?: ""
            val q = search.trim().lowercase()
            val searchOk = q.isEmpty() ||
                b.bookingCode.lowercase().contains(q) ||
                clientName.lowercase().contains(q) ||
                roomNum.lowercase().contains(q)
            statusOk && searchOk
        }
    }

    var showCreateModal by remember { mutableStateOf(false) }
    var activeBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var checkInTarget by remember { mutableStateOf<BookingEntity?>(null) }
    var paymentTarget by remember { mutableStateOf<BookingEntity?>(null) }
    var extendTarget by remember { mutableStateOf<BookingEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Rechercher client, code SJ-, chambre...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookings_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        "all" to "Toutes",
                        "confirmed" to "Confirmées",
                        "checked_in" to "En séjour",
                        "overdue" to "En retard",
                        "checked_out" to "Terminées",
                        "cancelled" to "Annulées"
                    )
                    chips.forEach { (key, lbl) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(lbl) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Aucune réservation trouvée",
                        subtitle = "Ajustez vos filtres ou créez une nouvelle réservation.",
                        actionLabel = "Nouvelle réservation",
                        onAction = { showCreateModal = true }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { booking ->
                        val client = clientMap[booking.clientId]
                        val room = roomMap[booking.roomId]
                        val acc = accMap[booking.accommodationId]
                        val overdue = BookingUtils.isBookingOverdue(booking.status, booking.checkOutDate, todayStr)

                        SejouraCard(
                            onClick = { activeBooking = booking },
                            modifier = Modifier.testTag("booking_card_${booking.bookingCode}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        client?.fullName ?: "Client",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${booking.bookingCode} · Ch. ${room?.roomNumber ?: "?"} · ${acc?.name ?: ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BookingStatusBadge(booking.status, overdue)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${booking.checkInDate} → ${booking.checkOutDate} (${booking.nightsCount}n)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(state.formatMoney(booking.totalAmount), style = MaterialTheme.typography.titleSmall)
                                        if (booking.amountPaid > 0 && booking.amountPaid < booking.totalAmount) {
                                            Text(
                                                "Payé : ${state.formatMoney(booking.amountPaid)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.success
                                            )
                                        }
                                    }
                                    PaymentStatusBadge(booking.paymentStatus)
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateModal = true },
            containerColor = ext.gold,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_booking_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nouvelle réservation")
        }
    }

    // Booking Detail & Lifecycle Sheet
    activeBooking?.let { b ->
        val client = clientMap[b.clientId]
        val room = roomMap[b.roomId]
        val roomType = room?.let { roomTypeMap[it.roomTypeId] }
        val due = (b.totalAmount - b.amountPaid).coerceAtLeast(0L)

        ModalBottomSheet(onDismissRequest = { activeBooking = null }) {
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
                        Text("${b.bookingCode} · ${client?.fullName ?: "Client"}", style = MaterialTheme.typography.titleLarge)
                        Text("Chambre ${room?.roomNumber ?: "?"} (${roomType?.name ?: ""})", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    if (client != null) ClientScorePill(client.scoreTier, client.reliabilityScore)
                }

                HorizontalDivider()
                Text("Dates : ${b.checkInDate} (${b.checkInTime}) → ${b.checkOutDate} (${b.checkOutTime}) · ${b.nightsCount} nuits", style = MaterialTheme.typography.bodyMedium)
                Text("Tarif/nuit : ${state.formatMoney(b.negotiatedPrice)} · Taxe séjour : ${state.formatMoney(b.touristTaxAmount)}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total : ${state.formatMoney(b.totalAmount)}", fontWeight = FontWeight.Bold)
                    Text("Payé : ${state.formatMoney(b.amountPaid)}", color = ext.success, fontWeight = FontWeight.SemiBold)
                }
                if (b.specialRequests.isNotBlank()) {
                    Text("Note : ${b.specialRequests}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (client != null) {
                        OutlinedButton(
                            onClick = { activeBooking = null; onOpenClientProfile(client.id) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Fiche client") }
                    }
                    if (due > 0L && b.status in listOf("confirmed", "checked_in")) {
                        OutlinedButton(
                            onClick = { paymentTarget = b; activeBooking = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Paiement") }
                    }
                }

                if (b.status == "confirmed") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { checkInTarget = b; activeBooking = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Check-in") }
                        OutlinedButton(
                            onClick = { onCancelOrNoShow(b, "no_show"); activeBooking = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("No-show") }
                    }
                    TextButton(
                        onClick = { onCancelOrNoShow(b, "cancelled"); activeBooking = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = ext.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Annuler la réservation") }
                } else if (b.status == "checked_in") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { extendTarget = b; activeBooking = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Prolonger") }
                        Button(
                            onClick = {
                                onCheckOut(b, room?.roomNumber ?: "?", roomType?.name ?: "Chambre", due, "cash", "")
                                activeBooking = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (due > 0) "Solder & Check-out" else "Check-out") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Enriched Check-in Modal (Client ID verification)
    checkInTarget?.let { b ->
        val client = clientMap[b.clientId]
        val room = roomMap[b.roomId]
        var name by remember { mutableStateOf(client?.fullName ?: "") }
        var phone by remember { mutableStateOf(client?.phone ?: "") }
        var idType by remember { mutableStateOf(client?.idType ?: "CNI") }
        var idNumber by remember { mutableStateOf(client?.idNumber ?: "") }
        var nationality by remember { mutableStateOf(client?.nationality ?: "Ivoirienne") }

        AlertDialog(
            onDismissRequest = { checkInTarget = null },
            title = { Text("Check-in · Ch. ${room?.roomNumber ?: "?"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom complet") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CNI", "Passeport", "Permis").forEach { t ->
                            FilterChip(selected = idType == t, onClick = { idType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = idNumber, onValueChange = { idNumber = it }, label = { Text("N° Pièce d'identité") }, singleLine = true)
                    OutlinedTextField(value = nationality, onValueChange = { nationality = it }, label = { Text("Nationalité") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCheckIn(b, client, name, phone, idType, idNumber, nationality, room?.roomNumber ?: "?")
                    checkInTarget = null
                }) { Text("Confirmer Check-in") }
            },
            dismissButton = { TextButton(onClick = { checkInTarget = null }) { Text("Annuler") } }
        )
    }

    // Extend Stay Modal
    extendTarget?.let { b ->
        val currentOut = runCatching { LocalDate.parse(b.checkOutDate) }.getOrElse { LocalDate.now() }
        var extraDays by remember { mutableIntStateOf(1) }
        val newOutDate = currentOut.plusDays(extraDays.toLong()).toString()
        val extraCost = b.negotiatedPrice * extraDays

        AlertDialog(
            onDismissRequest = { extendTarget = null },
            title = { Text("Prolonger le séjour") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Départ actuel : ${b.checkOutDate}")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalIconButton(onClick = { if (extraDays > 1) extraDays-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Moins")
                        }
                        Text("+$extraDays nuit(s)", style = MaterialTheme.typography.titleMedium)
                        FilledTonalIconButton(onClick = { extraDays++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Plus")
                        }
                    }
                    Text("Nouveau départ : $newOutDate", fontWeight = FontWeight.Bold)
                    Text("Supplément : ${state.formatMoney(extraCost)}", color = ext.gold, fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onExtendStay(b, newOutDate)
                    extendTarget = null
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { extendTarget = null }) { Text("Annuler") } }
        )
    }

    paymentTarget?.let { b ->
        QuickPaymentDialog(
            booking = b,
            formatMoney = state::formatMoney,
            onDismiss = { paymentTarget = null },
            onConfirm = { amount, method, op ->
                onRecordPayment(b, amount, method, op, "Règlement séjour ${b.bookingCode}")
                paymentTarget = null
            }
        )
    }

    if (showCreateModal && state.accommodations.isNotEmpty() && state.rooms.isNotEmpty()) {
        CreateBookingDialog(
            state = state,
            onDismiss = { showCreateModal = false },
            onCreate = { acc, room, rt, name, phone, cid, ci, co, price, dep, meth, op, guests, notes ->
                onCreateBooking(acc, room, rt, name, phone, cid, ci, co, price, dep, meth, op, guests, notes)
                showCreateModal = false
            }
        )
    }
}

@Composable
private fun CreateBookingDialog(
    state: SejouraUiState,
    onDismiss: () -> Unit,
    onCreate: (
        AccommodationEntity, RoomEntity, RoomTypeEntity, String, String, String?,
        String, String, Long, Long, String, String, Int, String
    ) -> Unit
) {
    val ext = LocalSejouraColors.current
    var selectedAcc by remember { mutableStateOf(state.accommodations.first()) }
    val roomsInAcc = remember(selectedAcc, state.rooms) { state.rooms.filter { it.accommodationId == selectedAcc.id } }
    var selectedRoom by remember(selectedAcc) { mutableStateOf(roomsInAcc.firstOrNull()) }
    val roomType = selectedRoom?.let { r -> state.roomTypes.find { it.id == r.roomTypeId } } ?: state.roomTypes.firstOrNull()

    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("+225 ") }
    var checkIn by remember { mutableStateOf(LocalDate.now().toString()) }
    var nights by remember { mutableIntStateOf(2) }
    val checkOut = remember(checkIn, nights) {
        runCatching { LocalDate.parse(checkIn).plusDays(nights.toLong()).toString() }
            .getOrElse { LocalDate.now().plusDays(nights.toLong()).toString() }
    }
    var priceText by remember(roomType) { mutableStateOf((roomType?.basePrice ?: 35_000L).toString()) }
    var depositText by remember { mutableStateOf("0") }
    var method by remember { mutableStateOf("cash") }
    var notes by remember { mutableStateOf("") }

    val occRate = state.kpis.occupancyRatePercent / 100.0
    val dynamicPricing = remember(roomType, checkIn, checkOut, occRate) {
        PricingEngine.calculateDynamicPrice(roomType?.basePrice ?: 35_000L, checkIn, checkOut, occRate)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle réservation") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Établissement", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.accommodations.forEach { acc ->
                        FilterChip(
                            selected = acc.id == selectedAcc.id,
                            onClick = { selectedAcc = acc },
                            label = { Text(acc.name) }
                        )
                    }
                }

                Text("Chambre", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roomsInAcc.forEach { rm ->
                        FilterChip(
                            selected = rm.id == selectedRoom?.id,
                            onClick = { selectedRoom = rm },
                            label = { Text("Ch. ${rm.roomNumber}") }
                        )
                    }
                }

                Text("Client existant (optionnel)", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.clients.forEach { c ->
                        FilterChip(
                            selected = selectedClientId == c.id,
                            onClick = {
                                if (selectedClientId == c.id) {
                                    selectedClientId = null; clientName = ""; clientPhone = "+225 "
                                } else {
                                    selectedClientId = c.id; clientName = c.fullName; clientPhone = c.phone
                                }
                            },
                            label = { Text(c.fullName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it; selectedClientId = null },
                    label = { Text("Nom du client *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Téléphone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Durée : $nights nuit(s) (départ $checkOut)", style = MaterialTheme.typography.bodySmall)
                    Row {
                        IconButton(onClick = { if (nights > 1) nights-- }) { Icon(Icons.Rounded.Remove, contentDescription = "Moins") }
                        IconButton(onClick = { nights++ }) { Icon(Icons.Rounded.Add, contentDescription = "Plus") }
                    }
                }

                // Dynamic Pricing Insight Card
                Surface(shape = MaterialTheme.shapes.small, color = ext.gold.copy(alpha = 0.12f)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Tarif dynamique suggéré : ${state.formatMoney(dynamicPricing.finalPerNight)}/nuit", style = MaterialTheme.typography.labelLarge, color = ext.gold)
                        Text(dynamicPricing.reasonSummary, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        TextButton(
                            onClick = { priceText = dynamicPricing.finalPerNight.toString() },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text("Appliquer ce tarif") }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Prix négocié / nuit (FCFA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = depositText,
                    onValueChange = { depositText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Acompte versé (FCFA)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("cash" to "Espèces", "mobile_money" to "Wave/MoMo").forEach { (k, l) ->
                        FilterChip(selected = method == k, onClick = { method = k }, label = { Text(l) })
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / demandes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = clientName.isNotBlank() && selectedRoom != null && roomType != null,
                onClick = {
                    val room = selectedRoom ?: return@Button
                    val rt = roomType ?: return@Button
                    val price = priceText.toLongOrNull() ?: rt.basePrice
                    val dep = depositText.toLongOrNull() ?: 0L
                    onCreate(
                        selectedAcc, room, rt, clientName, clientPhone, selectedClientId,
                        checkIn, checkOut, price, dep, method,
                        if (method == "mobile_money") "wave" else "", 1, notes
                    )
                }
            ) { Text("Confirmer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
