package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.StripeCheckoutClient
import com.example.core.StripeConfig
import com.example.data.model.UserProfile
import com.example.ui.components.LanguageSelectorRow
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
import kotlinx.coroutines.launch

private const val PRIVACY_POLICY_URL = "https://neuronetworks.app/privacy"
private const val TERMS_URL = "https://neuronetworks.app/terms"

@Composable
fun SettingsScreen(
    profile: UserProfile,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSaveProfile: (UserProfile, (Boolean) -> Unit) -> Unit,
    onDeleteAccount: ((Result<Unit>) -> Unit) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var jobTitle by remember(profile.jobTitle) { mutableStateOf(profile.jobTitle) }
    var company by remember(profile.company) { mutableStateOf(profile.company) }
    var email by remember(profile.email) { mutableStateOf(profile.email) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var website by remember(profile.website) { mutableStateOf(profile.website) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var saving by remember { mutableStateOf(false) }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    var deletingAccount by remember { mutableStateOf(false) }

    if (showPrivacyDialog) {
        LegalSummaryDialog(
            title = "Privacy Policy",
            url = PRIVACY_POLICY_URL,
            body = "Neuro NetWorks stores your profile, digital business card, saved contacts, and notes in your private Cloud Firestore vault and encrypted on-device cache.\n\n" +
                "• Google Sign-In authenticates your account; passwords are never stored by the app.\n" +
                "• AI prompts and scanned card images are processed through Firebase AI Logic to provide assistant responses and contact extraction.\n" +
                "• Location is requested only when you enable GPS grounding or proximity discovery.\n" +
                "• You may permanently delete your account and associated cloud/local data at any time from Settings → Delete Account.",
            onOpenUrl = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))) }
                    .onFailure { onToast("Unable to open browser") }
            },
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showTermsDialog) {
        LegalSummaryDialog(
            title = "Terms of Service",
            url = TERMS_URL,
            body = "By using Neuro NetWorks, you agree to share only accurate contact information that you have permission to distribute.\n\n" +
                "• Paid plans (Pro and Business) are processed via verified server-side billing webhooks.\n" +
                "• Accounts violating platform safety rules or attempting unauthorized access may be suspended.\n" +
                "• AI-generated copy and OCR extractions should be reviewed for accuracy before external sharing.\n" +
                "• Service availability is subject to maintenance windows communicated via system broadcasts.",
            onOpenUrl = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TERMS_URL))) }
                    .onFailure { onToast("Unable to open browser") }
            },
            onDismiss = { showTermsDialog = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!deletingAccount) showDeleteDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Delete Account Permanently?", color = RedAccent, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "This permanently deletes your profile, saved contacts, notes, notifications, and local cache. Type DELETE below to confirm.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        label = { Text("Type DELETE to confirm") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("delete_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingAccount = true
                        onDeleteAccount { result ->
                            deletingAccount = false
                            showDeleteDialog = false
                            deleteConfirmText = ""
                            result.onSuccess {
                                onToast("Account deleted")
                            }.onFailure { err ->
                                onToast(err.localizedMessage ?: "Account deletion failed")
                            }
                        }
                    },
                    enabled = !deletingAccount && deleteConfirmText.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    if (deletingAccount) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text("Delete Forever", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false; deleteConfirmText = "" },
                    enabled = !deletingAccount
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text(stringResource(R.string.settings_subtitle), style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                        Text(stringResource(R.string.settings_language_desc), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        LanguageSelectorRow(
                            selected = currentLanguage,
                            onSelect = onSelectLanguage,
                            showNativeNames = true
                        )
                    }
                }
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.settings_personal_info), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = jobTitle, onValueChange = { jobTitle = it }, label = { Text("Job Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.settings_contact_details), style = MaterialTheme.typography.labelMedium, color = TextMuted)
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
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                ) {
                    if (saving) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_save_changes), fontWeight = FontWeight.Bold)
                }
            }
            item {
                Surface(color = SurfaceElevated, shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, BorderWhiteSubtle)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.settings_legal), style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPrivacyDialog = true }
                                .padding(vertical = 10.dp)
                                .testTag("privacy_policy_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = BrightCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.settings_privacy_policy), color = Color.White, style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.settings_privacy_desc), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.settings_privacy_policy), tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                        HorizontalDivider(color = BorderWhiteSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTermsDialog = true }
                                .padding(vertical = 10.dp)
                                .testTag("terms_of_service_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = BrightCyan)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.settings_terms), color = Color.White, style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.settings_terms_desc), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.settings_terms), tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item {
                Surface(
                    color = RedAccent.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.settings_danger_zone), style = MaterialTheme.typography.labelMedium, color = RedAccent)
                        Text(
                            stringResource(R.string.settings_delete_desc),
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RedAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_delete_account), color = RedAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LegalSummaryDialog(
    title: String,
    url: String,
    body: String,
    onOpenUrl: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(body, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text(url, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = BrightCyan)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = BrightCyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenUrl) {
                Text("Open Web Page", color = TextSecondary)
            }
        }
    )
}

@Composable
fun PricingPlansScreen(
    currentPlan: String,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loadingPlan by remember { mutableStateOf<String?>(null) }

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
            Text(stringResource(R.string.pricing_title), style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text(stringResource(R.string.pricing_subtitle), style = MaterialTheme.typography.labelMedium, color = GoldAccent)
            Spacer(modifier = Modifier.height(10.dp))
            val statusColor = when {
                StripeConfig.isReadyForCheckout -> EmeraldAccent
                StripeConfig.isPublishableKeyConfigured -> BrightCyan
                else -> AmberAccent
            }
            val statusSummary = when {
                StripeConfig.isReadyForCheckout -> "Checkout connects to your verified Stripe backend. Plan upgrades activate after webhook verification."
                StripeConfig.isPublishableKeyConfigured -> "Publishable key active. Set STRIPE_BACKEND_URL in Secrets to enable live server checkout."
                else -> "Configure Stripe keys in AI Studio Secrets to enable live billing. Plan entitlements are locked server-side."
            }
            Surface(
                color = statusColor.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "STRIPE BILLING • ${StripeConfig.modeLabel}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = statusColor
                    )
                    Text(
                        text = statusSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
        tiers.forEach { (name, price, features) ->
            val isCurrent = currentPlan.equals(name, ignoreCase = true)
            val isFree = name == "Free"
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
                            onClick = {
                                if (isCurrent || isFree) return@Button
                                if (!StripeConfig.isReadyForCheckout) {
                                    onToast("Deploy the Stripe backend and set STRIPE_BACKEND_URL in Secrets to upgrade.")
                                    return@Button
                                }
                                loadingPlan = name
                                scope.launch {
                                    val res = StripeCheckoutClient.createCheckoutSession(name)
                                    loadingPlan = null
                                    res.onSuccess { url ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }.onFailure {
                                            onToast("Unable to open Stripe Checkout in browser.")
                                        }
                                    }.onFailure { err ->
                                        onToast(err.localizedMessage ?: "Checkout failed.")
                                    }
                                }
                            },
                            enabled = !isCurrent && !isFree && loadingPlan == null,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("plan_button_${name.lowercase()}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrent) accent.copy(alpha = 0.2f) else accent,
                                contentColor = if (isCurrent) accent else Color.Black
                            )
                        ) {
                            if (loadingPlan == name) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = when {
                                        isCurrent -> stringResource(R.string.pricing_active)
                                        isFree -> stringResource(R.string.pricing_included)
                                        else -> stringResource(R.string.pricing_upgrade, name)
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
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
