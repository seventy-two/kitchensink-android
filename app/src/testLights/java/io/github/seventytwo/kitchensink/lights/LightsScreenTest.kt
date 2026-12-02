package io.github.seventytwo.kitchensink.lights

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.seventytwo.kitchensink.model.json
import io.github.seventytwo.kitchensink.model.parseSnapshot
import io.github.seventytwo.kitchensink.model.switchesPanel
import io.github.seventytwo.kitchensink.net.ConnState
import io.github.seventytwo.kitchensink.ui.KitchensinkTheme
import io.github.seventytwo.kitchensink.ui.LocalPanelState
import io.github.seventytwo.kitchensink.ui.Metrics
import io.github.seventytwo.kitchensink.ui.Palette
import io.github.seventytwo.kitchensink.ui.PanelState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config as Robo
import org.robolectric.annotation.GraphicsMode

/**
 * The lights app's screen from the test sample's lights: how it groups
 * them, the row for everything, and pictures at phone size in
 * app/build/screenshots/ (lights-*.png) for a look.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Robo(sdk = [36])
class LightsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val sample = json.parseToJsonElement(javaClass.getResource("/sample.json")!!.readText()).jsonObject
    private val snapshots = (sample["monitors"] as JsonArray).map(::parseSnapshot)
    private val lights = switchesPanel(snapshots)!!
    private val block = lightsBlock(lights)!!

    @Test
    fun roomsAreCardsOfTheirOwn() {
        val cards = lightCards(block)
        // Each room's card starts with its own row, then its lights.
        for (c in cards.filter { it.size > 1 && isRoom(it.first()) }) assertTrue(c.drop(1).none(::isRoom))
        // Every light is on exactly one card, in order.
        assertEquals(block.items.map { it.id }, cards.flatten().map { it.id })
    }

    @Test
    fun everythingIsOnWhileAnyLightIs() {
        val all = allItem(block, emptyMap(), lights.monitor)
        assertEquals(AllId, all.id)
        val anyOn = block.items.any { !isRoom(it) && !it.done }
        assertEquals(!anyOn, all.done)
        // Every light switched off by hand: everything's off.
        val off = block.items.associate { "${lights.monitor}/${it.id}" to true }
        assertTrue(allItem(block, off, lights.monitor).done)
        assertFalse(all.colour?.presets.isNullOrEmpty())
    }

    private fun shot(name: String, palette: Palette, state: LightsState = LightsState(true, snapshots, ConnState.Connected, "")) {
        compose.setContent {
            KitchensinkTheme(palette, Metrics.of(compact = true, retro = palette.retro)) {
                CompositionLocalProvider(LocalPanelState provides PanelState()) { LightsScreen(state, onSettings = {}) }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test @Robo(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun phoneDark() {
        shot("lights-phone-dark", Palette.Dark)
        compose.onNodeWithText("Everything").assertExists()
    }

    @Test @Robo(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun phoneLight() = shot("lights-phone-light", Palette.Light)

    @Test @Robo(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun phoneRetro() = shot("lights-phone-retro", Palette.Retro)

    @Test @Robo(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun notSetUp() {
        shot("lights-not-set-up", Palette.Dark, LightsState(false, emptyList(), ConnState.NotConfigured, ""))
        compose.onNodeWithText("Set up").assertExists()
    }

    @Test @Robo(qualifiers = "w411dp-h891dp-port-xxhdpi")
    fun offline() = shot("lights-offline", Palette.Dark, LightsState(true, snapshots, ConnState.Offline, "timeout"))
}
