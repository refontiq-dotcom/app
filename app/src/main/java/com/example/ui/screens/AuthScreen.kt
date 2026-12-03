package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StaffEntity
import com.example.ui.components.SejouraCard
import com.example.ui.components.roleLabel
import com.example.ui.state.SejouraUiState
import com.example.ui.theme.LocalSejouraColors
import com.example.ui.theme.SejouraGold
import com.example.ui.theme.SejouraNavy

@Composable
fun AuthScreen(
    state: SejouraUiState,
    onManagerLogin: (email: String, companyName: String?) -> Unit,
    onStaffPinLogin: (phoneDigits: String, pin: String) -> StaffEntity?,
    onQuickStaffSwitch: (StaffEntity) -> Unit,
    onOpenGuestPortal: () -> Unit,
    onToggleTheme: (Boolean) -> Unit
) {
    val ext = LocalSejouraColors.current
    var authTab by remember { mutableIntStateOf(0) } // 0 = Gérant, 1 = Staff PIN
    var isSignUp by remember { mutableStateOf(false) }

    // Manager form
    var email by remember { mutableStateOf("moussa.kone@sejoura.com") }
    var password by remember { mutableStateOf("Sejoura2026!") }
    var companyName by remember { mutableStateOf(state.prefs.companyName) }
    var showPassword by remember { mutableStateOf(false) }
    var managerError by remember { mutableStateOf<String?>(null) }

    // Staff PIN form
    var dialCode by remember { mutableStateOf("+225") }
    var phoneDigits by remember { mutableStateOf("0711223344") }
    var pinCode by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val dialCodes = listOf("+225", "+221", "+223", "+226", "+228", "+229", "+237", "+224")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_residence),
                contentDescription = "Résidence Séjoura",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                SejouraNavy.copy(alpha = 0.55f),
                                SejouraNavy.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = "Logo Séjoura",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column {
                        Text(
                            "Séjoura",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            "by Refontiq · UMOA",
                            style = MaterialTheme.typography.labelSmall,
                            color = SejouraGold
                        )
                    }
                }
                IconButton(
                    onClick = { onToggleTheme(!state.prefs.darkTheme) },
                    modifier = Modifier.testTag("auth_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (state.prefs.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Changer de thème",
                        tint = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SejouraGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SejouraGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        "Solution tout-en-un hôtels & résidences",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    "La gestion simple de vos résidences et hôtels",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Selector: Manager vs Staff PIN
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = authTab == 0,
                    onClick = { authTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = { Icon(Icons.Rounded.BusinessCenter, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_manager_auth")
                ) {
                    Text("Espace Gérant")
                }
                SegmentedButton(
                    selected = authTab == 1,
                    onClick = { authTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = { Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_staff_pin")
                ) {
                    Text("Portail Staff PIN")
                }
            }

            if (authTab == 0) {
                SejouraCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isSignUp) "Créer un compte" else "Connexion Gérant",
                            style = MaterialTheme.typography.titleLarge
                        )
                        TextButton(onClick = { isSignUp = !isSignUp; managerError = null }) {
                            Text(if (isSignUp) "Déjà inscrit ?" else "Inscription")
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    if (isSignUp) {
                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it },
                            label = { Text("Nom de l'établissement / groupe") },
                            leadingIcon = { Icon(Icons.Rounded.Apartment, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; managerError = null },
                        label = { Text("Email professionnel") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manager_email_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; managerError = null },
                        label = { Text("Mot de passe") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Afficher le mot de passe"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manager_password_input")
                    )

                    if (managerError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(managerError!!, color = ext.danger, style = MaterialTheme.typography.bodySmall)
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (!email.contains("@")) {
                                managerError = "Adresse e-mail invalide."
                            } else if (password.length < 6) {
                                managerError = "Le mot de passe doit comporter au moins 6 caractères."
                            } else {
                                onManagerLogin(email, if (isSignUp) companyName else null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        Text(if (isSignUp) "Créer mon espace (30j gratuits)" else "Se connecter")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "30 jours d'essai gratuit · Sans carte bancaire · Conforme UMOA",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textSubtle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                SejouraCard {
                    Text("Connexion Employé par PIN", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Saisissez votre numéro et votre code secret à 4 chiffres.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { expanded = true }) {
                                Text(dialCode)
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                dialCodes.forEach { code ->
                                    DropdownMenuItem(
                                        text = { Text(code) },
                                        onClick = { dialCode = code; expanded = false }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = phoneDigits,
                            onValueChange = { v -> phoneDigits = v.filter { it.isDigit() }.take(10); pinError = null },
                            label = { Text("Téléphone") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("staff_phone_input")
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    // 4 PIN Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { idx ->
                            val filled = idx < pinCode.length
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) ext.gold else MaterialTheme.colorScheme.outline)
                            )
                        }
                    }

                    if (pinError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            pinError!!,
                            color = ext.danger,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "⌫"))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { key ->
                                    FilledTonalButton(
                                        onClick = {
                                            pinError = null
                                            when (key) {
                                                "C" -> pinCode = ""
                                                "⌫" -> if (pinCode.isNotEmpty()) pinCode = pinCode.dropLast(1)
                                                else -> if (pinCode.length < 4) {
                                                    val next = pinCode + key
                                                    pinCode = next
                                                    if (next.length == 4) {
                                                        val ok = onStaffPinLogin(phoneDigits, next)
                                                        if (ok == null) {
                                                            pinError = "Numéro ou code PIN incorrect."
                                                            pinCode = ""
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text(key, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Role Access (for instant testing across Admin / Réceptionniste / Ménagère)
            SejouraCard {
                Text("Accès rapide par profil", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Explorez l'application selon chaque rôle métier :",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.staff.take(4).forEach { member ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQuickStaffSwitch(member) }
                                .testTag("quick_role_${member.role}"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(member.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${roleLabel(member.role)} · PIN ${member.pinCode}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted
                                    )
                                }
                                Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = ext.gold)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenGuestPortal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_guest_portal_from_auth")
                    ) {
                        Icon(Icons.Rounded.RoomService, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Aperçu Portail Client (/stay)")
                    }
                }
            }

            Spacer(Modifier.navigationBarsPadding())
        }
    }
}
