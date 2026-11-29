package com.pulseworksystems.mono

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.pulseworksystems.mono.ui.MonoApp
import com.pulseworksystems.mono.ui.MonoViewModel
import com.pulseworksystems.mono.ui.theme.MonoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MonoViewModel by viewModels {
        MonoViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MonoTheme {
                MonoApp(viewModel = viewModel)
            }
        }
    }
}
