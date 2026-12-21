package de.palavras.app

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

private const val BAD = "Das ist kein gültiger Lernstand. Dein bisheriger Stand ist unverändert."
private fun num(n: Int) = String.format(Locale.GERMANY, "%,d", n)

@Composable
fun StatsScreen(m: AppModel) {
    val p = LocalPalette.current
    val s = m.state
    val total = m.lex.words.size
    val solid = s.cards.values.count { statusOf(it) == Status.SOLID }
    val training = s.cards.size - solid

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Title(if (s.cards.isEmpty()) "Noch keine Wörter gelernt" else "${num(s.cards.size)} Wörter angefangen")
        Panel {
            Box(Modifier.fillMaxWidth().height(24.dp).background(p.wash)) {
                Box(Modifier.fillMaxWidth(s.cards.size.toFloat() / total).fillMaxHeight().background(p.cobalt))
                Box(Modifier.fillMaxWidth(solid.toFloat() / total).fillMaxHeight().background(p.good))
            }
            Row(Modifier.padding(top = 12.dp)) {
                Figure(solid, "sicher", p.good, Modifier.weight(1f))
                Figure(training, "im Training", p.cobalt, Modifier.weight(1f))
                Figure(total - s.cards.size, "neu", p.ink, Modifier.weight(1f))
            }
            Text("Sicher heißt: Die nächste Pause beträgt mindestens $SOLID_DAYS Tage.", Modifier.padding(top = 10.dp), color = p.soft, fontSize = 15.sp)
        }
        TwoWeeks(m)
        Panel {
            Heading("Fortschritt nach Thema")
            m.lex.themes.forEach { t ->
                val ws = m.lex.words.filter { it.theme == t }
                val k = ws.count { it.id in s.cards }
                Row(Modifier.padding(top = 10.dp)) {
                    Text(t, Modifier.weight(1f))
                    Text("$k von ${ws.size}", color = p.soft)
                }
                Bar(k.toFloat() / ws.size)
            }
        }
        Backup(m)
        Text(
            "Version ${BuildConfig.VERSION_NAME}. Reihenfolge nach der Häufigkeitsliste FrequencyWords von Hermit Dave " +
                "(github.com/hermitdave/FrequencyWords, OpenSubtitles 2018), bearbeitet, CC BY-SA 4.0. " +
                "Übersetzungen und Beispielsätze hat eine KI erstellt, sie können Fehler enthalten.",
            fontSize = 14.sp, lineHeight = 20.sp,
        )
    }
}

@Composable
private fun Figure(n: Int, label: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(num(n), color = color, fontFamily = WordFont, fontSize = 30.sp, lineHeight = 34.sp)
        Text(label, color = LocalPalette.current.soft, fontSize = 15.sp)
    }
}

@Composable
private fun TwoWeeks(m: AppModel) {
    val p = LocalPalette.current
    val s = m.state
    val days = (m.day - 13..m.day).toList()
    val top = maxOf(1, days.maxOf { s.day(it).sum })
    val streak = s.streak(m.day)
    val all = s.log.values.sumOf { it.sum }
    Panel {
        Heading("Letzte 14 Tage")
        val run = when (streak) {
            0 -> "Lerne heute und starte eine Serie"
            1 -> "1 Tag in Folge gelernt"
            else -> "$streak Tage in Folge gelernt"
        }
        val rate = if (all == 0) "" else ", ${(100f * s.log.values.sumOf { it.ok } / all).roundToInt()} % gewusst"
        Text("$run$rate.")
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            days.forEach { d ->
                val n = s.day(d).sum
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (n > 0) Text("$n", fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, softWrap = false)
                    Box(Modifier.fillMaxWidth().height(maxOf(3, 100 * n / top).dp).background(if (d == m.day) p.roof else p.cobalt))
                    Text("${LocalDate.ofEpochDay(d).dayOfMonth}", color = p.soft, fontSize = 12.sp, lineHeight = 18.sp, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun Backup(m: AppModel) {
    val context = LocalContext.current
    var note by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }
    var askReset by remember { mutableStateOf(false) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) note = try {
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("kein Zugriff")
            out.use { it.write(m.state.toJson().toByteArray()) }
            "Gesichert."
        } catch (_: IOException) {
            "Die Datei konnte nicht geschrieben werden. Wähle einen anderen Ort."
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) try {
            pending = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (_: IOException) {
            note = "Die Datei konnte nicht gelesen werden."
        }
    }

    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading("Fortschritt sichern")
            Text("Sichere deinen Stand als Datei oder übernimm ihn aus der Web-App: dort „Stand kopieren“ antippen, dann hier einfügen.")
            Btn("Als Datei sichern", Modifier.fillMaxWidth(), Look.ACCENT) { save.launch("palavras-${LocalDate.now()}.json") }
            Btn("Aus Datei laden", Modifier.fillMaxWidth(), Look.QUIET) { pick.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }
            Btn("Kopierten Stand einfügen", Modifier.fillMaxWidth(), Look.QUIET) {
                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val text = clip.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                if (text.isNullOrBlank()) note = "Die Zwischenablage ist leer." else pending = text
            }
            Btn("Fortschritt löschen", Modifier.fillMaxWidth(), Look.QUIET) { askReset = true }
            if (note.isNotEmpty()) Text(note, fontWeight = FontWeight.SemiBold)
        }
    }

    pending?.let { text ->
        Ask("Stand ersetzen?", "Dein bisheriger Fortschritt auf diesem Gerät wird überschrieben.", "Ersetzen", { pending = null }) {
            note = m.restore(text)?.let { "Stand geladen: $it Wörter." } ?: BAD
        }
    }
    if (askReset) Ask("Fortschritt löschen?", "Das lässt sich nicht rückgängig machen.", "Endgültig löschen", { askReset = false }) {
        m.reset()
        note = "Fortschritt gelöscht."
    }
}

@Composable
private fun Ask(title: String, text: String, yes: String, close: () -> Unit, onYes: () -> Unit) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title, color = p.ink) },
        text = { Text(text, color = p.ink) },
        confirmButton = { TextButton(onClick = { onYes(); close() }) { Text(yes, color = p.roof) } },
        dismissButton = { TextButton(onClick = close) { Text("Abbrechen", color = p.cobalt) } },
    )
}
