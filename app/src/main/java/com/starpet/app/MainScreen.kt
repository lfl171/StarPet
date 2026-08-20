package com.starpet.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.starpet.core.utils.vmFactory
import com.starpet.feature.customize.CustomizeScreen
import com.starpet.feature.growth.GrowthScreen
import com.starpet.feature.home.HomeScreen
import com.starpet.feature.pet.PetScreen
import com.starpet.feature.setting.SettingsScreen

/** 底部导航目的地 */
private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val destinations = listOf(
    BottomDestination("home", "首页", Icons.Filled.Home),
    BottomDestination("pet", "宠物", Icons.Filled.Pets),
    BottomDestination("customize", "外观", Icons.Filled.Checkroom),
    BottomDestination("growth", "成长", Icons.Filled.TrendingUp),
    BottomDestination("setting", "设置", Icons.Filled.Settings),
)

/**
 * 主界面：底部导航 + 五个页面的 NavHost。
 * ViewModel 全部由 [AppContainer]（组合根）通过工厂提供。
 */
@Composable
fun MainScreen(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = dest.label,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("home") {
                val vm = viewModel<com.starpet.feature.home.HomeViewModel>(factory = vmFactory { container.homeViewModel() })
                HomeScreen(viewModel = vm)
            }
            composable("pet") {
                val vm = viewModel<com.starpet.feature.pet.PetViewModel>(factory = vmFactory { container.petViewModel() })
                PetScreen(viewModel = vm)
            }
            composable("customize") {
                val vm = viewModel<com.starpet.feature.customize.CustomizeViewModel>(factory = vmFactory { container.customizeViewModel() })
                CustomizeScreen(viewModel = vm)
            }
            composable("growth") {
                val vm = viewModel<com.starpet.feature.growth.GrowthViewModel>(factory = vmFactory { container.growthViewModel() })
                GrowthScreen(viewModel = vm)
            }
            composable("setting") {
                val vm = viewModel<com.starpet.feature.setting.SettingsViewModel>(factory = vmFactory { container.settingsViewModel() })
                SettingsScreen(viewModel = vm)
            }
        }
    }
}
