package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.HapticsHelper
import com.example.core.QrAndPdfUtils
import com.example.data.model.UserProfile
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary

@Composable
fun QrCodeDialog(
    profile: UserProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cardUrl = "https://neuronetworks.app/card/${profile.uuid}"
    val qrBitmap = remember(cardUrl) { QrAndPdfUtils.generateQrBitmap(cardUrl, 512) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DIGITAL CARD QR", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(14.dp)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR code for ${profile.fullName}",
                        modifier = Modifier.size(210.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(profile.fullName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    text = listOf(profile.jobTitle, profile.company).filter { it.isNotBlank() }.joinToString(" @ "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = cardUrl,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightCyan,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            HapticsHelper.triggerTap(context)
                            QrAndPdfUtils.copyToClipboard(context, "Card Link", cardUrl)
                        },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, BorderWhiteSubtle)
                    ) {
                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Copy", color = Color.White)
                    }
                    Button(
                        onClick = {
                            HapticsHelper.triggerSuccess(context)
                            QrAndPdfUtils.shareText(context, "${profile.fullName} — Neuro NetWorks", "Connect with me on Neuro NetWorks:\n$cardUrl")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Share", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShareSheetDialog(
    profile: UserProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cardUrl = "https://neuronetworks.app/card/${profile.uuid}"
    val message = "Hi! Here is my Neuro NetWorks digital business card (${profile.fullName}, ${profile.jobTitle} @ ${profile.company}): $cardUrl"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BorderWhiteSubtle)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SHARE DIGITAL CARD", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShareTile(Icons.Filled.Chat, "WhatsApp", EmeraldAccent, Modifier.weight(1f)) {
                        HapticsHelper.triggerTap(context)
                        QrAndPdfUtils.shareWhatsApp(context, message)
                        onDismiss()
                    }
                    ShareTile(Icons.Filled.Email, "Email", ElectricCyan, Modifier.weight(1f)) {
                        HapticsHelper.triggerTap(context)
                        QrAndPdfUtils.shareEmail(context, subject = "${profile.fullName} — Digital Card", body = message)
                        onDismiss()
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShareTile(Icons.Filled.Sms, "SMS", Color(0xFFFBBF24), Modifier.weight(1f)) {
                        HapticsHelper.triggerTap(context)
                        QrAndPdfUtils.shareSms(context, message)
                        onDismiss()
                    }
                    ShareTile(Icons.Filled.Share, "More", Color.White, Modifier.weight(1f)) {
                        HapticsHelper.triggerTap(context)
                        QrAndPdfUtils.shareText(context, "${profile.fullName} — Neuro NetWorks", message)
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}
