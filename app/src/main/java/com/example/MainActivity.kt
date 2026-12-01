package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.VmPlayerRoot
import com.example.services.PlaybackService
import com.example.ui.MainViewModel
import com.example.ui.theme.VmPlayerTheme

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private var isInPipMode by mutableStateOf(false)
    private var openNowPlayingSignal by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val settings by mainViewModel.settingsState.collectAsStateWithLifecycle()
            VmPlayerTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                VmPlayerRoot(
                    viewModel = mainViewModel,
                    isInPipMode = isInPipMode,
                    openNowPlayingSignal = openNowPlayingSignal,
                    onConsumedNowPlayingSignal = { openNowPlayingSignal = false }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mainViewModel.refreshPermissionsAndScan()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING, false)) {
            openNowPlayingSignal = true
        }
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                mainViewModel.handleIncomingViewIntent(uri, intent.type)
            }
        }
    }
}
