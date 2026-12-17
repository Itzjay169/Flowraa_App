package com.flowra.flowra

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.ui.navigation.FlowraaAppRoot
import com.flowra.flowra.ui.navigation.FlowraaRoutes
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsManager: SettingsManager

    companion object {
        const val EXTRA_NOTIFICATION_PAYLOAD = "notification_payload"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        val deepLinkRoute = parseDeepLinkRoute(intent)

        setContent {
            FlowraaAppRoot(
                settingsManager = settingsManager,
                initialDeepLinkRoute = deepLinkRoute,
            )
        }
    }

    private fun parseDeepLinkRoute(intent: Intent?): String? {
        val payload = intent?.getStringExtra(EXTRA_NOTIFICATION_PAYLOAD) ?: return null
        val parts = payload.split(":")
        if (parts.isEmpty()) return null
        return when (parts[0]) {
            "studylock" -> FlowraaRoutes.STUDY_LOCK
            "task" -> {
                val id = parts.getOrNull(1)?.toIntOrNull()
                if (id != null) FlowraaRoutes.focusRoute(id) else null
            }

            else -> null
        }
    }
}
