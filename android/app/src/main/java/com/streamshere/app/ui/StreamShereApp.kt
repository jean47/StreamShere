package com.streamshere.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.streamshere.app.auth.AuthController
import com.streamshere.app.BuildConfig
import com.streamshere.app.auth.AuthRepository
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.BillingStore
import com.streamshere.app.data.PrefsStore
import com.streamshere.app.ui.theme.Appearance
import com.streamshere.app.update.UpdateInfo
import com.streamshere.app.update.UpdateService
import com.streamshere.app.ui.components.UpdateDialog
import com.streamshere.app.ui.screens.ChatScreen
import com.streamshere.app.ui.screens.AppRolesScreen
import com.streamshere.app.ui.screens.CommunitiesScreen
import com.streamshere.app.ui.screens.CommunityDetailScreen
import com.streamshere.app.ui.screens.EditProfileScreen
import com.streamshere.app.ui.screens.ExploreScreen
import com.streamshere.app.ui.screens.HomeScreen
import com.streamshere.app.ui.screens.LiveDetailScreen
import com.streamshere.app.ui.screens.LiveScreen
import com.streamshere.app.ui.screens.LoginScreen
import com.streamshere.app.ui.screens.MessagesScreen
import com.streamshere.app.ui.screens.AppearanceScreen
import com.streamshere.app.ui.screens.LegalScreen
import com.streamshere.app.ui.screens.ShopScreen
import com.streamshere.app.ui.screens.NotificationsScreen
import com.streamshere.app.ui.screens.OnboardingScreen
import com.streamshere.app.ui.screens.ProfileScreen
import com.streamshere.app.ui.screens.RegisterScreen
import com.streamshere.app.ui.screens.BroadcastScreen
import com.streamshere.app.ui.screens.HelpScreen
import com.streamshere.app.ui.screens.PulseScreen
import com.streamshere.app.ui.screens.PrivacyScreen
import com.streamshere.app.ui.screens.SettingsScreen
import com.streamshere.app.ui.screens.BundleAdminScreen
import com.streamshere.app.ui.screens.CreatorSubscribersScreen
import com.streamshere.app.ui.screens.MySubscriptionsScreen
import com.streamshere.app.ui.screens.OffersScreen
import com.streamshere.app.ui.screens.VerifyScreen
import com.streamshere.app.ui.theme.DeepSpace
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.VioletBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun StreamShereApp() {
    val context = LocalContext.current
    val state = remember { StreamShereState(PrefsStore(context.applicationContext)) }
    val billing = remember { BillingState(BillingStore(context.applicationContext)) }
    val auth = remember { AuthController(AuthRepository(context.applicationContext)) }
    val updateService = remember { UpdateService(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    val navController = rememberNavController()

    LaunchedEffect(Unit) {
        Appearance.mode = state.appearance
        Appearance.textScale = state.textScale
    }
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val mainRoutes = listOf("home", "explore", "live", "messages", "communities")

    LaunchedEffect(Unit) {
        update = updateService.check()
    }

    LaunchedEffect(auth.secondsLeft) {
        if (auth.secondsLeft > 0) {
            delay(1000)
            auth.tick()
        }
    }

    LaunchedEffect(auth.signedIn) {
        val account = auth.account
        if (account != null && account.email != AuthRepository.GUEST) {
            if (state.name == "Jakobobo" && state.handle == "@jakobobo") {
                state.updateProfile(account.name, account.handle, state.bio)
            }
        }
    }

    update?.let { info ->
        UpdateDialog(
            info = info,
            onDownload = {
                updateService.openDownloadPage(info)
                update = null
            },
            onDismiss = { update = null }
        )
    }

    Scaffold(
        containerColor = DeepSpace,
        bottomBar = {
            if (route != null && route in mainRoutes) {
                StreamShereBottomBar(route, navController, state)
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (auth.signedIn) "home" else "login",
            modifier = Modifier.padding(padding)
        ) {
            composable("login") {
                LoginScreen(
                    error = auth.error,
                    onSubmit = { email, password ->
                        if (auth.login(email, password)) {
                            navController.navigate("verify")
                        }
                    },
                    onRegister = {
                        auth.clearError()
                        navController.navigate("register")
                    },
                    onGuest = {
                        auth.guest()
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }
            composable("register") {
                RegisterScreen(
                    error = auth.error,
                    onSubmit = { name, email, password, confirm ->
                        if (auth.register(name, email, password, confirm)) {
                            navController.navigate("verify")
                        }
                    },
                    onBack = {
                        auth.clearError()
                        navController.popBackStack()
                    }
                )
            }
            composable("verify") {
                if (auth.pendingEmail.isBlank()) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                } else {
                    VerifyScreen(
                        email = auth.pendingEmail,
                        demoCode = auth.demoCode,
                        secondsLeft = auth.secondsLeft,
                        error = auth.error,
                        onVerify = { code ->
                            if (auth.verify(code)) {
                                navController.navigate("onboarding") {
                                    popUpTo("login") { inclusive = true }
                                }
                            }
                        },
                        onResend = { auth.resend() },
                        onBack = {
                            auth.cancelVerification()
                            navController.popBackStack()
                        }
                    )
                }
            }
            composable("onboarding") {
                OnboardingScreen(
                    onFinish = {
                        val returnedToHome = navController.popBackStack("home", inclusive = false)
                        if (!returnedToHome) {
                            navController.navigate("home") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    }
                )
            }
            composable("home") {
                HomeScreen(
                    state = state,
                    onOpenExplore = { navController.navigate("explore") },
                    onOpenMessages = { navController.navigate("messages") },
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenCommunities = { navController.navigate("communities") },
                    onOpenNotifications = { navController.navigate("notifications") }
                )
            }
            composable("shop") {
                ShopScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLegal = { navController.navigate("legal") }
                )
            }
            composable("legal") {
                LegalScreen(
                    documentId = null,
                    onBack = { navController.popBackStack() },
                    onOpenDocument = { navController.navigate("legal/$it") }
                )
            }
            composable("legal/{docId}") { entry ->
                LegalScreen(
                    documentId = entry.arguments?.getString("docId"),
                    onBack = { navController.popBackStack() },
                    onOpenDocument = { navController.navigate("legal/$it") }
                )
            }
            composable("appearance") {
                AppearanceScreen(state, onBack = { navController.popBackStack() })
            }
            composable("notifications") {
                NotificationsScreen(state, onBack = { navController.popBackStack() })
            }
            composable("explore") {
                ExploreScreen(state, onOpenProfile = { navController.navigate("profile") })
            }
            composable("live") {
                LiveScreen(
                    state = state,
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenExplore = { navController.navigate("explore") },
                    onWatch = { id -> navController.navigate("watch/$id") },
                    onCreateLive = { navController.navigate("broadcast") }
                )
            }
            composable("messages") {
                MessagesScreen(
                    state = state,
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenChat = { id -> navController.navigate("chat/$id") }
                )
            }
            composable("communities") {
                CommunitiesScreen(
                    state = state,
                    onOpenProfile = { navController.navigate("profile") },
                    onOpenCommunity = { id -> navController.navigate("community/$id") }
                )
            }
            composable("community/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                if (id != null) {
                    CommunityDetailScreen(
                        state = state,
                        communityId = id,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable("roles") {
                AppRolesScreen(state = state, onBack = { navController.popBackStack() })
            }
            composable("subscriptions") {
                MySubscriptionsScreen(
                    billing = billing,
                    onBack = { navController.popBackStack() },
                    onOpenOffers = { navController.navigate("offers") },
                    onOpenAdmin = { navController.navigate("bundle-admin") },
                    isFounder = state.appRoleOf(state.handle) == AppRole.FOUNDER
                )
            }
            composable("offers") {
                OffersScreen(billing = billing, onBack = { navController.popBackStack() })
            }
            composable("bundle-admin") {
                BundleAdminScreen(billing = billing, onBack = { navController.popBackStack() })
            }
            composable("creator-subscribers") {
                CreatorSubscribersScreen(
                    billing = billing,
                    handle = state.handle,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("profile") {
                ProfileScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") },
                    onEditProfile = { navController.navigate("editProfile") }
                )
            }
            composable("editProfile") {
                EditProfileScreen(state, onBack = { navController.popBackStack() })
            }
            composable("settings") {
                SettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onCheckUpdate = {
                        scope.launch {
                            val info = updateService.check()
                            if (info != null) {
                                update = info
                                updateMessage = null
                            } else {
                                updateMessage = "Tu es à jour (v${BuildConfig.VERSION_NAME})."
                            }
                        }
                    },
                    updateMessage = updateMessage,
                    onTutorial = { navController.navigate("onboarding") },
                    onOpenRoles = { navController.navigate("roles") },
                    onOpenSubscriptions = { navController.navigate("subscriptions") },
                    onOpenCreatorSubscribers = { navController.navigate("creator-subscribers") },
                    onOpenBundleAdmin = { navController.navigate("bundle-admin") },
                    onOpenNotifications = { navController.navigate("notifications") },
                    onOpenAppearance = { navController.navigate("appearance") },
                    onOpenShop = { navController.navigate("shop") },
                    onOpenLegal = { navController.navigate("legal") },
                    onOpenPrivacy = { navController.navigate("privacy") },
                    onOpenHelp = { navController.navigate("help") },
                    onLogout = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }
            composable("broadcast") {
                BroadcastScreen(state = state, onBack = { navController.popBackStack() })
            }
            composable("pulse") {
                PulseScreen(state = state, onBack = { navController.popBackStack() })
            }
            composable("privacy") {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }
            composable("help") {
                HelpScreen(onBack = { navController.popBackStack() })
            }
            composable("chat/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val conversation = state.conversations.firstOrNull { it.id == id }
                if (conversation != null) {
                    ChatScreen(
                        conversation = conversation,
                        state = state,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable("watch/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val live = state.lives.firstOrNull { it.id == id }
                if (live != null) {
                    LiveDetailScreen(
                        live = live,
                        state = state,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamShereBottomBar(
    currentRoute: String,
    navController: NavHostController,
    state: StreamShereState
) {
    val unread = state.conversations.sumOf { it.unread }
    val tabs = listOf(
        Tab("home", "Accueil", Icons.Filled.Home),
        Tab("explore", "Explorer", Icons.Filled.Explore),
        Tab("live", "Live", Icons.Filled.LiveTv),
        Tab("messages", "Messages", Icons.Filled.ChatBubble),
        Tab("communities", "Groupes", Icons.Filled.Groups),
        Tab("pulse", "PULSE", Icons.Filled.Bolt)
    )

    NavigationBar(containerColor = SurfaceDark, tonalElevation = 0.dp) {
        tabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = {
                    if (currentRoute != tab.route) {
                        navController.navigate(tab.route) {
                            popUpTo("home")
                            launchSingleTop = true
                        }
                    }
                },
                icon = {
                    androidx.compose.material3.BadgedBox(
                        badge = {
                            if (tab.route == "messages" && unread > 0) {
                                androidx.compose.material3.Badge { Text(unread.toString()) }
                            }
                        }
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                    }
                },
                label = { Text(tab.label, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = VioletBright,
                    indicatorColor = NeonViolet,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}
