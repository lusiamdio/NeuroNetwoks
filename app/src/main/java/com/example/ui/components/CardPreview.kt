package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CardTemplate
import com.example.data.model.UserProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor

@Composable
fun CardPreview(
    profile: UserProfile,
    modifier: Modifier = Modifier,
    templateOverride: CardTemplate? = null,
    compact: Boolean = false,
    showActiveBadge: Boolean = false
) {
    val template = templateOverride ?: CardTemplate.fromId(profile.template)
    val brandAccent = if (templateOverride != null) {
        template.accentColor
    } else {
        parseHexColor(profile.themeColor, template.accentColor)
    }

    val bannerPreviewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_card_banner_cyber)
    } else null

    val borderStroke = if (showActiveBadge) {
        BorderStroke(1.5.dp, brandAccent)
    } else {
        BorderStroke(
            1.dp,
            if (template.isLight) Color.Black.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.12f)
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = template.bgColor,
        border = borderStroke,
        shadowElevation = if (compact) 4.dp else 14.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle banner header artwork on full-size dark cards
            if (!compact && !template.isLight) {
                val bannerModel: Any = profile.bannerUrl.ifBlank { R.drawable.img_card_banner_cyber }
                AsyncImage(
                    model = bannerModel,
                    contentDescription = null,
                    placeholder = bannerPreviewPainter,
                    error = bannerPreviewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .alpha(0.38f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, template.bgColor)
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 52.dp else 88.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    brandAccent.copy(alpha = if (template.isLight) 0.18f else 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 14.dp else 20.dp)
            ) {
                // Top Row: Wordmark + Active / NFC badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (profile.industry.isNotBlank()) profile.industry.uppercase() else "NEURO NETWORKS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = brandAccent,
                            fontSize = if (compact) 8.sp else 9.sp,
                            letterSpacing = 1.6.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showActiveBadge) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(brandAccent.copy(alpha = 0.2f))
                                    .border(1.dp, brandAccent.copy(alpha = 0.7f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = brandAccent
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Contactless,
                            contentDescription = "NFC Ready",
                            tint = template.secondaryTextColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 10.dp else 22.dp))

                // Identity Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 40.dp else 60.dp)
                            .clip(CircleShape)
                            .background(brandAccent.copy(alpha = 0.18f))
                            .border(1.5.dp, brandAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = profile.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(if (compact) 40.dp else 60.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                text = profile.initials,
                                color = if (template.isLight) template.textColor else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (compact) 14.sp else 20.sp
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.fullName.ifBlank { "Executive Member" },
                                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = template.textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = brandAccent,
                                modifier = Modifier.size(if (compact) 13.dp else 16.dp)
                            )
                        }
                        val roleText = listOf(profile.jobTitle, profile.company)
                            .filter { it.isNotBlank() }
                            .joinToString(" @ ")
                        Text(
                            text = roleText.ifBlank { "Leader @ Neuro NetWorks" },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = if (compact) 11.sp else 13.sp
                            ),
                            color = template.secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!compact) {
                    if (profile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = template.secondaryTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Contact Metadata Footer
                    Surface(
                        color = template.surfaceColor.copy(alpha = if (template.isLight) 0.9f else 0.72f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (template.isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.06f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (profile.email.isNotBlank()) {
                                    CardMetaRow(Icons.Outlined.Email, profile.email, brandAccent, template.textColor)
                                }
                                if (profile.phone.isNotBlank()) {
                                    CardMetaRow(Icons.Outlined.Phone, profile.phone, brandAccent, template.textColor)
                                }
                                if (profile.website.isNotBlank()) {
                                    CardMetaRow(Icons.Outlined.Language, profile.website, brandAccent, template.textColor)
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = "Digital Card QR",
                                    tint = brandAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = template.displayName.uppercase(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = template.secondaryTextColor
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = template.displayName.uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                        color = brandAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun CardMetaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    accent: Color,
    textColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = textColor.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
