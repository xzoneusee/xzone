package com.xzonebd.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.xzonebd.app.MainViewModel
import com.xzonebd.app.data.Platform
import com.xzonebd.app.data.Status

@Composable
fun AppRoot(vm: MainViewModel) {
    val nav = rememberNavController()
    val accounts by vm.accounts.collectAsState()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val tabs = listOf(
        Triple("home", "হোম", Icons.Default.Home),
        Triple("accounts", "অ্যাকাউন্ট", Icons.Default.Person),
        Triple("settings", "সেটিংস", Icons.Default.Settings)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (route in tabs.map { it.first }) {
                NavigationBar {
                    tabs.forEach { (r, label, icon) ->
                        NavigationBarItem(
                            selected = route == r,
                            onClick = {
                                nav.navigate(r) {
                                    popUpTo("home") { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") {
                HomeScreen(
                    accounts,
                    onNew = { p -> nav.navigate("edit/new/${p.name}") },
                    onOpen = { nav.navigate("register/${it.id}") }
                )
            }
            composable("accounts") {
                AccountsScreen(
                    accounts,
                    onNew = { p -> nav.navigate("edit/new/${p.name}") },
                    onRegister = { nav.navigate("register/${it.id}") },
                    onEdit = { nav.navigate("edit/${it.id}/${it.platform.name}") },
                    onDelete = { vm.delete(it.id) }
                )
            }
            composable("settings") {
                SettingsScreen(
                    mode = vm.themeMode.collectAsState().value,
                    onMode = vm::setTheme,
                    onClear = vm::clearAll
                )
            }
            composable(
                "edit/{id}/{platform}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("platform") { type = NavType.StringType }
                )
            ) { e ->
                val id = e.arguments?.getString("id") ?: "new"
                val platform = Platform.valueOf(e.arguments?.getString("platform") ?: "INSTAGRAM")
                EditScreen(
                    existing = if (id == "new") null else vm.get(id),
                    platform = platform,
                    onSave = { vm.upsert(it); nav.popBackStack() },
                    onBack = { nav.popBackStack() }
                )
            }
            composable(
                "register/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { e ->
                val id = e.arguments?.getString("id") ?: ""
                val acc = accounts.firstOrNull { it.id == id }
                if (acc == null) {
                    LaunchedEffect(Unit) { nav.popBackStack() }
                } else {
                    LaunchedEffect(id) {
                        if (acc.status == Status.DRAFT) vm.setStatus(id, Status.IN_PROGRESS)
                    }
                    RegisterScreen(
                        account = acc,
                        onStatus = { vm.setStatus(id, it) },
                        onUpdateAccount = vm::upsert,
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
    }
}
