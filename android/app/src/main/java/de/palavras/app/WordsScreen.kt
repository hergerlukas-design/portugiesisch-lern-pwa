package de.palavras.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val CORE_KEY = "kern"
private const val EXTRA_KEY = "extra"

@Composable
fun WordsScreen(m: AppModel) {
    val p = LocalPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    var theme by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("") }
    var openId by rememberSaveable { mutableStateOf("") }
    val cards = m.state.cards
    val hits = remember(query, theme, status, cards) {
        m.lex.search(query) { w ->
            val inTheme = when (theme) {
                "" -> true
                CORE_KEY -> w.rank <= CORE
                EXTRA_KEY -> w.rank > CORE
                else -> w.theme == theme
            }
            inTheme && (status.isEmpty() || statusOf(cards[w.id]).name == status)
        }
    }
    Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Portugiesisch oder Deutsch suchen", color = p.soft) },
            textStyle = TextStyle(fontFamily = TextFont, fontSize = 16.sp), shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = p.tile, unfocusedContainerColor = p.tile, focusedTextColor = p.ink,
                unfocusedTextColor = p.ink, focusedBorderColor = p.roof, unfocusedBorderColor = p.line, cursorColor = p.cobalt,
            ),
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Picker(
                "Thema", theme,
                listOf("" to "Alle", CORE_KEY to "1.000 Kernwörter", EXTRA_KEY to "Alltags-Extra") + m.lex.themes.map { it to it },
                Modifier.weight(1f),
            ) { theme = it }
            Picker("Lernstand", status, listOf("" to "Alle") + Status.entries.map { it.name to it.label }, Modifier.weight(1f)) { status = it }
        }
        Text(if (hits.size == 1) "1 Wort" else "${hits.size} Wörter", Modifier.padding(vertical = 10.dp))
        if (hits.isEmpty()) {
            Panel { Text("Nichts gefunden. Prüfe die Schreibweise oder ändere die Filter.") }
        } else {
            CompositionLocalProvider(LocalContentColor provides p.ink) {
                LazyColumn(
                    Modifier.fillMaxWidth().background(p.tile, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    items(hits, key = { it.id }) { w ->
                        WordRow(m, w, cards[w.id], openId == w.id) { openId = if (openId == w.id) "" else w.id }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(m: AppModel, w: Word, card: Card?, open: Boolean, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val status = statusOf(card)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onToggle).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(w.full, fontFamily = WordFont, fontSize = 19.sp, lineHeight = 24.sp)
                    Text(w.de, color = p.soft)
                }
                if (status != Status.NEW) {
                    Text(status.label, Modifier.padding(start = 10.dp), color = if (status == Status.SOLID) p.good else p.cobalt, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
            Speak(m, w.spoken, w.pt)
        }
        if (open) {
            Text(w.ex)
            Text(w.exDe, color = p.soft)
            val rank = if (w.rank <= CORE) "Platz ${w.rank}" else "Alltags-Extra"
            val next = if (card == null) "" else " Nächste Wiederholung: ${dueText(card.due - m.day)}."
            Text("${w.kindName}. ${w.theme}. $rank.$next", Modifier.padding(vertical = 8.dp), color = p.soft, fontSize = 14.sp)
            Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status != Status.SOLID) Btn("Kann ich schon", look = Look.QUIET) { m.mark(w, true) }
                if (card != null) Btn("Auf neu setzen", look = Look.QUIET) { m.mark(w, false) }
            }
        }
        HorizontalDivider(color = p.line)
    }
}
