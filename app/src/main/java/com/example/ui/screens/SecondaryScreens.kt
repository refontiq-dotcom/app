package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BookingEntity
import com.example.data.model.RoomEntity
import com.example.data.model.RoomTypeEntity
import com.example.domain.PricingEngine
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.*
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResidenceDetailScreen(
    accommodationId: String,
    state: SejouraUiState,
    onBack: () -> Unit,
    onSaveRoomType: (RoomTypeEntity, Boolean) -> Unit,
    onSaveRoom: (RoomEntity, Boolean) -> Unit
) {
    val ext = LocalSejouraColors.current
    val acc = state.accommodations.find { it.id == accommodationId }
    val types = state.roomTypes.filter { it.accommodationId == accommodationId }
    val rooms = state.rooms.filter { it.accommodationId == accommodationId }

    var showAddType by remember { mutableStateOf(false) }
    var showAddRoom by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(acc?.name ?: "Établissement") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        if (acc == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Établissement introuvable")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = MaterialTheme.shapes.large) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_room_suite),
                            contentDescription = acc.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(160.dp)
                        )
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(acc.name, style = MaterialTheme.typography.titleLarge)
                            Text("${acc.address}, ${acc.city}, ${acc.country}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text("${acc.contactPhone} · Taxe séjour : ${if (acc.touristTaxEnabled) "${acc.touristTaxRate.toLong()} FCFA/nuit" else "Non activée"}", style = MaterialTheme.typography.bodySmall, color = ext.gold)
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Catégories de chambres (${types.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddType = true }) { Text("+ Type") }
                }
            }

            items(types, key = { it.id }) { rt ->
                val sampleDyn = PricingEngine.calculateDynamicPrice(
                    rt.basePrice,
                    LocalDate.now().toString(),
                    LocalDate.now().plusDays(2).toString(),
                    state.kpis.occupancyRatePercent / 100.0
                )
                SejouraCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(rt.name, style = MaterialTheme.typography.titleMedium)
                            Text("Base : ${state.formatMoney(rt.basePrice)}/nuit · ${rt.capacity} pers. · ${rt.surfaceM2 ?: 25} m²", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text("Prix dynamique aujourd'hui : ${state.formatMoney(sampleDyn.finalPerNight)}/nuit", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                        }
                        if (rt.isListedOnTrouvetou) StatusPill("Trouvetou", ext.success, ext.successContainer)
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Unités / Chambres (${rooms.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddRoom = true }) { Text("+ Chambre") }
                }
            }

            items(rooms, key = { it.id }) { rm ->
                val rt = types.find { it.id == rm.roomTypeId }
                SejouraCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Chambre ${rm.roomNumber} (Étage ${rm.floor})", style = MaterialTheme.typography.titleSmall)
                            Text(rt?.name ?: "", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        RoomStatusBadge(rm.status)
                    }
                }
            }
        }
    }

    if (showAddType) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("45000") }
        var cap by remember { mutableStateOf("2") }
        AlertDialog(
            onDismissRequest = { showAddType = false },
            title = { Text("Nouveau type de chambre") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom (ex: Suite Junior) *") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Tarif de base (FCFA)") }, singleLine = true)
                    OutlinedTextField(value = cap, onValueChange = { cap = it.filter { c -> c.isDigit() } }, label = { Text("Capacité") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onSaveRoomType(
                        RoomTypeEntity(
                            id = "rt_${UUID.randomUUID().toString().take(8)}",
                            accommodationId = accommodationId,
                            name = name.trim(),
                            basePrice = price.toLongOrNull() ?: 35_000L,
                            capacity = cap.toIntOrNull() ?: 2
                        ),
                        true
                    )
                    showAddType = false
                }) { Text("Ajouter") }
            },
            dismissButton = { TextButton(onClick = { showAddType = false }) { Text("Annuler") } }
        )
    }

    if (showAddRoom && types.isNotEmpty()) {
        var number by remember { mutableStateOf("") }
        var floor by remember { mutableStateOf("1") }
        var selectedTypeId by remember { mutableStateOf(types.first().id) }
        AlertDialog(
            onDismissRequest = { showAddRoom = false },
            title = { Text("Nouvelle chambre") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Numéro (ex: 104) *") }, singleLine = true)
                    OutlinedTextField(value = floor, onValueChange = { floor = it.filter { c -> c.isDigit() } }, label = { Text("Étage") }, singleLine = true)
                    types.forEach { t ->
                        FilterChip(selected = selectedTypeId == t.id, onClick = { selectedTypeId = t.id }, label = { Text(t.name) })
                    }
                }
            },
            confirmButton = {
                Button(enabled = number.isNotBlank(), onClick = {
                    onSaveRoom(
                        RoomEntity(
                            id = "rm_${UUID.randomUUID().toString().take(8)}",
                            accommodationId = accommodationId,
                            roomTypeId = selectedTypeId,
                            roomNumber = number.trim(),
                            floor = floor.toIntOrNull() ?: 1
                        ),
                        true
                    )
                    showAddRoom = false
                }) { Text("Créer") }
            },
            dismissButton = { TextButton(onClick = { showAddRoom = false }) { Text("Annuler") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientProfileScreen(
    clientId: String,
    state: SejouraUiState,
    onBack: () -> Unit
) {
    val ext = LocalSejouraColors.current
    val client = state.clients.find { it.id == clientId }
    val bookings = state.bookings.filter { it.clientId == clientId }
    val totalSpent = bookings.filter { it.status != "cancelled" }.sumOf { it.amountPaid }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fiche Client Intelligente") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        if (client == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Client introuvable")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SejouraCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(client.fullName, style = MaterialTheme.typography.headlineSmall)
                            Text("${client.phone} · ${client.nationality}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            if (client.idNumber.isNotBlank()) {
                                Text("${client.idType} : ${client.idNumber}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                        }
                        ClientScorePill(client.scoreTier, client.reliabilityScore)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${bookings.size} séjour(s)", style = MaterialTheme.typography.titleSmall)
                        Text("CA versé : ${state.formatMoney(totalSpent)}", style = MaterialTheme.typography.titleSmall, color = ext.gold)
                    }
                }
            }

            item {
                SejouraCard {
                    Text("Dimensions du score client", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    ScoreBar("Fiabilité (40%)", client.reliabilityScore, Emerald500)
                    ScoreBar("Comportement (30%)", (client.reliabilityScore + 4).coerceAtMost(100), Sky500)
                    ScoreBar("Fidélité (20%)", (bookings.size * 25).coerceIn(30, 100), Violet500)
                    ScoreBar("Valeur (10%)", if (totalSpent > 100_000) 90 else 65, SejouraGold)
                }
            }

            item { Text("Historique des séjours", style = MaterialTheme.typography.titleMedium) }
            items(bookings, key = { it.id }) { b ->
                SejouraCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(b.bookingCode, style = MaterialTheme.typography.titleSmall)
                            Text("${b.checkInDate} → ${b.checkOutDate} (${b.nightsCount}n)", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(state.formatMoney(b.totalAmount), style = MaterialTheme.typography.titleSmall)
                            BookingStatusBadge(b.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(label: String, value: Int, color: Color) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$value / 100", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { value / 100f },
            color = color,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestPortalScreen(
    state: SejouraUiState,
    onBack: () -> Unit,
    onSubmitRequest: (BookingEntity, String, String, String, String?, String) -> Unit
) {
    val ext = LocalSejouraColors.current
    val activeBookings = state.bookings.filter { it.status == "checked_in" }
    val currentBooking = activeBookings.firstOrNull() ?: state.bookings.firstOrNull()
    val client = currentBooking?.let { b -> state.clients.find { it.id == b.clientId } }
    val room = currentBooking?.let { b -> state.rooms.find { it.id == b.roomId } }
    val acc = currentBooking?.let { b -> state.accommodations.find { it.id == b.accommodationId } }

    var requestType by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Portail Séjour Client (/stay)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        if (currentBooking == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Aucun séjour actif")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.horizontalGradient(listOf(SejouraNavy, SejouraNavyLight)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Bienvenue, ${client?.fullName ?: "Cher hôte"}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text("${acc?.name ?: "Séjoura"} · Chambre ${room?.roomNumber ?: "?"}", style = MaterialTheme.typography.bodyMedium, color = SejouraGoldLight)
                        Text("Séjour : ${currentBooking.checkInDate} → ${currentBooking.checkOutDate} (départ ${currentBooking.checkOutTime})", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }

            item {
                SejouraCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Wifi, contentDescription = null, tint = ext.gold)
                        Column {
                            Text("Wi-Fi de l'établissement", style = MaterialTheme.typography.titleSmall)
                            Text("Réseau : ${acc?.wifiName ?: "Sejoura_Guest"} · Mot de passe : ${acc?.wifiPassword ?: "Bienvenue"}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(acc?.checkinNote ?: "", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    Spacer(Modifier.height(6.dp))
                    Text("Urgence réception : ${acc?.emergencyPhone ?: ""}", style = MaterialTheme.typography.labelMedium, color = ext.gold)
                }
            }

            item {
                Text("Services en un clic", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(onClick = { requestType = "cleaning" }, modifier = Modifier.weight(1f)) { Text("Ménage") }
                    FilledTonalButton(onClick = { requestType = "linen" }, modifier = Modifier.weight(1f)) { Text("Linge") }
                    FilledTonalButton(onClick = { requestType = "extension" }, modifier = Modifier.weight(1f)) { Text("Prolonger") }
                }
            }

            item {
                val due = (currentBooking.totalAmount - currentBooking.amountPaid).coerceAtLeast(0L)
                SejouraCard {
                    Text("Facturation séjour", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total séjour")
                        Text(state.formatMoney(currentBooking.totalAmount), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Reste à régler")
                        Text(state.formatMoney(due), color = if (due > 0) ext.warning else ext.success, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    requestType?.let { type ->
        var message by remember { mutableStateOf("") }
        val nextOut = runCatching { LocalDate.parse(currentBooking?.checkOutDate).plusDays(1).toString() }.getOrNull()
        AlertDialog(
            onDismissRequest = { requestType = null },
            title = {
                Text(
                    when (type) {
                        "cleaning" -> "Demander un ménage"
                        "linen" -> "Demander du linge"
                        else -> "Demander une prolongation (+1 nuit)"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (type == "extension" && nextOut != null) {
                        Text("Nouvelle date de départ demandée : $nextOut", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Précision (optionnel)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (currentBooking != null) {
                        onSubmitRequest(
                            currentBooking,
                            client?.fullName ?: "Client",
                            room?.roomNumber ?: "?",
                            type,
                            if (type == "extension") nextOut else null,
                            message.ifBlank { "Demande depuis le portail client" }
                        )
                    }
                    requestType = null
                }) { Text("Envoyer") }
            },
            dismissButton = { TextButton(onClick = { requestType = null }) { Text("Annuler") } }
        )
    }
}
