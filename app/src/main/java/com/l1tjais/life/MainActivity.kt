package com.l1tjais.life

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.l1tjais.life.data.LifeStore
import com.l1tjais.life.data.ScreenInfo
import com.l1tjais.life.data.ScreenTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import com.l1tjais.life.ui.GoLive
import com.l1tjais.life.ui.LifeTheme
import com.l1tjais.life.ui.MainShell
import com.l1tjais.life.ui.Onboarding
import com.l1tjais.life.ui.SettingsScreen
import com.l1tjais.life.update.UpdateState
import com.l1tjais.life.update.Updater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var store: LifeStore
    private lateinit var updater: Updater
    private val screen = MutableStateFlow(ScreenInfo())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = LifeStore(applicationContext)
        updater = Updater(applicationContext)

        setContent {
            LifeTheme {
                val state by store.state.collectAsState()
                val update by updater.state.collectAsState()
                val screenInfo by screen.collectAsState()
                var page by remember { mutableStateOf("main") }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) { updater.checkAndDownload() }
                // Screen time refreshes every minute while the app is open.
                LaunchedEffect(state.screenLimitMinutes) {
                    while (true) { refreshScreen(); delay(60_000) }
                }

                val install: () -> Unit = {
                    val u = updater.state.value
                    if (u is UpdateState.Ready) {
                        if (updater.canInstall()) updater.install(u.file)
                        else {
                            Toast.makeText(this@MainActivity, "Allow Life Reimagined to install updates, then come back and tap Update again.", Toast.LENGTH_LONG).show()
                            updater.openInstallPermission()
                        }
                    }
                }

                AnimatedContent(
                    targetState = if (!state.onboarded) "onboarding" else page,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screens",
                ) { s ->
                    when (s) {
                        "onboarding" -> Onboarding { fresh -> store.update { fresh } }
                        "settings" -> SettingsScreen(
                            state = state,
                            update = update,
                            onChange = store::update,
                            onCheck = { scope.launch { updater.checkAndDownload(manual = true) } },
                            onInstall = install,
                            onBack = { page = "main" },
                        )
                        "golive" -> GoLive(state) { finishAndRemoveTask() }
                        else -> MainShell(
                            state = state,
                            screen = screenInfo,
                            update = update,
                            onAllowScreen = { ScreenTime.openAccessSettings(this@MainActivity) },
                            onChange = store::update,
                            onInstall = install,
                            onSettings = { page = "settings" },
                            onGoLive = { page = "golive" },
                            onLogged = { kind -> Toast.makeText(this@MainActivity, "$kind saved", Toast.LENGTH_SHORT).show() },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        store.refreshDay()
        lifecycleScope.launch { updater.checkAndDownload() }
        lifecycleScope.launch { refreshScreen() }
    }

    private suspend fun refreshScreen() {
        val limit = store.state.value.screenLimitMinutes
        screen.value = withContext(Dispatchers.IO) { runCatching { ScreenTime.read(applicationContext, limit) }.getOrDefault(ScreenInfo()) }
    }
}
