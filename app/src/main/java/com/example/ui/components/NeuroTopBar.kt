package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Broadcast
import com.example.data.model.NotificationItem
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RedAccent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun NeuroTopBar(
    profile: UserProfile?,
    isOnline: Boolean,
    notifications: List<NotificationItem>,
    broadcasts: List<Broadcast>,
    onMenuClick: () -> Unit,
    onNavigate: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onSignOut: () -> Unit
) {
    var showNotifications by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    val unreadCount = notifications.count { !it.read } + if (broadcasts.isNotEmpty()) 1 else 0

    val pulseTransition = rememberInfiniteTransition(label = "offline_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Surface(
        color = ObsidianBg.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("top_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open navigation menu",
                        tint = Color.White
                    )
                }

                Image(
                    painter = painterResource(R.drawable.ic_neuro_logo),
                    contentDescription = "Neuro NetWorks logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                )

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEURO NETWORKS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontSize = 11.sp,
                            letterSpacing = 1.6.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isOnline) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.alpha(pulseAlpha)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WifiOff,
                                contentDescription = "Offline mode",
                                tint = AmberAccent,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.offline_cache),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = AmberAccent,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Notifications Bell + Dropdown
                Box {
                    IconButton(
                        onClick = { showNotifications = true },
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications",
                                tint = TextSecondary
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(RedAccent)
                                        .align(Alignment.TopEnd)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showNotifications,
                        onDismissRequest = { showNotifications = false },
                        modifier = Modifier
                            .width(300.dp)
                            .background(SurfaceElevated)
                            .border(1.dp, BorderWhiteSubtle, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.alerts_broadcasts), style = MaterialTheme.typography.labelMedium, color = BrightCyan)
                            TextButton(onClick = { onMarkAllRead() }) {
                                Text(stringResource(R.string.mark_all_read), fontSize = 11.sp, color = ElectricCyan)
                            }
                        }
                        HorizontalDivider(color = BorderWhiteSubtle)
                        if (broadcasts.isEmpty() && notifications.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                Text(stringResource(R.string.no_unread_alerts), style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                        } else {
                            broadcasts.take(3).forEach { b ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = if (b.priority == "urgent") "URGENT: ${b.subject}" else b.subject,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (b.priority == "urgent") RedAccent else AmberAccent,
                                                fontSize = 12.sp
                                            )
                                            Text(b.body, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    },
                                    onClick = { showNotifications = false }
                                )
                            }
                            notifications.take(5).forEach { n ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = n.title.ifBlank { n.type.uppercase() },
                                                fontWeight = if (n.read) FontWeight.Normal else FontWeight.SemiBold,
                                                color = if (n.read) TextMuted else Color.White,
                                                fontSize = 12.sp
                                            )
                                            Text(n.content, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    },
                                    onClick = { showNotifications = false }
                                )
                            }
                        }
                    }
                }

                // User Avatar Pill + Dropdown
                Box {
                    Box(
                        modifier = Modifier
                            .testTag("user_menu_button")
                            .clickable { showProfileMenu = true }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.2f))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile?.initials ?: "NN",
                                color = BrightCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showProfileMenu,
                        onDismissRequest = { showProfileMenu = false },
                        modifier = Modifier
                            .background(SurfaceElevated)
                            .border(1.dp, BorderWhiteSubtle, RoundedCornerShape(12.dp))
                    ) {
                        if (profile?.isAdmin == true) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, null, tint = AmberAccent) },
                                text = { Text(stringResource(R.string.nav_admin), color = AmberAccent, fontWeight = FontWeight.SemiBold) },
                                onClick = {
                                    showProfileMenu = false
                                    onNavigate("admin")
                                }
                            )
                            HorizontalDivider(color = BorderWhiteSubtle)
                        }
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.Person, null, tint = Color.White) },
                            text = { Text(stringResource(R.string.edit_profile), color = Color.White) },
                            onClick = {
                                showProfileMenu = false
                                onNavigate("settings")
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.CreditCard, null, tint = Color.White) },
                            text = { Text(stringResource(R.string.edit_cards), color = Color.White) },
                            onClick = {
                                showProfileMenu = false
                                onNavigate("my_cards")
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.Settings, null, tint = Color.White) },
                            text = { Text(stringResource(R.string.nav_settings), color = Color.White) },
                            onClick = {
                                showProfileMenu = false
                                onNavigate("settings")
                            }
                        )
                        HorizontalDivider(color = BorderWhiteSubtle)
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = RedAccent) },
                            text = { Text(stringResource(R.string.sign_out), color = RedAccent) },
                            onClick = {
                                showProfileMenu = false
                                onSignOut()
                            }
                        )
                    }
                }
            }
            HorizontalDivider(color = BorderWhiteSubtle)
        }
    }
}
