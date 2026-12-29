package com.gvrstudio

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.rememberNavController
import com.gvrstudio.ui.NavGraph
import com.gvrstudio.ui.theme.GvrStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GvrStudioTheme {
                Surface {
                    val navController = rememberNavController()
                    val videoUri = remember { mutableStateOf<Uri?>(null) }
                    NavGraph(navController = navController, selectedVideoUri = videoUri)
                }
            }
        }
    }
}

@Composable
@Preview(showBackground = true)
fun DefaultPreview() {
    GvrStudioTheme {
        Surface {
            // Preview placeholder
        }
    }
}