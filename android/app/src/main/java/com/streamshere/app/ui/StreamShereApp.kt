package com.streamshere.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.screens.ChatScreen
import com.streamshere.app.ui.screens.CommunitiesScreen
import com.streamshere.app.ui.screens.ExploreScreen
import com.streamshere.app.ui.screens.HomeScreen
import com.streamshere.app.ui.screens.LiveDetailScreen
import com.streamshere.app.ui.screens.LiveScreen
import com.streamshere.app.ui.screens.LoginScreen
import com.streamshere.app.ui.screens.MessagesScreen
import com.streamshere.app.ui.screens.ProfileScreen
import com.streamshere.app.ui.screens.SettingsScreen
import com.streamshere.app.ui.theme.DeepSpace
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.VioletBright

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun StreamShereApp() {
    val navController = rememberNavController()
    val state = remember { StreamShereState() }
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val mainRoutes = listOf("home", "explore", "live", "messages", "communities")

    Scaffold(
        containerColor = DeepSpace,
        bottomBar = {
            if (route != null && route in mainRoutes) {
                StreamShereBottomBar(route, navController)
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = Modifier.padding(padding)
        ) {
            composable("login") {
                LoginScreen(
                    onLogin = {
                        navController.navigate("home") {
                            popUpTo("login") { inclusive = true }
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
                    onOpenCommunities = { navController.navigate("communities") }
                )
            }
            composable("explore") {
                ExploreScreen(state, onOpenProfile = { navController.navigate("profile") })
            }
            composable("live") {
                LiveScreen(
                    state = state,
                    onOpenProfile = { navController.navigate("profile") },
                    onWatch = { id -> navController.navigate("watch/$id") }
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
                CommunitiesScreen(state, onOpenProfile = { navController.navigate("profile") })
            }
            composable("profile") {
                ProfileScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onLogout = {
                        navController.navigate("login") {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }
            composable("chat/{id}") { backStackEntry ->
                val id = backStackEntry.arguments?.getString("id")
                val conversation = MockData.conversations.firstOrNull { it.id == id }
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
                val live = MockData.lives.firstOrNull { it.id == id }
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
private fun StreamShereBottomBar(currentRoute: String, navController: NavHostController) {
    val tabs = listOf(
        Tab("home", "Accueil", Icons.Filled.Home),
        Tab("explore", "Explorer", Icons.Filled.Explore),
        Tab("live", "Live", Icons.Filled.LiveTv),
        Tab("messages", "Messages", Icons.Filled.ChatBubble),
        Tab("communities", "Groupes", Icons.Filled.Groups)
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
                    if (tab.route == "messages") {
                        BadgedBox(badge = { Badge { Text("3") } }) {
                            Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                        }
                    } else {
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
