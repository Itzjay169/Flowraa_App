package com.flowra.flowra

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.flowra.flowra.core.update.AppUpdateManager
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.ui.navigation.FlowraaAppRoot
import com.flowra.flowra.ui.navigation.FlowraaRoutes
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsManager: SettingsManager

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    companion object {
        const val EXTRA_NOTIFICATION_PAYLOAD = "notification_payload"

        fun parseDeepLinkRoute(intent: Intent?): String? {
            val payload = intent?.getStringExtra(EXTRA_NOTIFICATION_PAYLOAD) ?: return null
            val parts = payload.split(":")
            if (parts.isEmpty()) return null
            return when (parts[0]) {
                "studylock" -> FlowraaRoutes.STUDY_LOCK
                "task", "prealert" -> {
                    val id = parts.getOrNull(1)?.toIntOrNull()
                    if (id != null) FlowraaRoutes.focusRoute(id) else null
                }

                else -> null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()

        pendingDeepLinkRoute = parseDeepLinkRoute(intent)
        appUpdateManager.checkForUpdatesIfNeeded()

        setContent {
            FlowraaAppRoot(
                settingsManager = settingsManager,
                appUpdateManager = appUpdateManager,
                pendingDeepLinkRoute = pendingDeepLinkRoute,
                onDeepLinkConsumed = { pendingDeepLinkRoute = null },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        appUpdateManager.onAppResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLinkRoute(intent)?.let { route ->
            pendingDeepLinkRoute = route
        }
    }
}
