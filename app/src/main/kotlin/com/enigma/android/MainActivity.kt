package com.enigma.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.enigma.android.ui.MainScreen
import com.enigma.android.ui.theme.EnigmaTheme
import com.enigma.android.viewmodel.EnigmaViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: EnigmaViewModel by viewModels {
        EnigmaViewModel.provideFactory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EnigmaTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
