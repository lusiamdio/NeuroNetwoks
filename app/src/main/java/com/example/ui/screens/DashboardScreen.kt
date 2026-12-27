package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.HapticsHelper
import com.example.core.QrAndPdfUtils
import com.example.data.model.ProximitySession
import com.example.data.model.UserProfile
import com.example.ui.components.CardPreview
import com.example.ui.components.QrCodeDialog
import com.example.ui.components.ShareSheetDialog
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    profile: UserProfile,
    contactsCount: Int,
    proximityCount: Int,
    onNavigate: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var showQrDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val cardUrl = "https://neuronetworks.app/card/${profile.uuid}"
    val views = profile.profileViews
    val saves = profile.cardSaves
    val convPct = if (views > 0) ((saves.toFloat() / views.toFloat()) * 100f) else 0f

    if (showQrDialog) {
        QrCodeDialog(profile = profile, onDismiss = { showQrDialog = false })
    }
    if (showShareDialog) {
        ShareSheetDialog(profile = profile, onDismiss = { showShareDialog = false })
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(stringResource(R.string.dash_my_profile), style = MaterialTheme.typography.displaySmall, color = Color.White)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GoldAccent.copy(alpha = 0.16f))
                                    .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = profile.plan.uppercase(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = GoldAccent
                                )
                            }
                        }
                        Text(
                            text = "ACTIVE CARD • ${profile.template.replace("_", " ").uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }

                    Button(
                        onClick = {
                            HapticsHelper.triggerSuccess(context)
                            val res = QrAndPdfUtils.exportCardAsPdfAndShare(context, profile)
                            if (res.isSuccess) {
                                onToast("PDF exported & ready to share")
                            } else {
                                onToast("PDF export failed: ${res.exceptionOrNull()?.localizedMessage}")
                            }
                        },
                        modifier = Modifier.testTag("download_pdf_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan.copy(alpha = 0.16f),
                            contentColor = BrightCyan
                        ),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dash_pdf), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Live Card Preview
            item {
                CardPreview(
                    profile = profile,
                    showActiveBadge = true,
                    modifier = Modifier.clickable { onNavigate("card_builder") }
                )
            }

            // 2x2 Quick Action Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionCard(
                            icon = Icons.Filled.ContentCopy,
                            title = stringResource(R.string.dash_copy_link),
                            subtitle = stringResource(R.string.dash_card_url),
                            accent = ElectricCyan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_copy_link")
                        ) {
                            HapticsHelper.triggerTap(context)
                            QrAndPdfUtils.copyToClipboard(context, "Card Link", cardUrl)
                            onToast("Card URL copied to clipboard")
                        }
                        QuickActionCard(
                            icon = Icons.Filled.QrCode2,
                            title = stringResource(R.string.dash_show_qr),
                            subtitle = stringResource(R.string.dash_instant_scan),
                            accent = BrightCyan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_show_qr")
                        ) {
                            HapticsHelper.triggerTap(context)
                            showQrDialog = true
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionCard(
                            icon = Icons.Filled.Share,
                            title = stringResource(R.string.dash_share_app),
                            subtitle = stringResource(R.string.dash_multi_channel),
                            accent = EmeraldAccent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_share_app")
                        ) {
                            HapticsHelper.triggerTap(context)
                            showShareDialog = true
                        }
                        QuickActionCard(
                            icon = Icons.Filled.Radar,
                            title = stringResource(R.string.dash_proximity),
                            subtitle = "$proximityCount nearby",
                            accent = GoldAccent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_proximity")
                        ) {
                            HapticsHelper.triggerTap(context)
                            onNavigate("alerts")
                        }
                    }
                }
            }

            // Proximity Widget
            item {
                Surface(
                    onClick = { onNavigate("alerts") },
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EmeraldAccent.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldAccent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Radar, null, tint = EmeraldAccent, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.dash_proximity_radar), style = MaterialTheme.typography.labelMedium, color = EmeraldAccent)
                            Text(
                                text = if (proximityCount > 0) "$proximityCount active professionals detected nearby" else "Tap to scan & broadcast your card nearby",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                        Text(stringResource(R.string.dash_open), fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = BrightCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 30-Day Performance Panel
            item {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.dash_performance), style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                            Icon(Icons.Outlined.TrendingUp, null, tint = EmeraldAccent, modifier = Modifier.size(18.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            KpiTile("VIEWS", views.toString(), ElectricCyan, Modifier.weight(1f))
                            KpiTile("SAVES", saves.toString(), EmeraldAccent, Modifier.weight(1f))
                            KpiTile("CONV %", "%.1f%%".format(convPct), GoldAccent, Modifier.weight(1f))
                        }

                        UsageBar(
                            label = "Business Cards Limit",
                            used = 1,
                            max = if (profile.plan == "Free") 1 else 10,
                            displayText = if (profile.plan == "Free") "1 / 1" else "1 / Unlimited",
                            color = ElectricCyan
                        )
                        UsageBar(
                            label = "Contact AI Credits",
                            used = profile.aiCreditsUsed,
                            max = if (profile.plan == "Free") 25 else 500,
                            displayText = "${profile.aiCreditsUsed} / ${if (profile.plan == "Free") 25 else 500}",
                            color = EmeraldAccent
                        )
                        Text(
                            text = "Vault Encrypted Contacts: $contactsCount",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderWhiteSubtle),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

@Composable
fun KpiTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = color.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted, fontSize = 9.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun UsageBar(label: String, used: Int, max: Int, displayText: String, color: Color) {
    val progress = (used.toFloat() / max.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(displayText, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = Color.White)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
    }
}
