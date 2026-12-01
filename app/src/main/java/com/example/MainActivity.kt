package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sharu.SharuAppContainer
import com.example.sharu.ui.SharuAgentViewModel
import com.example.sharu.ui.SharuApp
import com.example.ui.theme.SharuAiStudioTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { SharuAppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SharuAiStudioTheme {
                val agentViewModel: SharuAgentViewModel = viewModel(
                    factory = SharuAgentViewModel.provideFactory(appContainer)
                )
                SharuApp(viewModel = agentViewModel)
            }
        }
    }
}
