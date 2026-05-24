package com.tavern

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.tavern.data.api.ApiClient
import com.tavern.ui.navigation.TavernNavHost
import com.tavern.ui.theme.TavernTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val apiClient = ApiClient.getInstance(this)
        setContent {
            var themeMode by remember { mutableStateOf("auto") }
            LaunchedEffect(Unit) {
                themeMode = apiClient.getThemeMode()
            }
            TavernTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    TavernNavHost(
                        navController = navController,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            lifecycleScope.launch { apiClient.saveThemeMode(mode) }
                        }
                    )
                }
            }
        }
    }
}
