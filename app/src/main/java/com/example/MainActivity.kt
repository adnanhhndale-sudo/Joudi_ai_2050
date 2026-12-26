package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ai.DeviceReadinessChecker
import com.example.ai.GeminiFirebaseEngine
import com.example.ai.NetworkMonitor
import com.example.ai.OnDeviceLocalEngine
import com.example.data.ChatRepository
import com.example.data.local.JoudDatabase
import com.example.data.local.PreferencesStore
import com.example.ui.ChatScreen
import com.example.ui.ChatViewModel
import com.example.ui.theme.JoudAiTheme
import com.example.voice.VoiceController

class MainActivity : ComponentActivity() {

    private lateinit var chatViewModel: ChatViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars matching our cyber-obsidian canvas.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // STEP 3: Wire repositories, engines, voice controller, and ViewModel.
        val database = JoudDatabase.getInstance(applicationContext)
        val repository = ChatRepository(database.joudDao())
        val preferencesStore = PreferencesStore(applicationContext)
        val networkMonitor = NetworkMonitor(applicationContext)
        val readinessChecker = DeviceReadinessChecker(applicationContext)
        val onlineEngine = GeminiFirebaseEngine(applicationContext, networkMonitor)
        val offlineEngine = OnDeviceLocalEngine(readinessChecker, preferencesStore)
        val voiceController = VoiceController(applicationContext)

        val factory = ChatViewModel.Factory(
            context = applicationContext,
            repository = repository,
            preferencesStore = preferencesStore,
            networkMonitor = networkMonitor,
            readinessChecker = readinessChecker,
            onlineEngine = onlineEngine,
            offlineEngine = offlineEngine,
            voiceController = voiceController
        )
        chatViewModel = ViewModelProvider(this, factory)[ChatViewModel::class.java]

        // STEP 4: Render Compose UI in forced Arabic RTL cyber-dark theme.
        setContent {
            JoudAiTheme {
                ChatScreen(viewModel = chatViewModel)
            }
        }
    }
}
