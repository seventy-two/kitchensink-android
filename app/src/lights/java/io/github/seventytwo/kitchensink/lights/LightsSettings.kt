package io.github.seventytwo.kitchensink.lights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.seventytwo.kitchensink.data.Config
import io.github.seventytwo.kitchensink.data.ThemeChoice
import io.github.seventytwo.kitchensink.ui.LocalMetrics
import io.github.seventytwo.kitchensink.ui.LocalPalette
import io.github.seventytwo.kitchensink.ui.tappable

/**
 * The lights app's few settings, as a draft kept on Save: the server and
 * its token, and the theme. Cancel (or back) leaves them as they were.
 */
@Composable
fun LightsSettings(config: Config, onSave: (Config) -> Unit, onCancel: () -> Unit, inset: Modifier = Modifier) {
    val p = LocalPalette.current
    val mt = LocalMetrics.current
    var draft by remember { mutableStateOf(config) }
    val fieldColours = OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.text, unfocusedTextColor = p.text, focusedBorderColor = p.accent, unfocusedBorderColor = p.border,
        cursorColor = p.accent, focusedContainerColor = p.frame, unfocusedContainerColor = p.frame,
    )

    @Composable
    fun heading(text: String) {
        Spacer(Modifier.height(14.dp))
        Text(text, style = mt.caption, color = p.muted)
        Spacer(Modifier.height(2.dp))
    }

    @Composable
    fun button(label: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
        Box(
            modifier.background(if (primary) p.accent else p.frame).tappable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text(label, style = mt.heading, color = if (primary) (if (p.dark) Color.Black else Color.White) else p.text) }
    }

    Box(Modifier.fillMaxSize().background(p.bg), contentAlignment = Alignment.TopCenter) {
        Column(inset.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Settings", style = mt.title, color = p.heading)
            heading("Server")
            OutlinedTextField(
                draft.url, { draft = draft.copy(url = it) }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("https://example.com/kitchensink", color = p.muted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), colors = fieldColours, textStyle = mt.body,
            )
            heading("Token")
            OutlinedTextField(
                draft.token, { draft = draft.copy(token = it) }, Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), colors = fieldColours, textStyle = mt.body,
            )
            heading("Theme")
            for ((v, label) in listOf(ThemeChoice.System to "As the phone", ThemeChoice.Light to "Light", ThemeChoice.Dark to "Dark", ThemeChoice.Retro to "Retro")) {
                Row(Modifier.fillMaxWidth().tappable { draft = draft.copy(theme = v) }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(v == draft.theme, null, colors = RadioButtonDefaults.colors(selectedColor = p.accent, unselectedColor = p.muted))
                    Text(label, style = mt.body, color = p.text, modifier = Modifier.padding(start = 8.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().tappable { draft = draft.copy(oled = draft.oled.copy(black = !draft.oled.black)) }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("True black", style = mt.body, color = p.text)
                    Text("Black behind everything in the dark theme", style = mt.caption, color = p.muted)
                }
                Switch(
                    draft.oled.black, null,
                    colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = Color.White, uncheckedTrackColor = p.frame, uncheckedThumbColor = p.muted, uncheckedBorderColor = p.border),
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                button("Save", true) { onSave(draft.copy(url = draft.url.trim(), token = draft.token.trim())) }
                if (config.configured) button("Cancel", false, onClick = onCancel)
            }
        }
    }
}
