package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CardTemplate
import com.example.data.model.UserProfile
import com.example.ui.components.CardPreview
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.parseHexColor

private val BrandHexSwatches = listOf(
    "#06B6D4", "#22D3EE", "#10B981", "#FBBF24", "#3B82F6", "#EC4899", "#F97316", "#A855F7", "#FFFFFF"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardBuilderScreen(
    profile: UserProfile,
    onSaveProfile: (UserProfile) -> Unit,
    onNavigate: (String) -> Unit,
    embedded: Boolean = false
) {
    var selectedTemplate by remember(profile.template) { mutableStateOf(CardTemplate.fromId(profile.template)) }
    var industry by remember(profile.industry) { mutableStateOf(profile.industry) }
    var hexColor by remember(profile.themeColor) { mutableStateOf(profile.themeColor) }
    var avatarUri by remember(profile.avatarUrl) { mutableStateOf(profile.avatarUrl) }
    var bannerUri by remember(profile.bannerUrl) { mutableStateOf(profile.bannerUrl) }
    var templateMenuExpanded by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri.toString()
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) bannerUri = uri.toString()
    }

    val draft = profile.copy(
        template = selectedTemplate.id,
        industry = industry,
        themeColor = hexColor,
        avatarUrl = avatarUri,
        bannerUrl = bannerUri
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        if (!embedded) {
                            Text("Card Builder", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        }
                        Text("LIVE IDENTITY STUDIO", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                    }
                    OutlinedButton(
                        onClick = { onNavigate("templates") },
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                    ) {
                        Text("Gallery (10)", color = BrightCyan)
                    }
                }
            }

            item { CardPreview(profile = draft, showActiveBadge = true) }

            item {
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, BorderWhiteSubtle)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = templateMenuExpanded,
                            onExpandedChange = { templateMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = "${selectedTemplate.displayName} — ${selectedTemplate.tagline}",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Template") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateMenuExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = templateMenuExpanded,
                                onDismissRequest = { templateMenuExpanded = false },
                                modifier = Modifier.background(SurfaceElevated)
                            ) {
                                CardTemplate.entries.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text("${t.displayName} — ${t.tagline}", color = Color.White) },
                                        onClick = {
                                            selectedTemplate = t
                                            templateMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = industry,
                            onValueChange = { industry = it },
                            label = { Text("Industry / Sector") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Text("BRANDING ACCENT HEX", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(BrandHexSwatches) { hex ->
                                val c = parseHexColor(hex)
                                val selected = hexColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable { hexColor = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = if (hex.equals("#FFFFFF", ignoreCase = true)) Color.Black else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = hexColor,
                            onValueChange = { if (it.length <= 9) hexColor = it },
                            label = { Text("Custom Hex Color") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderWhiteSubtle)
                            ) {
                                Icon(Icons.Filled.Person, null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Avatar", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, BorderWhiteSubtle)
                            ) {
                                Icon(Icons.Filled.Image, null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Banner", color = Color.White)
                            }
                        }

                        Button(
                            onClick = { onSaveProfile(draft) },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Card Design", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TemplatesGalleryScreen(
    profile: UserProfile,
    onSelectTemplate: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Templates Gallery", style = MaterialTheme.typography.displaySmall, color = Color.White)
                Text("10 EXECUTIVE DESIGN SYSTEMS • TAP TO ACTIVATE", style = MaterialTheme.typography.labelMedium, color = BrightCyan)
            }
            items(CardTemplate.entries, key = { it.id }) { template ->
                val isActive = profile.template == template.id
                CardPreview(
                    profile = profile,
                    templateOverride = template,
                    compact = true,
                    showActiveBadge = isActive,
                    modifier = Modifier.clickable { onSelectTemplate(template.id) }
                )
            }
        }
    }
}
