package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.data.model.ExpenseEntity
import com.example.data.model.InvoiceEntity
import com.example.ui.components.*
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    state: SejouraUiState,
    onAddExpense: (String, String, String, Long, String) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val ext = LocalSejouraColors.current
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Synthèse", "Factures", "Dépenses", "Audit")

    val totalRevenue = remember(state.payments) { state.payments.filter { it.amount > 0 }.sumOf { it.amount } }
    val totalExpenses = remember(state.expenses) { state.expenses.sumOf { it.amount } }
    val netProfit = totalRevenue - totalExpenses

    var showAddExpense by remember { mutableStateOf(false) }
    var selectedInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(selectedTabIndex = tab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("finance_tab_$idx")
                )
            }
        }

        when (tab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiTile(
                                title = "Encaissements",
                                value = state.formatMoney(totalRevenue),
                                subtitle = "${state.payments.count { it.amount > 0 }} paiements",
                                icon = Icons.Rounded.TrendingUp,
                                accentColor = Emerald500,
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                title = "Dépenses",
                                value = state.formatMoney(totalExpenses),
                                subtitle = "${state.expenses.size} écritures",
                                icon = Icons.Rounded.TrendingDown,
                                accentColor = Crimson500,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        SejouraCard {
                            Text("Bénéfice net d'exploitation", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                state.formatMoney(netProfit),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (netProfit >= 0) ext.success else ext.danger
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Répartition par moyen de paiement", style = MaterialTheme.typography.labelLarge, color = ext.textMuted)
                            Spacer(Modifier.height(8.dp))
                            val byCash = state.payments.filter { it.paymentMethod == "cash" && it.amount > 0 }.sumOf { it.amount }
                            val byMoMo = state.payments.filter { it.paymentMethod == "mobile_money" && it.amount > 0 }.sumOf { it.amount }
                            val byOther = state.payments.filter { it.paymentMethod !in listOf("cash", "mobile_money") && it.amount > 0 }.sumOf { it.amount }
                            PaymentBreakdownRow("Espèces", state.formatMoney(byCash))
                            PaymentBreakdownRow("Mobile Money (Wave / Orange / MTN)", state.formatMoney(byMoMo))
                            PaymentBreakdownRow("Virement / Pi-SPI", state.formatMoney(byOther))
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.invoices, key = { it.id }) { inv ->
                        SejouraCard(onClick = { selectedInvoice = inv }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${inv.invoiceNumber} · ${inv.clientName}", style = MaterialTheme.typography.titleMedium)
                                    Text("Chambre ${inv.roomNumber} · ${inv.issuedDate}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(state.formatMoney(inv.totalAmount), style = MaterialTheme.typography.titleSmall)
                                    PaymentStatusBadge(inv.status)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.expenses, key = { it.id }) { exp ->
                            SejouraCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.description, style = MaterialTheme.typography.titleSmall)
                                        Text("${expenseCategoryLabel(exp.category)} · ${exp.expenseDate}", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(state.formatMoney(exp.amount), style = MaterialTheme.typography.titleSmall, color = ext.danger)
                                        IconButton(onClick = { onDeleteExpense(exp) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer", tint = ext.textMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = { showAddExpense = true },
                        containerColor = ext.gold,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("add_expense_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Ajouter une dépense")
                    }
                }
            }
            3 -> {
                val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.auditLogs, key = { it.id }) { log ->
                        SejouraCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(timeFmt.format(Date(log.createdAtEpoch)), style = MaterialTheme.typography.labelSmall, color = ext.textSubtle)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Par ${log.actorName} · ${log.action}", style = MaterialTheme.typography.labelSmall, color = ext.gold)
                        }
                    }
                }
            }
        }
    }

    selectedInvoice?.let { inv ->
        AlertDialog(
            onDismissRequest = { selectedInvoice = null },
            title = { Text("Facture ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Client : ${inv.clientName}")
                    Text("Chambre : ${inv.roomNumber}")
                    Text("Date d'émission : ${inv.issuedDate}")
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sous-total")
                        Text(state.formatMoney(inv.subtotal))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Taxe de séjour")
                        Text(state.formatMoney(inv.taxAmount))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total TTC", fontWeight = FontWeight.Bold)
                        Text(state.formatMoney(inv.totalAmount), fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Montant réglé", color = ext.success)
                        Text(state.formatMoney(inv.amountPaid), color = ext.success)
                    }
                }
            },
            confirmButton = { Button(onClick = { selectedInvoice = null }) { Text("Fermer") } }
        )
    }

    if (showAddExpense && state.accommodations.isNotEmpty()) {
        var desc by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("supplies") }
        val accId = state.prefs.activeAccommodationId ?: state.accommodations.first().id

        AlertDialog(
            onDismissRequest = { showAddExpense = false },
            title = { Text("Nouvelle dépense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Libellé *") }, singleLine = true)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter { c -> c.isDigit() } }, label = { Text("Montant (FCFA) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Text("Catégorie", style = MaterialTheme.typography.labelMedium)
                    Column {
                        listOf("salaries", "utilities", "maintenance", "supplies", "marketing", "other").chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(expenseCategoryLabel(cat)) }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = desc.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        onAddExpense(accId, category, desc.trim(), amountText.toLongOrNull() ?: 0L, LocalDate.now().toString())
                        showAddExpense = false
                    }
                ) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { showAddExpense = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun PaymentBreakdownRow(label: String, amount: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(amount, style = MaterialTheme.typography.titleSmall)
    }
}
