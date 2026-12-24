package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.QrAndPdfUtils
import com.example.data.model.UserProfile
import com.example.ui.components.CardPreview
import com.example.ui.components.QrCodeDialog
import com.example.ui.components.ShareSheetDialog
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun MyCardsScreen(
    profile: UserProfile,
    onSaveProfile: (UserProfile) -> Unit,
    onNavigate: (String) -> Unit
) {
    var editing by remember { mutableStateOf(false) }
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var jobTitle by remember(profile.jobTitle) { mutableStateOf(profile.jobTitle) }
    var company by remember(profile.company) { mutableStateOf(profile.company) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var showShare by remember { mutableStateOf(false) }

    if (showShare) ShareSheetDialog(profile = profile, onDismiss = { showShare = false })

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("My Cards", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text("MANAGE DIGITAL IDENTITIES", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            }

            item {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.DragIndicator, contentDescription = "Primary card", tint = TextMuted)
                                Text("PRIMARY CARD", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                            }
                            Row {
                                IconButton(onClick = { editing = !editing }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Inline edit", tint = ElectricCyan)
                                }
                                IconButton(onClick = { showShare = true }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share card", tint = Color.White)
                                }
                            }
                        }

                        CardPreview(profile = profile, compact = true, showActiveBadge = true)

                        AnimatedVisibility(visible = editing) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("Job Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                Button(
                                    onClick = {
                                        onSaveProfile(
                                            profile.copy(
                                                fullName = fullName.trim(),
                                                jobTitle = jobTitle.trim(),
                                                company = company.trim(),
                                                email = email.trim()
                                            )
                                        )
                                        editing = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                                ) {
                                    Text("Sync Card Identity", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onNavigate("card_builder") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Filled.Palette, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Design", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate("card_view") },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderWhiteSubtle)
                            ) {
                                Icon(Icons.Filled.QrCode2, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Public View", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Create Another Card dashed Pro CTA
            item {
                Surface(
                    onClick = { onNavigate("pricing") },
                    color = GoldAccent.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Create Another Card", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Launch role-specific cards for investing, speaking, or consulting.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Text("PRO", fontFamily = JetBrainsMonoFontFamily, color = GoldAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CardViewScreen(profile: UserProfile) {
    val context = LocalContext.current
    val cardUrl = "https://neuronetworks.app/card/${profile.uuid}"
    val qrBitmap = remember(cardUrl) { QrAndPdfUtils.generateQrBitmap(cardUrl, 512) }
    var showQr by remember { mutableStateOf(false) }

    if (showQr) QrCodeDialog(profile = profile, onDismiss = { showQr = false })

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text("Public Card View", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text("SHAREABLE EXECUTIVE PROFILE", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            }
            item { CardPreview(profile = profile) }
            item {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White)
                                .padding(12.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Large shareable QR code",
                                modifier = Modifier.size(190.dp)
                            )
                        }
                        Text(cardUrl, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = BrightCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { QrAndPdfUtils.copyToClipboard(context, "Card Link", cardUrl) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderWhiteSubtle)
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = { QrAndPdfUtils.shareEmail(context, subject = "${profile.fullName} — Digital Card", body = cardUrl) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderWhiteSubtle)
                            ) {
                                Icon(Icons.Filled.Email, null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Email", color = Color.White)
                            }
                            Button(
                                onClick = { showQr = true },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                            ) {
                                Text("Zoom QR", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
