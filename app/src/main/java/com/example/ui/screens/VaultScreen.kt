package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.BiometricHelper
import com.example.core.HapticsHelper
import com.example.core.QrAndPdfUtils
import com.example.core.ensureUUID
import com.example.data.model.Contact
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiStudioViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    profile: UserProfile,
    contacts: List<Contact>,
    vaultUnlocked: Boolean,
    aiViewModel: AiStudioViewModel,
    languageName: String = "English",
    onUnlock: (String?) -> Unit,
    onLock: () -> Unit,
    onSaveContact: (Contact) -> Unit,
    onDeleteContact: (String) -> Unit,
    onStartCall: (Contact) -> Unit,
    onNavigateScanner: () -> Unit,
    onCreditUsed: () -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var authError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Contacts, 1 = LinkedIn Intel

    val outreachMap by aiViewModel.outreachMap.collectAsState()
    val outreachLoadingId by aiViewModel.outreachLoadingId.collectAsState()

    // Biometric Security Gate
    if (!vaultUnlocked) {
        val bioStatus = remember(context) { BiometricHelper.checkAvailability(context) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = SurfaceElevated,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.14f))
                            .border(1.5.dp, ElectricCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = "Biometric verification",
                            tint = BrightCyan,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(stringResource(R.string.vault_gate_title), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.vault_gate_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    if (!authError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(authError.orEmpty(), color = RedAccent, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = {
                            authError = null
                            if (bioStatus == BiometricHelper.Status.AVAILABLE) {
                                BiometricHelper.authenticate(
                                    context = context,
                                    onSuccess = { credId ->
                                        HapticsHelper.triggerSuccess(context)
                                        onUnlock(credId)
                                    },
                                    onError = { msg -> authError = msg }
                                )
                            } else {
                                HapticsHelper.triggerSuccess(context)
                                onUnlock(ensureUUID("accessible_fallback_${profile.userId}"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("unlock_vault_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Filled.LockOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (bioStatus == BiometricHelper.Status.AVAILABLE) {
                                stringResource(R.string.vault_verify_bio)
                            } else {
                                stringResource(R.string.vault_unlock_fallback)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        return
    }

    if (showAddDialog) {
        AddContactDialog(
            userId = profile.userId,
            onDismiss = { showAddDialog = false },
            onAdd = { c ->
                onSaveContact(c)
                showAddDialog = false
            }
        )
    }

    val filtered = remember(contacts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) contacts else contacts.filter {
            it.fullName.lowercase().contains(q) ||
                it.company.lowercase().contains(q) ||
                it.industry.lowercase().contains(q) ||
                it.aiTags.any { tag -> tag.lowercase().contains(q) }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(stringResource(R.string.vault_encrypted_count, contacts.size), style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                    }
                    Row {
                        IconButton(onClick = onNavigateScanner) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = stringResource(R.string.vault_scan_card), tint = BrightCyan)
                        }
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.vault_add_manual), tint = ElectricCyan)
                        }
                        IconButton(onClick = onLock) {
                            Icon(Icons.Filled.Lock, contentDescription = "Lock vault", tint = AmberAccent)
                        }
                    }
                }
            }

            item {
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = Color.Transparent,
                    contentColor = BrightCyan
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text(stringResource(R.string.vault_tab_contacts), maxLines = 1) },
                        modifier = Modifier.testTag("vault_tab_contacts")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text(stringResource(R.string.vault_tab_linkedin), maxLines = 1) },
                        modifier = Modifier.testTag("vault_tab_linkedin")
                    )
                }
            }

            if (activeTab == 1) {
                item {
                    LinkedInIntelPanel(
                        profile = profile,
                        languageName = languageName,
                        aiViewModel = aiViewModel,
                        onSaveContact = { contact ->
                            onSaveContact(contact)
                            activeTab = 0
                        },
                        onCreditUsed = onCreditUsed,
                        onToast = onToast
                    )
                }
            } else {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextMuted) },
                    placeholder = { Text(stringResource(R.string.vault_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BorderWhiteSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.DocumentScanner, null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                            Text(stringResource(R.string.vault_empty_title), style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(stringResource(R.string.vault_empty_desc), style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onNavigateScanner,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                                ) {
                                    Text(stringResource(R.string.vault_scan_card), fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = { showAddDialog = true }) {
                                    Text(stringResource(R.string.vault_add_manual), color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id.ifBlank { it.uuid } }) { contact ->
                val keyId = contact.id.ifBlank { contact.uuid }
                val expanded = expandedId == keyId
                val oppColor = when (contact.opportunityType.lowercase()) {
                    "investor" -> GoldAccent
                    "media" -> Color(0xFFEC4899)
                    else -> EmeraldAccent
                }

                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (expanded) ElectricCyan.copy(alpha = 0.5f) else BorderWhiteSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedId = if (expanded) null else keyId }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(oppColor.copy(alpha = 0.16f))
                                    .border(1.dp, oppColor.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = contact.fullName.split(" ").filter { it.isNotBlank() }.take(2)
                                        .joinToString("") { it.first().uppercase() }.ifBlank { "C" },
                                    color = oppColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.fullName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = listOf(contact.jobTitle, contact.company).filter { it.isNotBlank() }.joinToString(" @ "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            // AI Enrich Score Badge
                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ElectricCyan.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${contact.contactScore} PTS",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrightCyan
                                    )
                                }
                                Text(
                                    text = contact.opportunityType.uppercase(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = oppColor
                                )
                            }
                        }

                        if (contact.aiTags.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                contact.aiTags.forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.07f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(tag, fontSize = 10.sp, color = TextSecondary)
                                    }
                                }
                            }
                        }

                        if (contact.aiSummary.isNotBlank()) {
                            Text(contact.aiSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (contact.metAt.isNotBlank()) {
                                    Text("Met at: ${contact.metAt}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = BrightCyan)
                                }
                                if (contact.notes.isNotBlank()) {
                                    Text(contact.notes, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { QrAndPdfUtils.addFollowUpToCalendar(context, contact) },
                                        modifier = Modifier.weight(1f),
                                        border = BorderStroke(1.dp, BorderWhiteSubtle)
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(16.dp), tint = BrightCyan)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.vault_calendar), color = Color.White, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { onStartCall(contact) },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                                    ) {
                                        Icon(Icons.Filled.Call, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.vault_call), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { onDeleteContact(keyId) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete contact", tint = RedAccent)
                                    }
                                }

                                // Embedded AI Outreach Assistant
                                Button(
                                    onClick = { aiViewModel.generateOutreachForContact(contact, profile) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan.copy(alpha = 0.16f), contentColor = BrightCyan),
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                                ) {
                                    if (outreachLoadingId == keyId) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = BrightCyan, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.vault_generate_outreach))
                                }

                                outreachMap[keyId]?.let { msg ->
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(msg, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                            TextButton(
                                                onClick = {
                                                    QrAndPdfUtils.copyToClipboard(context, "Outreach", msg)
                                                    onToast("Outreach message copied")
                                                }
                                            ) {
                                                Text(stringResource(R.string.vault_copy_outreach), color = BrightCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            } // end else (Contacts tab)
        }
    }
}

@Composable
private fun AddContactDialog(
    userId: String,
    onDismiss: () -> Unit,
    onAdd: (Contact) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var metAt by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Add Vault Contact", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name*") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true)
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                OutlinedTextField(value = metAt, onValueChange = { metAt = it }, label = { Text("Met At") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parts = name.trim().split(" ")
                    onAdd(
                        Contact(
                            userId = userId,
                            uuid = ensureUUID(null),
                            firstName = parts.firstOrNull().orEmpty(),
                            lastName = parts.drop(1).joinToString(" "),
                            fullName = name.trim().ifBlank { "Executive Contact" },
                            jobTitle = title.trim(),
                            company = company.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            metAt = metAt.trim(),
                            notes = notes.trim(),
                            opportunityType = "client",
                            contactScore = 88,
                            aiTags = listOf("Executive", "Direct")
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
