package app.advancedocrremote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import app.advancedocrremote.Language
import app.advancedocrremote.R

/** Sprachauswahl beim ersten Start. Die Texte wechseln sofort in die markierte Sprache. */
@Composable
fun LanguageScreen(current: String, modifier: Modifier = Modifier, done: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf(current) }
    val c = Language.wrap(LocalContext.current, code)
    val dir = if (code == "ar" || code == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Column(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(c.getString(R.string.language_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(c.getString(R.string.language_hint), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Surface(Modifier.weight(1f, fill = false).widthIn(max = 480.dp).fillMaxWidth(), MaterialTheme.shapes.large,
                MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) { LanguageList(code) { code = it } }
            }
            Spacer(Modifier.height(16.dp))
            Button({ done(code) }, Modifier.widthIn(max = 480.dp).fillMaxWidth().height(54.dp)) {
                Text(c.getString(R.string.next), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun LanguageList(selected: String, choose: (String) -> Unit) {
    Column {
        Language.ALL.forEach { (code, name) ->
            Row(Modifier.fillMaxWidth().selectable(code == selected, role = Role.RadioButton) { choose(code) }.padding(horizontal = 18.dp, vertical = 11.dp),
                Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                RadioButton(code == selected, null)
                Text(name, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
