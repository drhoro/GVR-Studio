package com.gvrstudio.ui.home

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gvrstudio.model.VideoFile
import com.gvrstudio.ui.editor.EditorScreen
import com.gvrstudio.ui.navigation.NavGraph
import com.gvrstudio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    selectedVideoUri: MutableState<Uri?> = mutableStateOf(null)
) {
    val context = LocalContext.current

    // Register ActivityResultLauncher for video selection
    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            // Persist URI permissions for long-term access
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            selectedVideoUri.value = uri
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkPrimary),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "GVR Studio",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Video Restoration & Enhancement",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(
            onClick = {
                // Launch video picker with video/* MIME type filter
                videoPickerLauncher.launch(arrayOf("video/*"))
            },
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Import Video")
        }

        // Display selected video info
        selectedVideoUri.value?.let { uri ->
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Selected: ${uri.lastPathSegment ?: "Video"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Navigate to editor with the selected video
            Button(
                onClick = {
                    // Navigate to editor screen with the selected video URI
                    val navController = androidx.navigation.Navigation.findNavController(
                        context,
                        androidx.appcompat.R.id.content
                    )
                    navController.navigate(
                        "editor"
                    ) {
                        // Pass the selected video URI as argument
                        defaultArg("videoUri", uri.toString())
                    }
                },
                modifier = Modifier.padding(16.dp)
            ) {
                Text("Edit Video")
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    selectedVideoUri.value = null
                },
                modifier = Modifier.padding(16.dp)
            ) {
                Text("Clear Selection")
            }
        }
    }
}