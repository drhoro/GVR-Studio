package com.gvrstudio.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gvrstudio.ui.theme.DarkPrimary
import com.gvrstudio.ui.theme.DarkSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen() {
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
            onClick = { /* TODO: Navigate to import */ },
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Import Video")
        }
    }
}