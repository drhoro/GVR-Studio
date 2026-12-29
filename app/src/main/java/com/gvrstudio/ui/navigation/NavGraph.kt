package com.gvrstudio.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.gvrstudio.ui.home.HomeDashboardScreen
import com.gvrstudio.ui.editor.EditorScreen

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

        composable("editor") {
            val videoFile = selectedVideoUri.value?.let { uri ->
                // Load video metadata from URI
                val context = com.gvrstudio.MainApplication.context
                VideoFile.createFromUri(context, uri)
            } ?: VideoFile(
                uri = selectedVideoUri.value ?: Uri.EMPTY,
                filename = "Unknown Video",
                durationMs = 0L,
                resolution = "0x0",
                fileSize = 0L,
                mimeType = "video/unknown"
            )

            EditorScreen(
                videoFile = videoFile,
                onBack = { navController.navigateUp() },
                onReimport = {
                    // Re-launch picker - handled by home screen
                    navController.popBackStack()
                }
            )
        }
    }
}