package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.HapticsHelper
import com.example.core.ensureUUID
import com.example.data.model.Contact
import com.example.data.model.ProximitySession
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProximityAlertsScreen(
    currentUserId: String,
    sessions: List<ProximitySession>,
    onPublishBroadcast: (Boolean) -> Unit,
    onConnectContact: (Contact) -> Unit
) {
    val context = LocalContext.current
    var radiusMeters by remember { mutableFloatStateOf(800f) }
    var autoConnect by remember { mutableStateOf(false) }
    var alertOnMatch by remember { mutableStateOf(true) }
    var scanningActive by remember { mutableStateOf(true) }
    var connectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val peers = remember(sessions, currentUserId, radiusMeters) {
        sessions.filter { it.userId != currentUserId && it.distanceMeters <= radiusMeters.toInt() }
    }
    val highMatchCount = peers.count { it.matchScore >= 85 }

    val anim = rememberInfiniteTransition(label = "radar")
    val angle by anim.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "ra")
    val pulse by anim.animateFloat(0.2f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "rp")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Proximity Alerts", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text("LOCAL RADAR DISCOVERY", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            scanningActive = !scanningActive
                            onPublishBroadcast(scanningActive)
                        },
                        border = BorderStroke(1.dp, if (scanningActive) EmeraldAccent else BorderWhiteSubtle)
                    ) {
                        Icon(if (scanningActive) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp), tint = if (scanningActive) EmeraldAccent else Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (scanningActive) "Pause" else "Resume", color = if (scanningActive) EmeraldAccent else Color.White)
                    }
                }
            }

            // KPIs + Animated Radar Canvas
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Canvas(modifier = Modifier.size(56.dp)) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = size.minDimension / 2f
                                drawCircle(ElectricCyan.copy(alpha = 0.2f), radius = r, center = c, style = Stroke(2f))
                                drawCircle(ElectricCyan.copy(alpha = 0.15f), radius = r * 0.6f, center = c, style = Stroke(1.5f))
                                if (scanningActive) {
                                    drawCircle(EmeraldAccent.copy(alpha = (1f - pulse) * 0.55f), radius = r * pulse, center = c, style = Stroke(2f))
                                    val tip = Offset(c.x + cos(angle) * r, c.y + sin(angle) * r)
                                    drawLine(BrightCyan, c, tip, strokeWidth = 2.5f)
                                }
                                drawCircle(BrightCyan, radius = 4f, center = c)
                            }
                            Column {
                                Text("NEARBY", style = MaterialTheme.typography.labelMedium, color = TextMuted, fontSize = 9.sp)
                                Text(peers.size.toString(), fontFamily = JetBrainsMonoFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = BrightCyan)
                            }
                        }
                    }
                    KpiTile("HIGH MATCH", highMatchCount.toString(), GoldAccent, Modifier.weight(0.7f))
                }
            }

            // Discovery Settings
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("DISCOVERY SETTINGS", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Radar Radius", color = Color.White)
                            Text("${radiusMeters.toInt()}m", fontFamily = JetBrainsMonoFontFamily, color = BrightCyan)
                        }
                        Slider(
                            value = radiusMeters,
                            onValueChange = { radiusMeters = it },
                            valueRange = 100f..2000f,
                            steps = 18,
                            colors = SliderDefaults.colors(thumbColor = BrightCyan, activeTrackColor = ElectricCyan)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Auto-Connect Verified Peers", color = TextSecondary)
                            Switch(checked = autoConnect, onCheckedChange = { autoConnect = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Alert on High Match (≥85%)", color = TextSecondary)
                            Switch(checked = alertOnMatch, onCheckedChange = { alertOnMatch = it })
                        }
                    }
                }
            }

            item { Text("DETECTED NETWORK", style = MaterialTheme.typography.labelMedium, color = EmeraldAccent) }

            if (peers.isEmpty()) {
                item {
                    Surface(color = SurfaceElevated, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BorderWhiteSubtle), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Radar, null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                            Text("No active peers within ${radiusMeters.toInt()}m yet.", color = Color.White)
                            Text("Publish your session to appear on other executives' radar.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            items(peers, key = { it.userId }) { peer ->
                val connected = connectedIds.contains(peer.userId)
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(listOf(peer.jobTitle, peer.company).filter { it.isNotBlank() }.joinToString(" @ "), color = TextSecondary, fontSize = 12.sp)
                            Text("${peer.distanceMeters}m • ${peer.matchScore}% AI Match", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = EmeraldAccent)
                        }
                        Button(
                            onClick = {
                                if (!connected) {
                                    HapticsHelper.triggerSuccess(context)
                                    connectedIds = connectedIds + peer.userId
                                    val parts = peer.displayName.split(" ")
                                    onConnectContact(
                                        Contact(
                                            userId = currentUserId,
                                            uuid = ensureUUID("prox_${peer.userId}"),
                                            firstName = parts.firstOrNull().orEmpty(),
                                            lastName = parts.drop(1).joinToString(" "),
                                            fullName = peer.displayName,
                                            jobTitle = peer.jobTitle,
                                            company = peer.company,
                                            industry = peer.industry,
                                            contactScore = peer.matchScore,
                                            opportunityType = "client",
                                            metAt = "Proximity Radar (${peer.distanceMeters}m)",
                                            aiTags = listOf("Proximity", "Verified")
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (connected) EmeraldAccent.copy(alpha = 0.2f) else ElectricCyan,
                                contentColor = if (connected) EmeraldAccent else Color.Black
                            )
                        ) {
                            Text(if (connected) "Connected" else "Connect", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
