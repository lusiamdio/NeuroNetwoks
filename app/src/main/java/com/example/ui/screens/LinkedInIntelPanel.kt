package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.HapticsHelper
import com.example.core.QrAndPdfUtils
import com.example.core.ensureUUID
import com.example.data.model.Contact
import com.example.data.model.ProspectIntel
import com.example.data.model.UserProfile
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
import com.example.ui.viewmodel.ProspectIntelState

@Composable
fun LinkedInIntelPanel(
    profile: UserProfile,
    languageName: String,
    aiViewModel: AiStudioViewModel,
    onSaveContact: (Contact) -> Unit,
    onCreditUsed: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val intelState by aiViewModel.prospectIntelState.collectAsState()
    var urlInput by rememberSaveable { mutableStateOf("") }
    var contextNote by rememberSaveable { mutableStateOf("") }
    val invalidUrlMsg = stringResource(R.string.linkedin_invalid_url)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Input Card
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = BrightCyan, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.linkedin_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.linkedin_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightCyan,
                            fontSize = 9.sp
                        )
                    }
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(stringResource(R.string.linkedin_url_label)) },
                    placeholder = { Text(stringResource(R.string.linkedin_url_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = BrightCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("linkedin_url_input")
                )

                OutlinedTextField(
                    value = contextNote,
                    onValueChange = { contextNote = it },
                    label = { Text(stringResource(R.string.linkedin_context_label)) },
                    placeholder = { Text(stringResource(R.string.linkedin_context_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("linkedin_context_input")
                )

                Button(
                    onClick = {
                        HapticsHelper.triggerTap(context)
                        aiViewModel.analyzeLinkedInProspect(
                            rawUrl = urlInput,
                            meetingContext = contextNote,
                            profile = profile,
                            languageName = languageName,
                            invalidUrlMessage = invalidUrlMsg,
                            onCreditUsed = onCreditUsed
                        )
                    },
                    enabled = intelState !is ProspectIntelState.Loading && urlInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("linkedin_analyze_button")
                ) {
                    if (intelState is ProspectIntelState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.linkedin_analyzing),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.linkedin_analyze_btn),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Public-data transparency note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = stringResource(R.string.linkedin_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        when (val state = intelState) {
            is ProspectIntelState.Error -> {
                Surface(
                    color = RedAccent.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        color = RedAccent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is ProspectIntelState.Success -> {
                ProspectIntelResultCard(
                    intel = state.intel,
                    onCopy = { label, text ->
                        QrAndPdfUtils.copyToClipboard(context, label, text)
                        HapticsHelper.triggerTap(context)
                        onToast("$label ✓")
                    },
                    onOpenUrl = { url ->
                        if (url.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                onToast("Unable to open browser")
                            }
                        }
                    },
                    onSaveProspect = { intel ->
                        val parts = intel.fullName.trim().split(" ").filter { it.isNotBlank() }
                        val summary = buildString {
                            if (intel.headline.isNotBlank()) append(intel.headline)
                            if (intel.highlights.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append(intel.highlights.first())
                            }
                        }
                        val notes = buildString {
                            append("LinkedIn: ${intel.url}\n")
                            if (intel.highlights.isNotEmpty()) {
                                append("\nHighlights:\n")
                                intel.highlights.forEach { append("• $it\n") }
                            }
                            if (intel.icebreakers.isNotEmpty()) {
                                append("\nIcebreakers:\n")
                                intel.icebreakers.forEach { append("• $it\n") }
                            }
                            if (intel.followUpMessage.isNotBlank()) {
                                append("\nSuggested Message:\n${intel.followUpMessage}")
                            }
                        }.trim()
                        onSaveContact(
                            Contact(
                                userId = profile.userId,
                                uuid = ensureUUID(null),
                                firstName = parts.firstOrNull().orEmpty(),
                                lastName = parts.drop(1).joinToString(" "),
                                fullName = intel.fullName,
                                jobTitle = intel.headline,
                                company = intel.company,
                                industry = intel.industry.ifBlank { "Technology" },
                                metAt = "LinkedIn Intel",
                                aiSummary = summary,
                                notes = notes,
                                opportunityType = "client",
                                contactScore = 90,
                                aiTags = listOf("LinkedIn Intel", intel.industry.ifBlank { "Prospect" })
                            )
                        )
                        HapticsHelper.triggerSuccess(context)
                    }
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun ProspectIntelResultCard(
    intel: ProspectIntel,
    onCopy: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveProspect: (ProspectIntel) -> Unit
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linkedin_result_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = intel.fullName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                val subtitle = listOf(intel.headline, intel.company).filter { it.isNotBlank() }.joinToString(" @ ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = BrightCyan)
                }
                if (intel.industry.isNotBlank()) {
                    Text(
                        text = intel.industry.uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = EmeraldAccent
                    )
                }
            }

            // Primary Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSaveProspect(intel) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("linkedin_save_contact_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.linkedin_save_contact), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenUrl(intel.url) },
                    border = BorderStroke(1.dp, BorderWhiteSubtle),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("linkedin_open_profile_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.linkedin_open_profile), tint = BrightCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.linkedin_open_profile), color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }

            HorizontalDivider(color = BorderWhiteSubtle)

            if (intel.highlights.isNotEmpty()) {
                IntelSectionList(
                    title = stringResource(R.string.linkedin_highlights),
                    accent = BrightCyan,
                    items = intel.highlights
                )
            }

            if (intel.commonGround.isNotEmpty()) {
                IntelSectionList(
                    title = stringResource(R.string.linkedin_common_ground),
                    accent = GoldAccent,
                    items = intel.commonGround
                )
            }

            if (intel.icebreakers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.linkedin_icebreakers),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldAccent
                        )
                    }
                    intel.icebreakers.forEachIndexed { idx, line ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.28f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}. $line",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onCopy("Icebreaker", line) }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.linkedin_copy_msg), tint = BrightCyan, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (intel.followUpMessage.isNotBlank()) {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.linkedin_followup),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightCyan
                        )
                        Text(
                            text = intel.followUpMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        OutlinedButton(
                            onClick = { onCopy("Message", intel.followUpMessage) },
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = BrightCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.linkedin_copy_msg), color = BrightCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (intel.rawFallback.isNotBlank()) {
                Text(intel.rawFallback, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }

            if (intel.sources.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.linkedin_sources),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    intel.sources.take(5).forEach { source ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .clickable { onOpenUrl(source.uri) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = BrightCyan, modifier = Modifier.size(14.dp))
                            Text(
                                text = source.title,
                                color = BrightCyan,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntelSectionList(
    title: String,
    accent: Color,
    items: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = accent
        )
        items.forEach { bullet ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", color = accent, fontWeight = FontWeight.Bold)
                Text(bullet, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
            }
        }
    }
}
