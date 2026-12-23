package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.VignetteAppShell
import com.example.ui.VignetteViewModel
import com.example.ui.VignetteViewModelFactory
import com.example.ui.theme.VignetteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: VignetteViewModel = viewModel(
                factory = VignetteViewModelFactory(applicationContext)
            )
            val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()

            VignetteTheme(
                themePreference = preferences.theme,
                fontScalePreference = preferences.fontScale
            ) {
                VignetteAppShell(viewModel = viewModel)
            }
        }
    }
}
