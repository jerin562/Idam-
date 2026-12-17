package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.firebase.configureAppCheck
import com.example.core.navigation.IdamAppShell
import com.example.ui.IdamMainViewModel

class MainActivity : ComponentActivity() {
    private var deepLinkSpotId by mutableStateOf<String?>(null)

    @SuppressLint("UnusedBoxWithConstraintsScope")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE any UI, ViewModel, or Firebase operation
        configureAppCheck(this, intent)

        deepLinkSpotId = extractSpotIdFromIntent(intent)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: IdamMainViewModel = viewModel()
            BoxWithConstraints {
                val useWideNavigationRail = maxWidth >= 600.dp
                IdamAppShell(
                    mainViewModel = mainViewModel,
                    initialDeepLinkSpotId = deepLinkSpotId,
                    useWideNavigationRail = useWideNavigationRail
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractSpotIdFromIntent(intent)?.let { deepLinkSpotId = it }
    }

    private fun extractSpotIdFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme == "idam" && data.host == "destination") {
            return data.lastPathSegment?.takeIf { it.isNotBlank() }
        }
        return null
    }
}
