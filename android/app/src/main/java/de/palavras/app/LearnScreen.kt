package de.palavras.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ACCENTS = listOf("ã", "õ", "ç", "á", "é", "í", "ó", "ú", "â", "ê", "ô", "à")

@Composable
fun LearnScreen(m: AppModel) {
    val p = LocalPalette.current
    val set = m.state.set
    val day = m.state.day(m.day)
    val done = day.sum
    val w = m.word
    val scroll = rememberScrollState()
    LaunchedEffect(w?.id) { scroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Segment(set.typing, listOf(false to "Karten", true to "Tippen"), Modifier.weight(1f)) { m.change(set.copy(typing = it)) }
            Segment(set.dir, listOf(Dir.PT_DE to "PT → DE", Dir.DE_PT to "DE → PT"), Modifier.weight(1f)) { m.change(set.copy(dir = it)) }
        }
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val total = done + m.plan.size
            Bar(if (total == 0) 0f else done.toFloat() / total, Modifier.weight(1f).clip(RoundedCornerShape(5.dp)), 10, p.on, p.well)
            Text("${m.plan.due.size} fällig, ${m.plan.fresh.size} neu", fontSize = 15.sp)
        }

        if (w == null) {
            Tile(340) {
                WordText(if (done > 0) "Für heute fertig" else "Gerade nichts fällig", 32.sp)
                Text(
                    if (done > 0) "${day.neu} neue Wörter und ${day.wdh} Wiederholungen geschafft." else "Hol dir neue Wörter oder wähle ein anderes Thema.",
                    Modifier.padding(vertical = 14.dp), textAlign = TextAlign.Center,
                )
                Btn("10 weitere Wörter lernen", look = Look.ACCENT) { m.tenMore() }
            }
        } else {
            WordTile(m, w)
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    m.open -> Answers(m, w)
                    set.typing -> TypeBox(m, w)
                    else -> Btn("Lösung zeigen", Modifier.fillMaxWidth()) { m.reveal() }
                }
            }
        }

        if (m.canUndo) Btn("Letzte Bewertung zurücknehmen", Modifier.fillMaxWidth().padding(top = 12.dp), Look.QUIET) { m.undo() }
        SettingsBox(m)
    }
}

@Composable
private fun WordTile(m: AppModel, w: Word) {
    val p = LocalPalette.current
    val ptFront = m.state.set.dir == Dir.PT_DE
    val fresh = w.id !in m.state.cards
    val front = if (ptFront) w.full else w.de
    Tile(if (m.state.set.typing && !m.open) 240 else 340) {
        Text(if (fresh) "Neues Wort" else w.kindName, color = p.soft, fontSize = 15.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f, fill = false)) { WordText(front, if (front.length > 22) 26.sp else if (front.length > 12) 32.sp else 42.sp) }
            if (ptFront) Speak(m, w.spoken, w.pt)
        }
        if (m.open) {
            HorizontalDivider(Modifier.padding(vertical = 14.dp), thickness = 2.dp, color = p.line)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f, fill = false)) {
                    if (ptFront) Text(w.de, fontSize = 22.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    else WordText(w.full, 30.sp)
                }
                if (!ptFront) Speak(m, w.spoken, w.pt)
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(w.ex, Modifier.weight(1f, fill = false), fontSize = 17.sp, textAlign = TextAlign.Center)
                Speak(m, w.ex, "Beispielsatz")
            }
            Text(w.exDe, color = p.soft, textAlign = TextAlign.Center)
        } else if (fresh && !ptFront) {
            Text(w.kindName, color = p.soft, fontSize = 15.sp)
        }
    }
}

@Composable
private fun TypeBox(m: AppModel, w: Word) {
    val p = LocalPalette.current
    val ptFront = m.state.set.dir == Dir.PT_DE
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val check = { if (m.check()) focusManager.clearFocus() }
    LaunchedEffect(w.id) { focus.requestFocus() }

    Text(if (ptFront) "Bedeutung auf Deutsch" else "Auf Portugiesisch", fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = m.answer, onValueChange = m::type,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            textStyle = TextStyle(fontFamily = TextFont, fontSize = 18.sp),
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { check() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = p.tile, unfocusedContainerColor = p.tile,
                focusedTextColor = p.ink, unfocusedTextColor = p.ink,
                focusedBorderColor = p.roof, unfocusedBorderColor = p.line, cursorColor = p.cobalt,
            ),
        )
        Btn("Prüfen") { check() }
    }
    if (!ptFront) {
        ACCENTS.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { c ->
                    Box(
                        Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(6.dp)).background(p.well)
                            .clickable(role = Role.Button) { m.insert(c) },
                        contentAlignment = Alignment.Center,
                    ) { Text(c, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
    if (m.verdict == Verdict.SYNONYM) {
        Text("Das passt auch, gesucht ist aber ein anderes Wort. Versuch es noch einmal.", fontWeight = FontWeight.SemiBold)
    }
    Btn("Weiß ich nicht", Modifier.fillMaxWidth(), Look.QUIET) { m.giveUp(); focusManager.clearFocus() }
}

@Composable
private fun Answers(m: AppModel, w: Word) {
    val v = m.verdict
    if (v != null) {
        Text(
            when {
                v == Verdict.OK -> "Richtig!"
                v == Verdict.ACCENT -> "Richtig, aber achte auf die Akzente."
                m.answer.text.isNotBlank() -> "Leider nicht. Deine Antwort: ${m.answer.text}"
                else -> "Kein Problem, das Wort kommt gleich wieder."
            },
            fontWeight = FontWeight.Bold, fontSize = 17.sp,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (v == Verdict.WRONG) {
            Btn("Weiter", Modifier.weight(1f)) { m.grade(Grade.AGAIN) }
            if (m.answer.text.isNotBlank()) Btn("War doch richtig", Modifier.weight(1f), Look.QUIET) { m.grade(Grade.GOOD) }
        } else {
            Grade.entries.filter { v == null || it != Grade.AGAIN }.forEach { g ->
                GradeBtn(g.label, span(review(m.state.cards[w.id], g, m.day).ivl), Modifier.weight(1f)) { m.grade(g) }
            }
        }
    }
}

@Composable
private fun SettingsBox(m: AppModel) {
    val p = LocalPalette.current
    val set = m.state.set
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    Text(
        if (open) "Einstellungen ausblenden" else "Einstellungen",
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }.padding(vertical = 16.dp),
        fontWeight = FontWeight.SemiBold,
    )
    if (!open) return
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Picker("Neue Wörter aus", set.theme, listOf("" to "allen Themen, häufigste zuerst") + m.lex.themes.map { it to it }) {
                m.change(set.copy(theme = it))
            }
            Picker("Neue Wörter pro Tag", set.perDay, (listOf(5, 10, 15, 20, 30, 50) + set.perDay).distinct().sorted().map { it to "$it" }) {
                m.change(set.copy(perDay = it))
            }
            if (m.speech.voice != Voice.NONE) {
                Row(
                    Modifier.fillMaxWidth().toggleable(value = set.audio, role = Role.Switch) { m.change(set.copy(audio = it)) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Wörter automatisch vorlesen", Modifier.weight(1f))
                    Switch(checked = set.audio, onCheckedChange = null)
                }
            }
            if (m.speech.voice != Voice.PORTUGAL) {
                Text(
                    if (m.speech.voice == Voice.BRAZIL) "Dein Handy hat nur eine brasilianische Stimme. Für die europäische Aussprache installiere „Portugiesisch (Portugal)“."
                    else "Zum Vorlesen fehlt eine portugiesische Stimme. Installiere „Portugiesisch (Portugal)“.",
                    color = p.soft, fontSize = 15.sp,
                )
                Btn("Stimme installieren", look = Look.QUIET) {
                    try {
                        context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
                    } catch (_: ActivityNotFoundException) {
                        try {
                            context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                        } catch (_: ActivityNotFoundException) {
                            // Gerät ohne Einstellungen für die Sprachausgabe.
                        }
                    }
                }
            }
        }
    }
}
