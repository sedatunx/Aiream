package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AireamApp
import com.example.ui.AireamViewModel
import com.example.ui.theme.AireamTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AireamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.decorView.isFocusableInTouchMode = true
        window.decorView.requestFocus()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            AireamTheme(
                themeMode = uiState.preferences.themeMode,
                accentColor = uiState.preferences.accentColor
            ) {
                AireamApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
