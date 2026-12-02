// The lights app's one screen: every light from the server's lights
// monitor, a room's lights together on a card under the room's own row,
// with a row for everything at the top. The rows are the dashboard's own
// (SwitchTile), so they look and work the same: tap to switch, drag the
// line for brightness, the swatch for colour. Nothing here depends on the
// activity, so the screenshot tests draw it as it is.
package io.github.seventytwo.kitchensink.lights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.seventytwo.kitchensink.model.Block
import io.github.seventytwo.kitchensink.model.Colour
import io.github.seventytwo.kitchensink.model.Item
import io.github.seventytwo.kitchensink.model.Slider
import io.github.seventytwo.kitchensink.model.Snapshot
import io.github.seventytwo.kitchensink.model.switchesPanel
import io.github.seventytwo.kitchensink.net.ConnState
import io.github.seventytwo.kitchensink.ui.BulbIcon
import io.github.seventytwo.kitchensink.ui.IconButtonSmall
import io.github.seventytwo.kitchensink.ui.LocalMetrics
import io.github.seventytwo.kitchensink.ui.LocalPalette
import io.github.seventytwo.kitchensink.ui.LocalPanelState
import io.github.seventytwo.kitchensink.ui.SwitchTile
import io.github.seventytwo.kitchensink.ui.bevel
import io.github.seventytwo.kitchensink.ui.buttonGroups
import io.github.seventytwo.kitchensink.ui.tappable

/** The bulb's colour while a light's on without a colour of its own, as on the dashboard's buttons. */
private val WarmBulb = Color(0xFFFFD68C)

/** The server's row for every light at once: the lights monitor takes "all" for each action. */
const val AllId = "all"

/** What the lights screen draws. */
data class LightsState(
    val configured: Boolean,
    val snapshots: List<Snapshot>,
    val conn: ConnState,
    val error: String,
)

/** The lights monitor's switches block: the open panel's, or its short view's if that's all there is. */
fun lightsBlock(s: Snapshot): Block? =
    s.blocks.firstOrNull { it.type == "checklist" && it.switches } ?: s.summaryBlock

/**
 * The block's lights as cards: a room (its own row, then its numbered
 * lights) a card each, and lights in no room together on one card between
 * them, in the server's order.
 */
fun lightCards(b: Block): List<List<Item>> {
    val out = mutableListOf<MutableList<Item>>()
    var loose = false
    for (g in buttonGroups(b)) {
        if (g.size == 1 && loose) out.last() += g[0]
        else out += g.toMutableList()
        loose = g.size == 1
    }
    return out
}

/** Whether [it] is a room's own row ("room:Hallway"), which switches the room's lights together. */
fun isRoom(it: Item) = it.id.startsWith("room:")

/**
 * A row for every light at once, made here as the monitor sends none: on
 * while any light's on, its line at their average brightness, and the
 * colours any of them take.
 */
fun allItem(b: Block, ticked: Map<String, Boolean>, monitor: String): Item {
    val lights = b.items.filter { !isRoom(it) }
    val on = lights.filter { !(ticked["$monitor/${it.id}"] ?: it.done) }
    val levels = on.mapNotNull { it.slider?.value?.takeIf { v -> v > 0 } }
    val slider = lights.firstNotNullOfOrNull { it.slider }?.let { Slider(if (levels.isEmpty()) 0 else levels.average().toInt(), it.action, it.hint) }
    val colours = lights.mapNotNull { it.colour }
    val shared = on.mapNotNull { it.colour?.value?.ifEmpty { null } }.distinct().singleOrNull() ?: ""
    val colour = colours.firstOrNull()?.let { c ->
        Colour(shared, c.action, colours.any { it.wheel }, colours.flatMap { it.presets }.distinctBy { it.value })
    }
    return Item(title = "Everything", id = AllId, done = on.isEmpty(), slider = slider, colour = colour)
}

/**
 * The screen: the app's name and how many are on, then the lights. Before
 * it's set up, or while the lights haven't come, it says so instead.
 * The background fills the screen; [inset] keeps the rest clear of the
 * system bars.
 */
@Composable
fun LightsScreen(state: LightsState, onSettings: () -> Unit, inset: Modifier = Modifier) {
    val p = LocalPalette.current
    val mt = LocalMetrics.current
    val ticked = LocalPanelState.current.ticked
    val s = switchesPanel(state.snapshots)
    val b = s?.let(::lightsBlock)
    val anyOn = b != null && b.items.any { !isRoom(it) && !(ticked["${s.monitor}/${it.id}"] ?: it.done) }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(p.bgTop, p.bgBottom))), contentAlignment = Alignment.TopCenter) {
        Column(inset.widthIn(max = 600.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(BulbIcon, null, Modifier.size(24.dp), tint = if (anyOn) WarmBulb else p.muted)
                Spacer(Modifier.width(8.dp))
                Text("lights", style = mt.title, color = p.heading)
                Spacer(Modifier.weight(1f))
                val summary = s?.summary?.firstOrNull()?.value ?: ""
                if (summary.isNotEmpty()) Text(summary, style = mt.caption, color = if (anyOn) p.accent else p.muted)
                IconButtonSmall(Icons.Filled.Settings, "Settings", size = 44.dp, iconSize = 20.dp, tint = p.text, onClick = onSettings)
            }
            val status = when {
                !state.configured -> ""
                state.conn == ConnState.Offline -> "Offline" + if (state.error.isNotEmpty()) ": ${state.error}" else ""
                state.conn == ConnState.Connecting && b != null -> "Reconnecting…"
                s != null && s.error.isNotEmpty() -> s.error
                else -> ""
            }
            if (status.isNotEmpty()) Text(status, style = mt.caption, color = p.warn, modifier = Modifier.padding(horizontal = 16.dp))
            when {
                !state.configured -> Message("Set up the server to see your lights.", "Set up", onSettings)
                b == null || s == null -> Message(
                    when {
                        state.conn != ConnState.Connected || state.snapshots.isEmpty() -> "Fetching the lights…"
                        else -> "This server has no lights."
                    },
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = AllId) { LightCard(s.monitor, listOf(allItem(b, ticked, s.monitor)), ticked) }
                    items(lightCards(b), key = { it.first().id }) { LightCard(s.monitor, it, ticked) }
                }
            }
        }
    }
}

/** One card of lights: a room's own row first, a little apart from its lights, which sit in under it. */
@Composable
private fun LightCard(monitor: String, items: List<Item>, ticked: Map<String, Boolean>) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.card).bevel().padding(horizontal = 8.dp, vertical = 4.dp)) {
        for (it in items) {
            val done = ticked["$monitor/${it.id}"] ?: it.done
            if (isRoom(it)) {
                SwitchTile(monitor, it, done)
                Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(1.dp).background(p.border))
            } else {
                val inRoom = items.first().let(::isRoom)
                Box(if (inRoom) Modifier.padding(start = 14.dp) else Modifier) { SwitchTile(monitor, it, done) }
            }
        }
    }
}

@Composable
private fun Message(text: String, button: String = "", onClick: () -> Unit = {}) {
    val p = LocalPalette.current
    val mt = LocalMetrics.current
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = mt.body, color = p.muted)
        if (button.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Box(Modifier.background(p.accent).tappable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text(button, style = mt.heading, color = if (p.dark) Color.Black else Color.White)
            }
        }
    }
}
