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
import com.example.data.model.RoomTypeEntity
import com.example.data.model.StaffEntity
import com.example.domain.CurrencyEngine
import com.example.domain.PlanTier
import com.example.domain.SubscriptionEngine
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.LocalSejouraColors
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagementScreen(
    state: SejouraUiState,
    onSaveStaff: (StaffEntity, Boolean) -> Unit,
    onDeleteStaff: (StaffEntity) -> Unit,
    onToggleTrouvetou: (RoomTypeEntity) -> Unit,
    onActivateBoostExpress: (AccommodationEntity, Int) -> Unit,
    onChangePlan: (String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onChangeCurrency: (String) -> Unit,
    onUpdateCompanyName: (String) -> Unit,
    onSwitchRole: (StaffEntity) -> Unit,
    onOpenGuestPortal: () -> Unit,
    onLogout: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Équipe & RH", "Trouvetou", "Abonnement", "Paramètres")

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("mgmt_tab_$idx")
                )
            }
        }

        when (tab) {
            0 -> StaffHrTab(state, onSaveStaff, onDeleteStaff)
            1 -> TrouvetouTab(state, onToggleTrouvetou, onActivateBoostExpress)
            2 -> SubscriptionTab(state, onChangePlan)
            3 -> SettingsTab(
                state, onToggleDarkTheme, onChangeLanguage, onChangeCurrency,
                onUpdateCompanyName, onSwitchRole, onOpenGuestPortal, onLogout
            )
        }
    }
}

@Composable
private fun StaffHrTab(
    state: SejouraUiState,
    onSaveStaff: (StaffEntity, Boolean) -> Unit,
    onDeleteStaff: (StaffEntity) -> Unit
) {
    val ext = LocalSejouraColors.current
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StaffEntity?>(null) }
    val accMap = remember(state.accommodations) { state.accommodations.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.staff, key = { it.id }) { member ->
                SejouraCard(onClick = { editing = member }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${roleLabel(member.role)} · ${member.position.ifBlank { member.contractType.uppercase() }}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            Text("${member.phone} · PIN: ${member.pinCode} · ${accMap[member.accommodationId]?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = ext.textSubtle)
                            if (member.baseSalary > 0L) {
                                Text("Salaire base : ${state.formatMoney(member.baseSalary)} · ${member.contractType.uppercase()} ${if (member.cnpsNumber.isNotBlank()) "· CNPS ${member.cnpsNumber}" else ""}", style = MaterialTheme.typography.labelSmall, color = ext.gold)
                            }
                        }
                        StatusPill(
                            if (member.isActive) "Actif" else "Suspendu",
                            if (member.isActive) ext.success else ext.danger,
                            if (member.isActive) ext.successContainer else ext.dangerContainer
                        )
                    }
                }
            }
        }
        if (state.isAdmin) {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = ext.gold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("add_staff_fab")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "Ajouter employé")
            }
        }
    }

    if (showAdd || editing != null) {
        val target = editing
        var name by remember { mutableStateOf(target?.fullName ?: "") }
        var phone by remember { mutableStateOf(target?.phone ?: "+225 ") }
        var role by remember { mutableStateOf(target?.role ?: "receptionniste") }
        var pin by remember { mutableStateOf(target?.pinCode ?: "1234") }
        var position by remember { mutableStateOf(target?.position ?: "") }
        var contract by remember { mutableStateOf(target?.contractType ?: "cdi") }
        var salary by remember { mutableStateOf((target?.baseSalary ?: 150_000L).toString()) }
        var isActive by remember { mutableStateOf(target?.isActive ?: true) }
        val accId = target?.accommodationId ?: state.accommodations.firstOrNull()?.id ?: "acc_palm"

        AlertDialog(
            onDismissRequest = { showAdd = false; editing = null },
            title = { Text(if (target == null) "Nouvel employé & dossier RH" else "Modifier ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom complet *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("receptionniste" to "Réception", "menagere" to "Ménage", "admin_residence" to "Admin").forEach { (k, l) ->
                            FilterChip(selected = role == k, onClick = { role = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Code PIN (4 chiffres)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Poste / Contrat") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cdi", "cdd", "stage", "journalier").forEach { c ->
                            FilterChip(selected = contract == c, onClick = { contract = c }, label = { Text(c.uppercase()) })
                        }
                    }
                    OutlinedTextField(value = salary, onValueChange = { salary = it.filter { c -> c.isDigit() } }, label = { Text("Salaire de base (FCFA)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Accès actif")
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                    }
                    if (target != null && target.role != "admin_residence") {
                        TextButton(
                            onClick = { onDeleteStaff(target); editing = null },
                            colors = ButtonDefaults.textButtonColors(contentColor = ext.danger)
                        ) { Text("Supprimer cet employé") }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && phone.isNotBlank() && pin.length == 4,
                    onClick = {
                        onSaveStaff(
                            StaffEntity(
                                id = target?.id ?: "st_${UUID.randomUUID().toString().take(8)}",
                                accommodationId = accId,
                                fullName = name.trim(),
                                phone = phone.trim(),
                                role = role,
                                pinCode = pin,
                                isActive = isActive,
                                contractType = contract,
                                position = position.trim(),
                                baseSalary = salary.toLongOrNull() ?: 0L
                            ),
                            target == null
                        )
                        showAdd = false; editing = null
                    }
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false; editing = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun TrouvetouTab(
    state: SejouraUiState,
    onToggleTrouvetou: (RoomTypeEntity) -> Unit,
    onActivateBoost: (AccommodationEntity, Int) -> Unit
) {
    val ext = LocalSejouraColors.current
    var boostTarget by remember { mutableStateOf<AccommodationEntity?>(null) }
    val accMap = remember(state.accommodations) { state.accommodations.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SejouraCard {
                Text("Visibilité & Boost Trouvetou", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Publiez vos catégories de chambres sur la marketplace Trouvetou et boostez leur visibilité.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
                Spacer(Modifier.height(10.dp))
                state.accommodations.forEach { acc ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                when {
                                    acc.isPermanentlyBoosted -> "Boost Permanent Entreprise actif"
                                    acc.boostExpressDaysRemaining > 0 -> "Boost Express : ${acc.boostExpressDaysRemaining}j restant(s)"
                                    else -> "Visibilité standard"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (acc.isPermanentlyBoosted || acc.boostExpressDaysRemaining > 0) ext.gold else ext.textMuted
                            )
                        }
                        if (!acc.isPermanentlyBoosted) {
                            OutlinedButton(onClick = { boostTarget = acc }) { Text("Boost Express") }
                        } else {
                            StatusPill("Boosté", ext.gold, ext.gold.copy(alpha = 0.14f))
                        }
                    }
                }
            }
        }

        item { Text("Annonces par type de chambre", style = MaterialTheme.typography.titleMedium) }
        items(state.roomTypes, key = { it.id }) { rt ->
            val acc = accMap[rt.accommodationId]
            SejouraCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rt.name, style = MaterialTheme.typography.titleMedium)
                        Text("${acc?.name ?: ""} · ${state.formatMoney(rt.basePrice)}/nuit · ${rt.capacity} pers.", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    Switch(
                        checked = rt.isListedOnTrouvetou,
                        onCheckedChange = { onToggleTrouvetou(rt) }
                    )
                }
            }
        }
    }

    boostTarget?.let { acc ->
        var selectedDays by remember { mutableIntStateOf(3) }
        AlertDialog(
            onDismissRequest = { boostTarget = null },
            title = { Text("Boost Express · ${acc.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionEngine.EXPRESS_BOOST_OPTIONS.forEach { opt ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { selectedDays = opt.days },
                            shape = MaterialTheme.shapes.small,
                            color = if (selectedDays == opt.days) ext.gold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(opt.label, fontWeight = FontWeight.Bold)
                                Text(state.formatMoney(opt.priceXof), color = ext.gold, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onActivateBoost(acc, selectedDays); boostTarget = null }) {
                    Text("Activer via Wave")
                }
            },
            dismissButton = { TextButton(onClick = { boostTarget = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun SubscriptionTab(state: SejouraUiState, onChangePlan: (String) -> Unit) {
    val ext = LocalSejouraColors.current
    val current = state.activePlan

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SejouraCard {
                Text("Formule actuelle : ${current.label}", style = MaterialTheme.typography.titleLarge, color = ext.gold)
                Text(current.tagline, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Limites : ${current.maxAccommodations?.toString() ?: "Illimité"} établissement(s) · ${current.maxUnits?.toString() ?: "Illimité"} unités · ${current.maxAccounts?.toString() ?: "Illimité"} comptes",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        items(PlanTier.entries) { tier ->
            val isSelected = tier == current
            SejouraCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tier.label, style = MaterialTheme.typography.titleMedium)
                        Text(tier.tagline, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        Text("${state.formatMoney(tier.monthlyXof)} / mois", style = MaterialTheme.typography.titleSmall, color = ext.gold)
                    }
                    if (isSelected) {
                        StatusPill("Actif", ext.success, ext.successContainer)
                    } else {
                        Button(onClick = { onChangePlan(tier.key) }) { Text("Choisir") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    state: SejouraUiState,
    onToggleDarkTheme: (Boolean) -> Unit,
    onChangeLanguage: (String) -> Unit,
    onChangeCurrency: (String) -> Unit,
    onUpdateCompanyName: (String) -> Unit,
    onSwitchRole: (StaffEntity) -> Unit,
    onOpenGuestPortal: () -> Unit,
    onLogout: () -> Unit
) {
    val ext = LocalSejouraColors.current
    var companyEdit by remember(state.prefs.companyName) { mutableStateOf(state.prefs.companyName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SejouraCard {
                Text("Entreprise & Identité", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = companyEdit,
                    onValueChange = { companyEdit = it },
                    label = { Text("Nom de l'entreprise") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onUpdateCompanyName(companyEdit) }, modifier = Modifier.align(Alignment.End)) {
                    Text("Enregistrer")
                }
            }
        }

        item {
            SejouraCard {
                Text("Apparence & Langue", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mode sombre")
                    Switch(checked = state.prefs.darkTheme, onCheckedChange = onToggleDarkTheme, modifier = Modifier.testTag("settings_dark_switch"))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = state.prefs.language == "fr", onClick = { onChangeLanguage("fr") }, label = { Text("Français") })
                    FilterChip(selected = state.prefs.language == "en", onClick = { onChangeLanguage("en") }, label = { Text("English") })
                }
                Spacer(Modifier.height(10.dp))
                Text("Devise d'affichage", style = MaterialTheme.typography.labelMedium, color = ext.textMuted)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyEngine.SUPPORTED_CURRENCIES.forEach { cur ->
                        FilterChip(
                            selected = state.prefs.currencyCode == cur.code,
                            onClick = { onChangeCurrency(cur.code) },
                            label = { Text("${cur.code} (${cur.symbol})") }
                        )
                    }
                }
            }
        }

        item {
            SejouraCard {
                Text("Portail Client & Changement de rôle", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onOpenGuestPortal, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ouvrir le Portail Client (/stay)")
                }
                Spacer(Modifier.height(8.dp))
                state.staff.take(3).forEach { m ->
                    TextButton(onClick = { onSwitchRole(m) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Basculer vers ${m.fullName} (${roleLabel(m.role)})")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.danger),
                    modifier = Modifier.fillMaxWidth().testTag("logout_button")
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Se déconnecter")
                }
            }
        }
    }
}
