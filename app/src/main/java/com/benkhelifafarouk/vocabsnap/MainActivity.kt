package com.benkhelifafarouk.vocabsnap

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.benkhelifafarouk.vocabsnap.ui.LocalizedApp
import com.benkhelifafarouk.vocabsnap.ui.MainViewModel
import com.benkhelifafarouk.vocabsnap.ui.VocabSnapRoot
import com.benkhelifafarouk.vocabsnap.ui.theme.Ink
import com.benkhelifafarouk.vocabsnap.ui.theme.VocabSnapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as VocabSnapApplication).container
        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.factory(container),
            )
            val state by mainViewModel.uiState.collectAsStateWithLifecycle()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Ink),
            ) {
                val current = state
                if (current != null) {
                    LocalizedApp(languageTag = current.settings.languageTag) {
                        VocabSnapTheme {
                            VocabSnapRoot(viewModel = mainViewModel, state = current)
                        }
                    }
                }
            }
        }
    }
}
