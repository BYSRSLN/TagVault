package com.tagvault.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tagvault.ui.add.AddScreen
import com.tagvault.ui.codes.CodeManageScreen
import com.tagvault.ui.detail.DetailScreen
import com.tagvault.ui.home.HomeScreen
import com.tagvault.ui.home.HomeViewModel
import com.tagvault.ui.settings.NetworkPrefs
import com.tagvault.ui.settings.SettingsScreen
import com.tagvault.ui.tools.ToolsScreen

sealed class Screen(val route: String, val title: String) {
    data object Home : Screen("home", "列表")
    data object Settings : Screen("settings", "设置")
    data object AddActress : Screen("add_actress", "添加")
    data object CodeManage : Screen("code_manage", "番号")
    data object Tools : Screen("tools", "工具箱")
}

data class BottomNavItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomNavItems = listOf(
        BottomNavItem(Screen.Home, Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle),
        BottomNavItem(Screen.Settings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    val hideNavRoutes = setOf(Screen.AddActress.route, Screen.CodeManage.route, Screen.Tools.route, "actress_detail/{actressId}")

    Scaffold(
        bottomBar = {
            if (currentDestination?.route !in hideNavRoutes) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
                        NavigationBarItem(
                            icon = { Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.screen.title) },
                            label = { Text(item.screen.title) },
                            selected = selected,
                            onClick = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController = navController, startDestination = Screen.Home.route, modifier = Modifier.padding(innerPadding)) {
            composable(Screen.Home.route) { HomeScreen(navController) }
            composable(Screen.Settings.route) {
                val context = LocalContext.current
                var networkEnabled by remember { mutableStateOf(NetworkPrefs.isEnabled(context)) }
                SettingsScreen(networkEnabled = networkEnabled, onNetworkToggle = {
                    networkEnabled = it; NetworkPrefs.setEnabled(context, it)
                }, onRefresh = { })
            }
            composable(Screen.AddActress.route) { AddScreen(navController) }
            composable(Screen.CodeManage.route) { CodeManageScreen(navController) }
            composable(Screen.Tools.route) {
                val homeVM: HomeViewModel = viewModel(factory = HomeViewModel.Factory(LocalContext.current.applicationContext as android.app.Application))
                ToolsScreen(homeViewModel = homeVM, onBack = { navController.popBackStack() })
            }
            composable("actress_detail/{actressId}", arguments = listOf(navArgument("actressId") { type = NavType.LongType })) { backStackEntry ->
                val actressId = backStackEntry.arguments?.getLong("actressId") ?: return@composable
                DetailScreen(navController = navController, actressId = actressId)
            }
        }
    }
}
