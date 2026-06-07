package com.hamaraprayas.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun MainApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "login") {
        composable("login") { LoginScreen(onSignIn = { navController.navigate("home") }) }
        composable("home") { HomeScreen() }
    }
}

@Composable
fun HomeScreen() {
    val items = listOf(
        BottomNavItem("blood", "Blood Banks", Icons.Default.Favorite),
        BottomNavItem("live", "Live", Icons.Default.Radio),
        BottomNavItem("requests", "My Requests", Icons.Default.Person),
        BottomNavItem("community", "Community", Icons.Default.People),
        BottomNavItem("more", "More", Icons.Default.MoreHoriz),
    )

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Simple placeholder content per tab; actual navigation per tab can be expanded
            BottomNavigationHost(items = items)
        }
    }
}

data class BottomNavItem(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
