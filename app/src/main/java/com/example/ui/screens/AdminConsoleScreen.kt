package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.QrAndPdfUtils
import com.example.data.model.AppConfig
import com.example.data.model.AuditLog
import com.example.data.model.Contact
import com.example.data.model.Note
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

@Composable
fun AdminConsoleScreen(
    currentProfile: UserProfile,
    users: List<UserProfile>,
    contacts: List<Contact>,
    notes: List<Note>,
    logs: List<AuditLog>,
    config: AppConfig,
    onUpdateUser: (String, String, String) -> Unit,
    onSendBroadcast: (String, String, String) -> Unit,
    onUpdateConfig: (Boolean, String, Boolean) -> Unit
) {
    if (!currentProfile.isAdmin) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Access Denied", style = MaterialTheme.typography.headlineMedium, color = RedAccent)
            Text("Super Admin privileges are required for this console.", color = TextSecondary)
        }
        return
    }

    val context = LocalContext.current
    val tabs = listOf("Health", "Analytics", "Users", "Data", "Broadcast", "Settings", "Logs")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.AdminPanelSettings, null, tint = AmberAccent, modifier = Modifier.size(28.dp))
            Column {
                Text("Super Admin Console", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("GOVERNANCE • TELEMETRY • RBAC", style = MaterialTheme.typography.labelMedium, color = AmberAccent)
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent, contentColor = AmberAccent, edgePadding = 12.dp) {
            tabs.forEachIndexed { i, title ->
                Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = { Text(title) })
            }
        }

        when (selectedTab) {
            0 -> AdminHealthTab(users.size, logs.size)
            1 -> AdminAnalyticsTab(users, contacts.size, notes.size)
            2 -> AdminUsersTab(users, onUpdateUser) { link -> QrAndPdfUtils.copyToClipboard(context, "Invite Link", link) }
            3 -> AdminDataTab(users, contacts, notes)
            4 -> AdminBroadcastTab(onSendBroadcast)
            5 -> AdminSettingsTab(config, onUpdateConfig)
            6 -> AdminLogsTab(logs)
        }
    }
}

@Composable
private fun AdminHealthTab(userCount: Int, logCount: Int) {
    val latencyPoints = listOf(42f, 38f, 44f, 36f, 40f, 33f, 37f, 31f)
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiTile("AVG LATENCY", "37ms", EmeraldAccent, Modifier.weight(1f))
                KpiTile("POOL LOAD", "24%", BrightCyan, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiTile("ACTIVE DOCS", "$userCount", ElectricCyan, Modifier.weight(1f))
                KpiTile("AUDIT EVENTS", "$logCount", GoldAccent, Modifier.weight(1f))
            }
        }
        item {
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("REALTIME LATENCY TELEMETRY", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val path = Path()
                        latencyPoints.forEachIndexed { idx, v ->
                            val x = idx * (size.width / (latencyPoints.size - 1))
                            val y = size.height - ((v / 60f) * size.height)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            drawCircle(BrightCyan, radius = 5f, center = Offset(x, y))
                        }
                        drawPath(path, color = ElectricCyan, style = Stroke(width = 4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAnalyticsTab(users: List<UserProfile>, contactsCount: Int, notesCount: Int) {
    var span by remember { mutableStateOf("30d") }
    val activeUsers = users.count { it.status == "Active" }
    val estMrr = activeUsers * 49
    val meanContacts = if (users.isNotEmpty()) contactsCount.toFloat() / users.size else 0f

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7d", "30d", "90d").forEach { s ->
                    FilterChip(selected = span == s, onClick = { span = s }, label = { Text(s) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiTile("EST. MRR", "$$estMrr", GoldAccent, Modifier.weight(1f))
                KpiTile("EXCHANGES", "$contactsCount", EmeraldAccent, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiTile("AI NOTES", "$notesCount", BrightCyan, Modifier.weight(1f))
                KpiTile("MEAN/CARD", "%.1f".format(meanContacts), ElectricCyan, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    users: List<UserProfile>,
    onUpdateUser: (String, String, String) -> Unit,
    onCopyInvite: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(users, query) {
        if (query.isBlank()) users else users.filter {
            it.fullName.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true)
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search users...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BorderWhiteSubtle), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(u.email, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextMuted)
                        }
                        Text(u.status.uppercase(), fontSize = 10.sp, color = if (u.isSuspended) RedAccent else EmeraldAccent, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = u.status == "Active",
                            onClick = { onUpdateUser(u.userId, u.role, if (u.status == "Active") "Suspended" else "Active") },
                            label = { Text(if (u.status == "Active") "Suspend" else "Activate", fontSize = 10.sp) }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onCopyInvite("https://neuronetworks.app/invite/${u.uuid}") },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(14.dp)) },
                            label = { Text("Invite Link", fontSize = 10.sp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDataTab(users: List<UserProfile>, contacts: List<Contact>, notes: List<Note>) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Profiles (${users.size})", "Contacts (${contacts.size})", "Notes (${notes.size})").forEachIndexed { idx, label ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label, fontSize = 11.sp) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (subTab) {
                0 -> items(users) { u ->
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${u.fullName} • ${u.role}", color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
                1 -> items(contacts) { c ->
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${c.fullName} @ ${c.company}", color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
                else -> items(notes) { n ->
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("${n.title}: ${n.content.take(80)}", color = Color.White, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBroadcastTab(onSendBroadcast: (String, String, String) -> Unit) {
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("normal") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Announcement Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Announcement Body") }, modifier = Modifier.fillMaxWidth(), minLines = 4)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("normal", "urgent").forEach { p ->
                FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.uppercase()) })
            }
        }
        Button(
            onClick = {
                onSendBroadcast(subject, body, priority)
                subject = ""
                body = ""
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberAccent, contentColor = Color.Black)
        ) {
            Icon(Icons.Filled.Campaign, null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Dispatch Realtime Broadcast", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminSettingsTab(config: AppConfig, onUpdateConfig: (Boolean, String, Boolean) -> Unit) {
    var signups by remember(config.signupsEnabled) { mutableStateOf(config.signupsEnabled) }
    var maintenance by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var speed by remember(config.copilotSpeed) { mutableStateOf(config.copilotSpeed) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Signups Enabled", color = Color.White)
                    Switch(checked = signups, onCheckedChange = { signups = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode (Non-Admins)", color = AmberAccent)
                    Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                }
                Text("Copilot Speed", color = TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("fast", "balanced", "deep").forEach { sp ->
                        FilterChip(selected = speed == sp, onClick = { speed = sp }, label = { Text(sp.uppercase()) })
                    }
                }
                Button(
                    onClick = { onUpdateConfig(signups, speed, maintenance) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                ) { Text("Save Global Settings", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun AdminLogsTab(logs: List<AuditLog>) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(logs, filter) {
        if (filter == "ALL") logs else logs.filter { it.level == filter }
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("ALL", "INFO", "SECURITY", "PERFORMANCE", "BROADCAST")) { lvl ->
                FilterChip(selected = filter == lvl, onClick = { filter = lvl }, label = { Text(lvl, fontSize = 10.sp) })
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id.ifBlank { "${it.action}_${it.details.hashCode()}" } }) { log ->
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BorderWhiteSubtle), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${log.level} • ${log.action}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = if (log.level == "SECURITY") AmberAccent else BrightCyan)
                        Text(log.details, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
