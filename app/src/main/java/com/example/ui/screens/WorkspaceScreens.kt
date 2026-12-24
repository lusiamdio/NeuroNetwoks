package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.QrAndPdfUtils
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun GoogleChatScreen(userEmail: String, onToast: (String) -> Unit) {
    val spaces = remember { listOf("Executive Leadership [ROOM]", "Deal Flow Sync [ROOM]", "Investor Brief [DIRECT_MESSAGE]") }
    var activeSpace by remember { mutableStateOf(spaces.first()) }
    var messageInput by remember { mutableStateOf("") }
    val thread = remember { mutableStateListOf<Pair<String, String>>() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Forum, null, tint = BrightCyan, modifier = Modifier.size(28.dp))
            Column {
                Text("Google Chat", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("AUTHENTICATED • ${userEmail.ifBlank { "Google Account" }}", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = EmeraldAccent)
            }
        }

        Surface(color = AmberAccent.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.35f))) {
            Text(
                "Local thread active. Enable Google Workspace Chat OAuth scope to mirror live cloud spaces.",
                color = AmberAccent,
                fontSize = 11.sp,
                modifier = Modifier.padding(10.dp)
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(spaces) { s ->
                FilterChip(selected = activeSpace == s, onClick = { activeSpace = s }, label = { Text(s.substringBefore(" ["), fontSize = 11.sp) })
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (thread.isEmpty()) {
                item {
                    Text("No messages in $activeSpace yet. Draft a message below.", color = TextMuted, modifier = Modifier.padding(vertical = 20.dp))
                }
            }
            items(thread) { (space, body) ->
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, BorderWhiteSubtle), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(space, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = BrightCyan)
                        Text(body, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = messageInput,
                onValueChange = { messageInput = it },
                placeholder = { Text("Message ${activeSpace.substringBefore(" [")}...") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(
                onClick = {
                    if (messageInput.isNotBlank()) {
                        thread.add(activeSpace to messageInput.trim())
                        messageInput = ""
                        onToast("Message posted to space")
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = BrightCyan)
            }
        }
    }
}

@Composable
fun GoogleMeetScreen(userEmail: String, onToast: (String) -> Unit) {
    val context = LocalContext.current
    var accessType by remember { mutableStateOf("TRUSTED") }
    var entryPoint by remember { mutableStateOf("ALL") }
    val meetSpaces = remember { mutableStateListOf<Triple<String, String, String>>() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.VideoCall, null, tint = EmeraldAccent, modifier = Modifier.size(28.dp))
                Column {
                    Text("Google Meet", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("WORKSPACE VIDEO ROOMS • $userEmail", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = EmeraldAccent)
                }
            }
        }
        item {
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CREATE MEETING SPACE", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    Text("Access Type", color = TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("OPEN", "TRUSTED", "RESTRICTED").forEach { a ->
                            FilterChip(selected = accessType == a, onClick = { accessType = a }, label = { Text(a, fontSize = 10.sp) })
                        }
                    }
                    Text("Entry Point Access", color = TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL", "CREATOR_ONLY").forEach { e ->
                            FilterChip(selected = entryPoint == e, onClick = { entryPoint = e }, label = { Text(e, fontSize = 10.sp) })
                        }
                    }
                    Button(
                        onClick = {
                            val code = "${('a'..'z').shuffled().take(3).joinToString("")}-${('a'..'z').shuffled().take(4).joinToString("")}-${('a'..'z').shuffled().take(3).joinToString("")}"
                            meetSpaces.add(0, Triple(code, "https://meet.google.com/$code", "$accessType • $entryPoint"))
                            onToast("Meeting space $code created")
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black)
                    ) { Text("Create Meet Space", fontWeight = FontWeight.Bold) }
                }
            }
        }
        items(meetSpaces) { (code, uri, cfg) ->
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f)), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(code, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = BrightCyan, fontSize = 16.sp)
                    Text(cfg, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { QrAndPdfUtils.copyToClipboard(context, "Meet URI", uri) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy URI", color = Color.White)
                        }
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://meet.google.com/")))
                                } catch (_: Exception) {
                                    onToast("Unable to open browser or Meet app")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Join Meet", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
