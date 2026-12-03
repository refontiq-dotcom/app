package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccommodationEntity
import com.example.data.model.CleaningTaskEntity
import com.example.data.model.RoomEntity
import com.example.data.model.ShiftEntity
import com.example.data.model.StaffEntity
import com.example.domain.CleaningEstimator
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OperationsScreen(
    state: SejouraUiState,
    onSelectAccommodation: (String?) -> Unit,
    onUpdateRoomStatus: (RoomEntity, String) -> Unit,
    onClaimCleaning: (CleaningTaskEntity) -> Unit,
    onCompleteCleaning: (CleaningTaskEntity) -> Unit,
    onReopenCleaning: (CleaningTaskEntity) -> Unit,
    onReassignCleaning: (CleaningTaskEntity, StaffEntity) -> Unit,
    onOpenShift: (Long, String) -> Unit,
    onRecordManualCash: (Boolean, Long, String, String, String) -> Unit,
    onCloseShift: (ShiftEntity, Long, String) -> Unit,
    onSaveAccommodation: (AccommodationEntity, Boolean) -> Unit,
    onOpenResidenceDetail: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(if (state.isHousekeeper) 1 else 0) }
    val tabs = listOf("Chambres", "Ménage", "Caisse", "Résidences")

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("ops_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> RoomsTab(state, onSelectAccommodation, onUpdateRoomStatus)
            1 -> CleaningTab(state, onClaimCleaning, onCompleteCleaning, onReopenCleaning, onReassignCleaning)
            2 -> ShiftTab(state, onOpenShift, onRecordManualCash, onCloseShift)
            3 -> ResidencesTab(state, onSaveAccommodation, onOpenResidenceDetail)
        }
    }
}

@Composable
private fun RoomsTab(
    state: SejouraUiState,
    onSelectAccommodation: (String?) -> Unit,
    onUpdateRoomStatus: (RoomEntity, String) -> Unit
) {
    val ext = LocalSejouraColors.current
    var statusFilter by remember { mutableStateOf("all") }
    var roomForStatus by remember { mutableStateOf<RoomEntity?>(null) }

    val roomTypeMap = remember(state.roomTypes) { state.roomTypes.associateBy { it.id } }
    val accMap = remember(state.accommodations) { state.accommodations.associateBy { it.id } }

    val filtered = remember(state.filteredRooms, statusFilter) {
        if (statusFilter == "all") state.filteredRooms
        else state.filteredRooms.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AccommodationFilterBar(state.accommodations, state.prefs.activeAccommodationId, onSelectAccommodation)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to "Toutes (${state.filteredRooms.size})",
                    "available" to "Libres (${state.filteredRooms.count { it.status == "available" }})",
                    "occupied" to "Occupées (${state.filteredRooms.count { it.status == "occupied" }})",
                    "cleaning" to "Ménage (${state.filteredRooms.count { it.status == "cleaning" }})",
                    "alert" to "Alertes (${state.filteredRooms.count { it.status == "alert" || it.status == "maintenance" }})"
                ).forEach { (k, lbl) ->
                    FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
                }
            }
        }

        items(filtered, key = { it.id }) { room ->
            val rt = roomTypeMap[room.roomTypeId]
            val acc = accMap[room.accommodationId]
            SejouraCard(onClick = { roomForStatus = room }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chambre ${room.roomNumber} · Étage ${room.floor}", style = MaterialTheme.typography.titleMedium)
                        Text("${rt?.name ?: "Standard"} · ${acc?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        if (rt != null) {
                            Text("${state.formatMoney(rt.basePrice)}/nuit · ${rt.capacity} pers.", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                        }
                        if (room.notes.isNotBlank()) {
                            Text(room.notes, style = MaterialTheme.typography.bodySmall, color = ext.danger)
                        }
                    }
                    RoomStatusBadge(room.status)
                }
            }
        }
    }

    roomForStatus?.let { room ->
        AlertDialog(
            onDismissRequest = { roomForStatus = null },
            title = { Text("Statut Chambre ${room.roomNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "available" to "Libre",
                        "occupied" to "Occupée",
                        "cleaning" to "En ménage",
                        "maintenance" to "Maintenance",
                        "alert" to "Alerte"
                    ).forEach { (key, lbl) ->
                        OutlinedButton(
                            onClick = { onUpdateRoomStatus(room, key); roomForStatus = null },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(lbl) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { roomForStatus = null }) { Text("Fermer") } }
        )
    }
}

@Composable
private fun CleaningTab(
    state: SejouraUiState,
    onClaim: (CleaningTaskEntity) -> Unit,
    onComplete: (CleaningTaskEntity) -> Unit,
    onReopen: (CleaningTaskEntity) -> Unit,
    onReassign: (CleaningTaskEntity, StaffEntity) -> Unit
) {
    val ext = LocalSejouraColors.current
    var filter by remember { mutableStateOf("pending") }
    var reassignTask by remember { mutableStateOf<CleaningTaskEntity?>(null) }

    val roomMap = remember(state.rooms) { state.rooms.associateBy { it.id } }
    val roomTypeMap = remember(state.roomTypes) { state.roomTypes.associateBy { it.id } }
    val maids = remember(state.staff) { state.staff.filter { it.role == "menagere" && it.isActive } }

    val filtered = remember(state.filteredCleaningTasks, filter) {
        when (filter) {
            "pending" -> state.filteredCleaningTasks.filter { it.status == "pending" || it.status == "expired" }
            "active" -> state.filteredCleaningTasks.filter { it.status == "claimed" || it.status == "in_progress" }
            "done" -> state.filteredCleaningTasks.filter { it.status == "done" }
            else -> state.filteredCleaningTasks
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Maid Workload Intelligence Card
        if (maids.isNotEmpty()) {
            item {
                SejouraCard {
                    Text("Charge de travail équipe", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    maids.forEach { maid ->
                        val activeTasks = state.filteredCleaningTasks.filter {
                            it.claimedByUserId == maid.id && it.status in listOf("claimed", "in_progress")
                        }
                        val mins = activeTasks.sumOf { t ->
                            val rm = roomMap[t.roomId]
                            val rt = rm?.let { roomTypeMap[it.roomTypeId] }
                            CleaningEstimator.estimateSmartMinutes(t.isCheckoutCleaning, rt?.surfaceM2, rt?.capacity ?: 2, t.roomTypeName)
                        }
                        val level = CleaningEstimator.workloadLevel(mins)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(maid.fullName, style = MaterialTheme.typography.bodyMedium)
                            StatusPill(
                                "${activeTasks.size} tâche(s) · ${CleaningEstimator.formatMinutes(mins)}",
                                when (level) {
                                    "overloaded" -> ext.danger
                                    "busy" -> ext.warning
                                    else -> ext.success
                                },
                                when (level) {
                                    "overloaded" -> ext.dangerContainer
                                    "busy" -> ext.warningContainer
                                    else -> ext.successContainer
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "pending" to "À prendre (${state.filteredCleaningTasks.count { it.status == "pending" }})",
                    "active" to "En cours (${state.filteredCleaningTasks.count { it.status in listOf("claimed", "in_progress") }})",
                    "done" to "Terminées (${state.filteredCleaningTasks.count { it.status == "done" }})",
                    "all" to "Toutes"
                ).forEach { (k, lbl) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Aucune tâche dans cette catégorie",
                    subtitle = "Les tâches de ménage créées au check-out apparaissent ici."
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                val rm = roomMap[task.roomId]
                val rt = rm?.let { roomTypeMap[it.roomTypeId] }
                val estMins = CleaningEstimator.estimateSmartMinutes(
                    task.isCheckoutCleaning, rt?.surfaceM2, rt?.capacity ?: 2, task.roomTypeName
                )
                SejouraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Chambre ${task.roomNumber} · ${task.roomTypeName}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${if (task.isCheckoutCleaning) "Check-out complet" else "Rafraîchissement"} · Est. ${CleaningEstimator.formatMinutes(estMins)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.gold
                            )
                            if (!task.claimedByName.isNullOrBlank()) {
                                Text("Assignée à : ${task.claimedByName}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                            if (task.notes.isNotBlank()) {
                                Text(task.notes, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                        }
                        StatusPill(
                            when (task.status) {
                                "pending" -> "En attente"
                                "claimed", "in_progress" -> "En cours"
                                "done" -> "Terminée"
                                else -> task.status
                            },
                            when (task.status) {
                                "done" -> ext.success
                                "pending" -> ext.warning
                                else -> ext.info
                            },
                            when (task.status) {
                                "done" -> ext.successContainer
                                "pending" -> ext.warningContainer
                                else -> ext.infoContainer
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (task.status == "pending") {
                            Button(onClick = { onClaim(task) }, modifier = Modifier.weight(1f)) {
                                Text("Prendre")
                            }
                            if (state.isAdmin && maids.isNotEmpty()) {
                                OutlinedButton(onClick = { reassignTask = task }, modifier = Modifier.weight(1f)) {
                                    Text("Assigner")
                                }
                            }
                        } else if (task.status in listOf("claimed", "in_progress")) {
                            Button(onClick = { onComplete(task) }, modifier = Modifier.weight(1f)) {
                                Text("Terminer (Chambre Libre)")
                            }
                        } else if (task.status == "done" && !state.isHousekeeper) {
                            OutlinedButton(onClick = { onReopen(task) }, modifier = Modifier.weight(1f)) {
                                Text("Réouvrir")
                            }
                        }
                    }
                }
            }
        }
    }

    reassignTask?.let { task ->
        AlertDialog(
            onDismissRequest = { reassignTask = null },
            title = { Text("Assigner Chambre ${task.roomNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    maids.forEach { m ->
                        OutlinedButton(
                            onClick = { onReassign(task, m); reassignTask = null },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(m.fullName) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { reassignTask = null }) { Text("Fermer") } }
        )
    }
}

@Composable
private fun ShiftTab(
    state: SejouraUiState,
    onOpenShift: (Long, String) -> Unit,
    onRecordManualCash: (Boolean, Long, String, String, String) -> Unit,
    onCloseShift: (ShiftEntity, Long, String) -> Unit
) {
    val ext = LocalSejouraColors.current
    val openShift = state.openShift
    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }

    val shiftPayments = remember(state.payments, openShift) {
        if (openShift == null) state.payments.take(10)
        else state.payments.filter { it.shiftId == openShift.id || it.paidAtEpoch >= openShift.openedAtEpoch }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            if (openShift == null) {
                EmptyStatePanel(
                    icon = Icons.Rounded.PointOfSale,
                    title = "Aucune caisse ouverte",
                    subtitle = "Ouvrez un shift de caisse avec le fond de caisse initial pour suivre vos encaissements.",
                    actionLabel = "Ouvrir la caisse",
                    onAction = { showOpenDialog = true }
                )
            } else {
                SejouraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Caisse ouverte · ${openShift.receptionistName}", style = MaterialTheme.typography.titleMedium)
                            Text("Fond initial : ${state.formatMoney(openShift.openingCash)}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        StatusPill("En cours", ext.success, ext.successContainer)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Espèces attendues en caisse", style = MaterialTheme.typography.labelMedium, color = ext.textMuted)
                    Text(state.formatMoney(openShift.expectedCash), style = MaterialTheme.typography.displaySmall, color = ext.gold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showManualDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Opération manuelle")
                        }
                        Button(onClick = { showCloseDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Clôturer caisse")
                        }
                    }
                }
            }
        }

        item {
            Text("Mouvements de caisse récents", style = MaterialTheme.typography.titleMedium)
        }
        items(shiftPayments, key = { it.id }) { p ->
            SejouraCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.notes.ifBlank { paymentMethodLabel(p.paymentMethod, p.mobileMoneyOperator) }, style = MaterialTheme.typography.titleSmall)
                        Text(paymentMethodLabel(p.paymentMethod, p.mobileMoneyOperator), style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    Text(
                        "${if (p.amount >= 0) "+" else ""}${state.formatMoney(p.amount)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (p.amount >= 0) ext.success else ext.danger
                    )
                }
            }
        }

        val closedShifts = state.shifts.filter { it.status == "closed" }
        if (closedShifts.isNotEmpty()) {
            item { Text("Historique des clôtures", style = MaterialTheme.typography.titleMedium) }
            items(closedShifts, key = { it.id }) { s ->
                SejouraCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(s.receptionistName, style = MaterialTheme.typography.titleSmall)
                            Text("Attendu : ${state.formatMoney(s.expectedCash)} · Compté : ${state.formatMoney(s.countedCash ?: 0)}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        val v = s.variance ?: 0L
                        StatusPill(
                            if (v == 0L) "Écart 0" else "Écart ${state.formatMoney(v)}",
                            if (v == 0L) ext.success else ext.warning,
                            if (v == 0L) ext.successContainer else ext.warningContainer
                        )
                    }
                }
            }
        }
    }

    if (showOpenDialog) {
        var openingText by remember { mutableStateOf("25000") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Ouvrir la caisse") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = openingText, onValueChange = { openingText = it.filter { c -> c.isDigit() } }, label = { Text("Fond de caisse (FCFA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Note d'ouverture") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onOpenShift(openingText.toLongOrNull() ?: 0L, notes)
                    showOpenDialog = false
                }) { Text("Ouvrir") }
            },
            dismissButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Annuler") } }
        )
    }

    if (showManualDialog) {
        var isIn by remember { mutableStateOf(true) }
        var amountText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Opération manuelle de caisse") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isIn, onClick = { isIn = true }, label = { Text("Entrée (+)") })
                        FilterChip(selected = !isIn, onClick = { isIn = false }, label = { Text("Sortie (-)") })
                    }
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter { c -> c.isDigit() } }, label = { Text("Montant (FCFA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Motif *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = (amountText.toLongOrNull() ?: 0L) > 0 && notes.isNotBlank(),
                    onClick = {
                        onRecordManualCash(isIn, amountText.toLongOrNull() ?: 0L, "cash", "", notes)
                        showManualDialog = false
                    }
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showManualDialog = false }) { Text("Annuler") } }
        )
    }

    if (showCloseDialog && openShift != null) {
        var countedText by remember { mutableStateOf(openShift.expectedCash.toString()) }
        var notes by remember { mutableStateOf("") }
        val counted = countedText.toLongOrNull() ?: 0L
        val variance = counted - openShift.expectedCash
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Clôture & Relève de caisse") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Attendu en caisse : ${state.formatMoney(openShift.expectedCash)}", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = countedText, onValueChange = { countedText = it.filter { c -> c.isDigit() } }, label = { Text("Espèces comptées (FCFA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Text("Écart calculé : ${state.formatMoney(variance)}", color = if (variance == 0L) ext.success else ext.warning)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observations") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCloseShift(openShift, counted, notes)
                    showCloseDialog = false
                }) { Text("Clôturer") }
            },
            dismissButton = { TextButton(onClick = { showCloseDialog = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun ResidencesTab(
    state: SejouraUiState,
    onSaveAccommodation: (AccommodationEntity, Boolean) -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val ext = LocalSejouraColors.current
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.isAdmin) {
            item {
                Button(
                    onClick = { showCreate = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddBusiness, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Ajouter un établissement")
                }
            }
        }

        items(state.accommodations, key = { it.id }) { acc ->
            val rooms = state.rooms.filter { it.accommodationId == acc.id }
            val occ = rooms.count { it.status == "occupied" }
            val typesCount = state.roomTypes.count { it.accommodationId == acc.id }

            SejouraCard(onClick = { onOpenDetail(acc.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(acc.name, style = MaterialTheme.typography.titleMedium)
                        Text("${acc.city}, ${acc.country} · ${if (acc.accommodationType == "hotel") "Hôtel" else "Résidence"}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        Text("${rooms.size} chambre(s) ($occ occ.) · $typesCount type(s)", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Détails", tint = ext.textMuted)
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("Abidjan") }
        var address by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("residence") }
        var phone by remember { mutableStateOf("+225 ") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nouvel établissement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "residence", onClick = { type = "residence" }, label = { Text("Résidence") })
                        FilterChip(selected = type == "hotel", onClick = { type = "hotel" }, label = { Text("Hôtel") })
                    }
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Ville") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Adresse") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSaveAccommodation(
                            AccommodationEntity(
                                id = "acc_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                accommodationType = type,
                                city = city.trim(),
                                address = address.trim(),
                                contactPhone = phone.trim()
                            ),
                            true
                        )
                        showCreate = false
                    }
                ) { Text("Créer") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Annuler") } }
        )
    }
}
