package com.bharath.homeforge

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.reminders.RestTimerNotifier
import com.bharath.homeforge.ui.HomeForgeApp
import com.bharath.homeforge.ui.theme.HomeForgeTheme

class MainActivity : ComponentActivity() {

    private var request by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Not after a rotation or restore: the same intent would start a second workout.
        if (savedInstanceState == null) request = LaunchRequest.from(intent)
        RestTimerNotifier.removeOldChannels(this)
        enableEdgeToEdge()
        setContent {
            val prefs by remember { UserPrefsRepository.get(this) }.userPrefs.collectAsStateWithLifecycle()
            HomeForgeTheme(prefs.themeMode) {
                HomeForgeApp(request, onRequestHandled = { request = null })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        RestTimerNotifier.appOnScreen = true
        RestTimerNotifier.dismiss(this)
    }

    override fun onStop() {
        RestTimerNotifier.appOnScreen = false
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        request = LaunchRequest.from(intent)
    }
}
