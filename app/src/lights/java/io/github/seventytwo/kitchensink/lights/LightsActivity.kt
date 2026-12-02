package io.github.seventytwo.kitchensink.lights

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.seventytwo.kitchensink.KitchensinkApp
import io.github.seventytwo.kitchensink.data.ThemeChoice
import io.github.seventytwo.kitchensink.ui.Actions
import io.github.seventytwo.kitchensink.ui.KitchensinkTheme
import io.github.seventytwo.kitchensink.ui.LocalActions
import io.github.seventytwo.kitchensink.ui.LocalPanelState
import io.github.seventytwo.kitchensink.ui.Metrics
import io.github.seventytwo.kitchensink.ui.Palette
import io.github.seventytwo.kitchensink.ui.PanelState
import io.github.seventytwo.kitchensink.ui.openUrl

/** The lights app: the lights screen, or its settings. */
class LightsActivity : ComponentActivity() {
    private val hub get() = (application as KitchensinkApp).hub

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setupFromIntent(intent)
        setContent { Root() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setupFromIntent(intent)
    }

    /**
     * Takes the server and token from the launching intent, as the
     * dashboard does (adb shell am start -n <package>/…LightsActivity
     * --es url https://… --es token …). Only before it's set up.
     */
    private fun setupFromIntent(intent: Intent?) {
        val url = intent?.getStringExtra("url") ?: return
        val token = intent.getStringExtra("token") ?: return
        if (hub.config.value.configured) return
        hub.update { it.copy(url = url.trim(), token = token.trim()) }
    }

    @Composable
    private fun Root() {
        val config by hub.config.collectAsStateWithLifecycle()
        val snapshots by hub.snapshots.collectAsStateWithLifecycle()
        val conn by hub.connState.collectAsStateWithLifecycle()
        val error by hub.connError.collectAsStateWithLifecycle()
        val ticked by hub.ticked.collectAsStateWithLifecycle()
        val refreshing by hub.refreshing.collectAsStateWithLifecycle()
        val drafts = remember { mutableStateMapOf<String, String>() }
        var settingsOpen by rememberSaveable { mutableStateOf(false) }
        val context = LocalContext.current
        LaunchedEffect(Unit) { if (!config.configured) settingsOpen = true }

        val dark = when (config.theme) {
            ThemeChoice.System -> isSystemInDarkTheme()
            ThemeChoice.Light -> false
            ThemeChoice.Dark, ThemeChoice.Retro -> true
        }
        val palette = when {
            config.theme == ThemeChoice.Retro -> Palette.Retro
            config.oled.black && dark -> Palette.Oled
            dark -> Palette.Dark
            else -> Palette.Light
        }
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !palette.dark

        val actions = remember {
            object : Actions {
                override fun open(url: String) = openUrl(context, url)
                override fun refresh(monitor: String) = hub.refresh(monitor)
                override fun toggle(monitor: String, id: String, done: Boolean) = hub.toggle(monitor, id, done)
                override fun delete(monitor: String, id: String) = hub.delete(monitor, id)
                override fun move(monitor: String, id: String, up: Boolean) = hub.move(monitor, id, up)
                override fun add(monitor: String, text: String) = hub.add(monitor, text)
                override fun send(monitor: String, type: String, id: String, text: String, done: Boolean?) =
                    hub.send(monitor, type, id, text, done)
            }
        }
        KitchensinkTheme(palette, Metrics.of(compact = true, retro = palette.retro)) {
            CompositionLocalProvider(
                LocalActions provides actions,
                LocalPanelState provides PanelState(ticked, refreshing.keys, System.currentTimeMillis() / 1000, drafts),
            ) {
                if (settingsOpen) {
                    BackHandler(config.configured) { settingsOpen = false }
                    LightsSettings(
                        config,
                        onSave = {
                            hub.update { _ -> it }
                            settingsOpen = false
                        },
                        onCancel = { settingsOpen = false },
                        inset = Modifier.safeDrawingPadding(),
                    )
                } else {
                    // The background runs under the bars; the lights stay clear of them.
                    LightsScreen(LightsState(config.configured, snapshots, conn, error), onSettings = { settingsOpen = true }, inset = Modifier.safeDrawingPadding())
                }
            }
        }
    }
}
