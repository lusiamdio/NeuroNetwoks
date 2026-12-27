package com.example

import android.content.Intent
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLanguage
import com.example.core.DeepLinkParser
import com.example.core.DeepLinkTarget
import com.example.core.LocaleManager
import com.example.core.NeuroMessagingService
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
import com.example.ui.screens.CardViewScreen
import com.example.ui.screens.DashboardScreen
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
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch

private data class DrawerRoute(val route: String, val labelRes: Int, val icon: ImageVector)

class MainActivity : FragmentActivity() {
    private var pendingDeepLink by mutableStateOf<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        NeuroMessagingService.ensureNotificationChannel(this)
        pendingDeepLink = DeepLinkParser.parse(intent?.data)
            ?: DeepLinkParser.parseRouteExtra(intent?.getStringExtra("route"))
        enableEdgeToEdge()

        setContent {
            NeuroNetWorksTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
                    NeuroAppRoot(
                        deepLink = pendingDeepLink,
                        onDeepLinkConsumed = { pendingDeepLink = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = DeepLinkParser.parse(intent.data)
            ?: DeepLinkParser.parseRouteExtra(intent.getStringExtra("route"))
    }
}

@Composable
private fun NeuroAppRoot(
    deepLink: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val currentLanguage by remember(baseContext) {
        LocaleManager.observeLanguage(baseContext)
    }.collectAsState(initial = AppLanguage.systemDefault())

    val localizedContext = remember(baseContext, currentLanguage) {
        LocaleManager.wrapContextPreservingActivity(baseContext, currentLanguage)
    }
    val localizedConfig = remember(baseConfig, currentLanguage) {
        LocaleManager.localizedConfig(baseConfig, currentLanguage)
    }
    val onSelectLanguage: (AppLanguage) -> Unit = { lang ->
        scope.launch { LocaleManager.setLanguage(baseContext, lang) }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig
    ) {
        if (currentUser == null) {
            AuthScreen(
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = currentUser!!.uid
            key(uid) {
                AuthenticatedShell(
                    uid = uid,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    deepLink = deepLink,
                    onDeepLinkConsumed = onDeepLinkConsumed
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    deepLink: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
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
    var aiStudioInitialTab by remember { mutableStateOf(0) }
    var activeCallContact by remember { mutableStateOf<Contact?>(null) }

    val navigateTo: (String) -> Unit = { route ->
        when (route) {
            "card_builder" -> {
                aiStudioInitialTab = 1
                currentRoute = "ai_studio"
            }
            "ai_studio" -> {
                aiStudioInitialTab = 0
                currentRoute = "ai_studio"
            }
            else -> currentRoute = route
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(uid) {
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                if (!token.isNullOrBlank()) viewModel.registerFcmToken(token)
            }
        }
    }

    LaunchedEffect(deepLink, profile) {
        if (deepLink != null && profile != null) {
            when (deepLink) {
                is DeepLinkTarget.Card -> {
                    currentRoute = if (deepLink.uuid.equals(profile?.uuid, ignoreCase = true)) {
                        "card_view"
                    } else {
                        viewModel.emitToast("Opened card link (${deepLink.uuid.take(8)}…)")
                        "vault"
                    }
                }
                is DeepLinkTarget.Invite -> {
                    viewModel.emitToast("Invite link verified (${deepLink.uuid.take(8)}…)")
                    currentRoute = "dashboard"
                }
                is DeepLinkTarget.Route -> navigateTo(deepLink.route)
            }
            onDeepLinkConsumed()
        }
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

    // Handle Back Navigation cleanly
    BackHandler(enabled = currentRoute != "dashboard") {
        currentRoute = when (currentRoute) {
            "voice_call" -> "vault"
            "templates" -> {
                aiStudioInitialTab = 1
                "ai_studio"
            }
            else -> "dashboard"
        }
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
            DrawerRoute("dashboard", R.string.nav_dashboard, Icons.Filled.Dashboard),
            DrawerRoute("vault", R.string.nav_vault, Icons.Filled.Lock),
            DrawerRoute("scanner", R.string.nav_scanner, Icons.Filled.DocumentScanner),
            DrawerRoute("ai_studio", R.string.nav_ai_studio, Icons.Filled.Psychology),
            DrawerRoute("ai_networking", R.string.nav_ai_networking, Icons.Filled.AutoAwesome),
            DrawerRoute("alerts", R.string.nav_alerts, Icons.Filled.Radar),
            DrawerRoute("my_cards", R.string.nav_my_cards, Icons.Filled.CreditCard),
            DrawerRoute("analytics", R.string.nav_analytics, Icons.Filled.BarChart),
            DrawerRoute("pricing", R.string.nav_pricing, Icons.Filled.WorkspacePremium),
            DrawerRoute("settings", R.string.nav_settings, Icons.Filled.Settings)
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
                            label = { Text(stringResource(item.labelRes)) },
                            selected = currentRoute == item.route,
                            onClick = {
                                navigateTo(item.route)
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
                                label = { Text(stringResource(R.string.nav_admin), color = AmberAccent) },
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
                    onNavigate = { route -> navigateTo(route) },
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
                        onNavigate = navigateTo,
                        onToast = { viewModel.emitToast(it) }
                    )
                    "my_cards" -> MyCardsScreen(
                        profile = activeProfile,
                        onSaveProfile = { viewModel.saveProfile(it) },
                        onNavigate = navigateTo
                    )
                    "card_view" -> CardViewScreen(profile = activeProfile)
                    "templates" -> TemplatesGalleryScreen(
                        profile = activeProfile,
                        onSelectTemplate = { templateId ->
                            viewModel.updateTemplate(templateId)
                            aiStudioInitialTab = 1
                            currentRoute = "ai_studio"
                        }
                    )
                    "vault" -> VaultScreen(
                        profile = activeProfile,
                        contacts = contacts,
                        vaultUnlocked = vaultUnlocked,
                        aiViewModel = aiViewModel,
                        languageName = currentLanguage.nativeName,
                        onUnlock = { viewModel.unlockVault(it) },
                        onLock = { viewModel.lockVault() },
                        onSaveContact = { viewModel.saveContact(it) },
                        onDeleteContact = { viewModel.deleteContact(it) },
                        onStartCall = { c ->
                            activeCallContact = c
                            currentRoute = "voice_call"
                        },
                        onNavigateScanner = { currentRoute = "scanner" },
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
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
                        initialTab = aiStudioInitialTab,
                        onTabChanged = { aiStudioInitialTab = it },
                        onSaveProfile = { viewModel.saveProfile(it) },
                        onAddComment = { cardId, text -> viewModel.addCardComment(cardId, text) },
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
                        onNavigate = navigateTo,
                        onToast = { viewModel.emitToast(it) }
                    )
                    "ai_networking" -> AiNetworkingScreen(
                        profile = activeProfile,
                        aiViewModel = aiViewModel,
                        onCreditUsed = { viewModel.recordAiCreditUsage() },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "alerts" -> ProximityAlertsScreen(
                        currentUserId = uid,
                        sessions = proximitySessions,
                        onPublishBroadcast = { viewModel.publishProximity(it) },
                        onConnectContact = { viewModel.saveContact(it) }
                    )
                    "settings" -> SettingsScreen(
                        profile = activeProfile,
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage,
                        onSaveProfile = { p, cb -> viewModel.saveProfile(p, cb) },
                        onDeleteAccount = { cb ->
                            viewModel.deleteAccount { res ->
                                cb(res)
                                if (res.isSuccess) doSignOut()
                            }
                        },
                        onToast = { viewModel.emitToast(it) }
                    )
                    "pricing" -> PricingPlansScreen(
                        currentPlan = activeProfile.plan,
                        onToast = { viewModel.emitToast(it) }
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
