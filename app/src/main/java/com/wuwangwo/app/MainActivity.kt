package com.wuwangwo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wuwangwo.app.ui.ExternalLaunchRequest
import com.wuwangwo.app.ui.MainScreen
import com.wuwangwo.app.ui.MainViewModel
import com.wuwangwo.app.ui.theme.WuWangWoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as WuWangWoApp).repository)
    }

    private var launchRequest by mutableStateOf<ExternalLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            parseLaunchIntent(intent)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            WuWangWoTheme(
                fontStyle = state.prefs.fontStyle,
                fontScale = state.prefs.fontScale,
                customFontPath = state.prefs.customFontPath
            ) {
                MainScreen(
                    viewModel = viewModel,
                    launchRequest = launchRequest,
                    onConsumeLaunchRequest = { launchRequest = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseLaunchIntent(intent)
    }

    private fun parseLaunchIntent(intent: Intent?) {
        val quickType = intent?.getStringExtra("quick_type")
        val openType = intent?.getStringExtra("open_type")
        val targetId = intent?.getLongExtra("target_id", -1L) ?: -1L
        if (!quickType.isNullOrBlank() || !openType.isNullOrBlank()) {
            launchRequest = ExternalLaunchRequest(
                quickType = quickType,
                openType = openType,
                targetId = targetId
            )
        }
    }
}
