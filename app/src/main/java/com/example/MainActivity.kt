package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.configureAppCheck
import com.example.ui.AppRoot
import com.example.ui.theme.VitalSyncTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure Firebase App Check with launch intent before UI / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            VitalSyncTheme {
                AppRoot()
            }
        }
    }
}
