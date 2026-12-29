package com.gvrstudio.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.gvrstudio.ui.home.HomeDashboardScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    selectedVideoUri: MutableState<Uri?>
) {
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeDashboardScreen(selectedVideoUri = selectedVideoUri)
        }
    }
}