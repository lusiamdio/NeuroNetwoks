package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.model.Contact
import com.example.data.repository.AuthRepository
import com.example.ui.components.AccountSuspendedScreen
import com.example.ui.components.LoadingGuardScreen
import com.example.ui.components.MaintenanceScreen
import com.example.ui.components.NeuroTopBar
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiNetworkingScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CardBuilderScreen
import com.example.ui.screens.CardViewScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FaceBiometricsScreen
import com.example.ui.screens.GoogleChatScreen
import com.example.ui.screens.GoogleMeetScreen
import com.example.ui.screens.MyCardsScreen
import com.example.ui.screens.PersonalAnalyticsScreen
import com.example.ui.screens.PricingPlansScreen
import com.example.ui.screens.ProximityAlertsScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesGalleryScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VoiceCallScreen
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderWhiteSubtle
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeuroNetWorksTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.NeuroViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class DrawerRoute(val route: String, val label: String, val icon: ImageVector)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            NeuroNetWorksTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
                    NeuroAppRoot()
                }
            }
        }
    }
}

@Composable
private fun NeuroAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedShell(uid = uid)
        }
    }
}

@Composable
private fun AuthenticatedShell(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NeuroViewModel = viewModel(
        key = uid,
        factory = NeuroViewModel.provideFactory(context, uid)
    )
    val aiViewModel: AiStudioViewModel = viewModel(key = "ai_$uid")

    val profile by viewModel.profile.collectAsState()
    val isLoading by viewModel.isLoadingProfile.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val broadcasts by viewModel.broadcasts.collectAsState()
    val appConfig by viewModel.appConfig.collectAsState()
    val proximitySessions by viewModel.proximitySessions.collectAsState()
    val adminUsers by viewModel.adminUsers.collectAsState()
    val auditLogs by viewModel.auditLogs.collectAsState()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var currentRoute by remember { mutableStateOf("dashboard") }
    var activeCallContact by remember { mutableStateOf<Contact?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val doSignOut: () -> Unit = {
        AuthRepository.signOut(credentialManager, scope)
    }

    // Access Guard States
    if (isLoading && profile == null) {
        LoadingGuardScreen()
        return
    }
    val activeProfile = profile
    if (activeProfile == null) {
        LoadingGuardScreen("Synchronizing offline profile...")
        return
    }
    if (activeProfile.isSuspended) {
        AccountSuspendedScreen(onSignOut = doSignOut)
        return
    }
    if (appConfig.maintenanceMode && !activeProfile.isAdmin) {
        MaintenanceScreen(onSignOut = doSignOut)
        return
    }

    // Handle Back Navigation cleanly to Dashboard
    BackHandler(enabled = currentRoute != "dashboard") {
        currentRoute = if (currentRoute == "voice_call") "vault" else "dashboard"
    }

    // Full-screen Voice Call overlay
    if (currentRoute == "voice_call") {
        VoiceCallScreen(
            contact = activeCallContact,
            onSaveTranscriptNote = { title, content -> viewModel.saveNote(title, content) },
            onEndCall = { currentRoute = "vault" }
        )
        return
    }

    val primaryRoutes = remember {
        listOf(
            DrawerRoute("dashboard", "Dashboard", Icons.Filled.Dashboard),
            DrawerRoute("vault", "Vault", Icons.Filled.Lock),
            DrawerRoute("scanner", "Card Scanner", Icons.Filled.DocumentScanner),
            DrawerRoute("ai_studio", "AI Studio", Icons.Filled.Psychology),
            DrawerRoute("ai_networking", "AI Networking", Icons.Filled.AutoAwesome),
            DrawerRoute("biometrics", "Face Biometrics", Icons.Filled.FaceRetouchingNatural),
            DrawerRoute("chat", "Google Chat", Icons.Filled.Forum),
            DrawerRoute("meet", "Google Meet", Icons.Filled.VideoCall),
            DrawerRoute("alerts", "Proximity Alerts", Icons.Filled.Radar),
            DrawerRoute("my_cards", "My Cards", Icons.Filled.CreditCard),
            DrawerRoute("card_builder", "Card Builder", Icons.Filled.Palette),
            DrawerRoute("analytics", "Analytics", Icons.Filled.BarChart),
            DrawerRoute("pricing", "Plans & Pricing", Icons.Filled.WorkspacePremium),
            DrawerRoute("settings", "Settings", Icons.Filled.Settings)
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SurfaceElevated,
                modifier = Modifier.statusBarsPadding().navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("NEURO NETWORKS", style = MaterialTheme.typography.labelMedium, color = BrightCyan, letterSpacing = 2.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(activeProfile.fullName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(activeProfile.email, color = TextSecondary, fontSize = 12.sp)
                }
                HorizontalDivider(color = BorderWhiteSubtle)
                Spacer(modifier = Modifier.height(6.dp))
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f)) {
                    items(primaryRoutes.size) { idx ->
                        val item = primaryRoutes[idx]
                        NavigationDrawerItem(
                            icon = { Icon(item.icon, null) },
                            label = { Text(item.label) },
                            selected = currentRoute == item.route,
                            onClick = {
                                currentRoute = item.route
                                scope.launch { drawerState.close() }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.16f),
                                selectedIconColor = BrightCyan,
                                selectedTextColor = BrightCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = Color.White
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                    if (activeProfile.isAdmin) {
                        item {
                            HorizontalDivider(color = BorderWhiteSubtle, modifier = Modifier.padding(vertical = 6.dp))
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Filled.AdminPanelSettings, null, tint = AmberAccent) },
                                label = { Text("Admin Console", color = AmberAccent) },
                                selected = currentRoute == "admin",
                                onClick = {
                                    currentRoute = "admin"
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                NeuroTopBar(
                    profile = activeProfile,
                    isOnline = isOnline,
                    notifications = notifications,
                    broadcasts = broadcasts,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onNavigate = { route -> currentRoute = route },
                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                    onSignOut = doSignOut
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(ObsidianBg)
                    .navigationBarsPadding()
            ) {
                when (currentRoute) {
                    "dashboard" -> DashboardScreen(
                        profile = activeProfile,
                        contactsCount = contacts.size,
                        proximityCount = proximitySessions.count { it.userId != uid },
                        onNavigate = { currentRoute = it },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "my_cards" -> MyCardsScreen(
                        profile = activeProfile,
                        onSaveProfile = { viewModel.saveProfile(it) },
                        onNavigate = { currentRoute = it }
                    )
                    "card_view" -> CardViewScreen(profile = activeProfile)
                    "card_builder" -> CardBuilderScreen(
                        profile = activeProfile,
                        onSaveProfile = { viewModel.saveProfile(it) },
                        onNavigate = { currentRoute = it }
                    )
                    "templates" -> TemplatesGalleryScreen(
                        profile = activeProfile,
                        onSelectTemplate = { templateId ->
                            viewModel.updateTemplate(templateId)
                            currentRoute = "card_builder"
                        }
                    )
                    "vault" -> VaultScreen(
                        profile = activeProfile,
                        contacts = contacts,
                        vaultUnlocked = vaultUnlocked,
                        aiViewModel = aiViewModel,
                        onUnlock = { viewModel.unlockVault(it) },
                        onLock = { viewModel.lockVault() },
                        onSaveContact = { viewModel.saveContact(it) },
                        onDeleteContact = { viewModel.deleteContact(it) },
                        onStartCall = { c ->
                            activeCallContact = c
                            currentRoute = "voice_call"
                        },
                        onNavigateScanner = { currentRoute = "scanner" },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "scanner" -> ScannerScreen(
                        userId = uid,
                        aiViewModel = aiViewModel,
                        onSaveContact = {
                            viewModel.saveContact(it)
                            currentRoute = "vault"
                        },
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "ai_studio" -> AiStudioScreen(
                        profile = activeProfile,
                        syncState = syncState,
                        comments = comments,
                        aiViewModel = aiViewModel,
                        onSaveProfile = { viewModel.saveProfile(it) },
                        onAddComment = { cardId, text -> viewModel.addCardComment(cardId, text) },
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "ai_networking" -> AiNetworkingScreen(
                        profile = activeProfile,
                        aiViewModel = aiViewModel,
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "biometrics" -> FaceBiometricsScreen(
                        aiViewModel = aiViewModel,
                        onCreditUsed = { viewModel.recordAiCreditUsage() }
                    )
                    "alerts" -> ProximityAlertsScreen(
                        currentUserId = uid,
                        sessions = proximitySessions,
                        onPublishBroadcast = { viewModel.publishProximity(it) },
                        onConnectContact = { viewModel.saveContact(it) }
                    )
                    "chat" -> GoogleChatScreen(
                        userEmail = activeProfile.email,
                        onToast = { viewModel.emitToast(it) }
                    )
                    "meet" -> GoogleMeetScreen(
                        userEmail = activeProfile.email,
                        onToast = { viewModel.emitToast(it) }
                    )
                    "settings" -> SettingsScreen(
                        profile = activeProfile,
                        onSaveProfile = { p, cb -> viewModel.saveProfile(p, cb) }
                    )
                    "pricing" -> PricingPlansScreen(
                        currentPlan = activeProfile.plan,
                        onSelectPlan = { plan -> viewModel.saveProfile(activeProfile.copy(plan = plan)) }
                    )
                    "analytics" -> PersonalAnalyticsScreen(
                        profile = activeProfile,
                        contactsCount = contacts.size,
                        notesCount = notes.size
                    )
                    "admin" -> AdminConsoleScreen(
                        currentProfile = activeProfile,
                        users = adminUsers,
                        contacts = contacts,
                        notes = notes,
                        logs = auditLogs,
                        config = appConfig,
                        onUpdateUser = { id, r, s -> viewModel.adminUpdateUser(id, r, s) },
                        onSendBroadcast = { subj, body, pr -> viewModel.adminSendBroadcast(subj, body, pr) },
                        onUpdateConfig = { su, sp, m -> viewModel.adminUpdateConfig(su, sp, m) }
                    )
                }
            }
        }
    }
}
