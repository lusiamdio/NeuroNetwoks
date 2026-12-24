package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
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
fun SettingsScreen(
    profile: UserProfile,
    onSaveProfile: (UserProfile, (Boolean) -> Unit) -> Unit
) {
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var jobTitle by remember(profile.jobTitle) { mutableStateOf(profile.jobTitle) }
    var company by remember(profile.company) { mutableStateOf(profile.company) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var website by remember(profile.website) { mutableStateOf(profile.website) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var saving by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Settings", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text("PERSONAL & CONTACT IDENTITY", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PERSONAL INFORMATION", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("Job Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("CONTACT DETAILS", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio & Summary") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        saving = true
                        onSaveProfile(
                            profile.copy(
                                fullName = fullName.trim(),
                                jobTitle = jobTitle.trim(),
                                company = company.trim(),
                                email = email.trim(),
                                phone = phone.trim(),
                                website = website.trim(),
                                bio = bio.trim()
                            )
                        ) { saving = false }
                    },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PricingPlansScreen(
    currentPlan: String,
    onSelectPlan: (String) -> Unit
) {
    val tiers = listOf(
        Triple("Free", "$0 / mo", listOf("1 Digital Business Card", "100 Smart Vault Contacts", "5 AI Card Scans / mo")),
        Triple("Pro", "$9 / mo", listOf("Unlimited Cards & Contacts", "Unlimited AI Card Scanner", "Custom QR & Full Analytics")),
        Triple("Business", "$29 / mo", listOf("Everything in Pro", "Team Management & Branding", "Bulk Cards, Export & Custom Domain"))
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Plans & Pricing", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("SCALE YOUR EXECUTIVE NETWORK", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
        }
        tiers.forEach { (name, price, features) ->
            val isCurrent = currentPlan.equals(name, ignoreCase = true)
            val accent = when (name) {
                "Business" -> GoldAccent
                "Pro" -> BrightCyan
                else -> TextSecondary
            }
            item {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) accent else BorderWhiteSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.headlineMedium, color = accent)
                            Text(price, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        features.forEach { feat ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Check, null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                                Text(feat, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Button(
                            onClick = { onSelectPlan(name) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrent) accent.copy(alpha = 0.2f) else accent,
                                contentColor = if (isCurrent) accent else Color.Black
                            )
                        ) {
                            Text(if (isCurrent) "Active Plan" else "Select $name", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalAnalyticsScreen(profile: UserProfile, contactsCount: Int, notesCount: Int) {
    val barValues = listOf(
        profile.profileViews.coerceAtLeast(1).toFloat(),
        profile.cardSaves.coerceAtLeast(1).toFloat(),
        contactsCount.coerceAtLeast(1).toFloat(),
        profile.aiCreditsUsed.coerceAtLeast(1).toFloat(),
        notesCount.coerceAtLeast(1).toFloat()
    )
    val labels = listOf("Views", "Saves", "Vault", "AI", "Notes")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Analytics", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text("ENGAGEMENT & CONVERSION TELEMETRY", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiTile("VIEWS", "${profile.profileViews}", ElectricCyan, Modifier.weight(1f))
                KpiTile("SAVES", "${profile.cardSaves}", EmeraldAccent, Modifier.weight(1f))
            }
        }
        item {
            Surface(color = SurfaceElevated, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("SIGNAL DISTRIBUTION", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                        val maxVal = (barValues.maxOrNull() ?: 1f).coerceAtLeast(1f)
                        val count = barValues.size
                        val slot = size.width / count
                        val barW = slot * 0.52f
                        barValues.forEachIndexed { idx, v ->
                            val bh = (v / maxVal) * (size.height * 0.85f)
                            val left = idx * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = if (idx % 2 == 0) ElectricCyan else EmeraldAccent,
                                topLeft = Offset(left, size.height - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        labels.forEach { Text(it, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = TextMuted) }
                    }
                }
            }
        }
    }
}
