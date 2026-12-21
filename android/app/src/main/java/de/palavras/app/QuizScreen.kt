package de.palavras.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QuizScreen(m: AppModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val q = m.quiz
        val question = q?.current
        when {
            q == null -> QuizStart(m)
            question == null -> QuizEnd(m, q)
            else -> QuizQuestion(m, q, question)
        }
    }
}

@Composable
private fun QuizStart(m: AppModel) {
    val seen = m.state.cards.size
    Title("Quiz")
    Segment(m.quizDir, listOf(Dir.PT_DE to "PT → DE", Dir.DE_PT to "DE → PT"), Modifier.fillMaxWidth()) { m.quizDir = it }
    val pools = buildList {
        add("" to "den 300 häufigsten")
        if (seen >= 4) add(AppModel.LEARNED to "meinen gelernten ($seen)")
        m.lex.themes.forEach { add(it to it) }
    }
    Picker("Wörter aus", m.quizPool, pools) { m.quizPool = it }
    Btn("Quiz mit ${AppModel.QUIZ_SIZE} Fragen starten", Modifier.fillMaxWidth()) {
        if (pools.none { it.first == m.quizPool }) m.quizPool = ""
        m.startQuiz()
    }
    if (m.state.quiz.isNotEmpty()) Panel {
        Heading("Letzte Ergebnisse")
        m.state.quiz.takeLast(6).reversed().forEach { r ->
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Bar(r.ok.toFloat() / r.n, Modifier.weight(1f), 12)
                Text("${r.ok} von ${r.n}")
            }
        }
    }
}

@Composable
private fun QuizQuestion(m: AppModel, q: QuizRun, question: Question) {
    val p = LocalPalette.current
    val w = question.word
    val pt = m.quizDir == Dir.PT_DE
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Frage ${q.index + 1} von ${q.questions.size}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        Text("Abbrechen", Modifier.clickable(role = Role.Button) { m.endQuiz() }.padding(12.dp), fontWeight = FontWeight.SemiBold)
    }
    Tile(220) {
        val front = if (pt) w.full else w.de
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f, fill = false)) { WordText(front, if (front.length > 16) 26.sp else 36.sp) }
            if (pt) Speak(m, w.spoken, w.pt)
        }
        if (q.pick != null) {
            Text(w.ex, Modifier.padding(top = 10.dp), textAlign = TextAlign.Center)
            Text(w.exDe, color = p.soft, textAlign = TextAlign.Center)
        }
    }
    question.options.forEach { o ->
        val right = q.pick != null && o.id == w.id
        val wrong = o.id == q.pick && o.id != w.id
        val edge = if (right) p.good else if (wrong) p.roof else Color.Transparent
        val shape = RoundedCornerShape(8.dp)
        Row(
            Modifier.fillMaxWidth().alpha(if (q.pick != null && !right && !wrong) 0.6f else 1f).heightIn(min = 56.dp)
                .clip(shape).background(p.tile).border(BorderStroke(3.dp, edge), shape)
                .clickable(enabled = q.pick == null, role = Role.Button) { m.pick(o) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (pt) o.de else o.full, Modifier.weight(1f), color = p.ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            if (right) Text("richtig", color = p.good, fontWeight = FontWeight.SemiBold)
            if (wrong) Text("falsch", color = p.roof, fontWeight = FontWeight.SemiBold)
        }
    }
    if (q.pick != null) Btn("Weiter", Modifier.fillMaxWidth(), Look.QUIET) { m.nextQuestion() }
}

@Composable
private fun QuizEnd(m: AppModel, q: QuizRun) {
    val n = q.questions.size
    Tile(260) {
        WordText("${q.correct} von $n", 40.sp)
        Text(
            if (q.missed.isEmpty()) "Alles richtig!" else if (q.correct * 10 >= n * 7) "Gut gemacht." else "Diese Wörter lohnen eine zweite Runde.",
            fontSize = 17.sp, textAlign = TextAlign.Center,
        )
    }
    if (q.missed.isNotEmpty()) {
        Panel {
            q.missed.forEach { w ->
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.full, fontWeight = FontWeight.Bold)
                        Text(w.de)
                    }
                    Speak(m, w.spoken, w.pt)
                }
            }
        }
        Btn("Fehler wiederholen", Modifier.fillMaxWidth()) { m.startQuiz(q.missed) }
    }
    Btn("Neues Quiz", Modifier.fillMaxWidth(), if (q.missed.isEmpty()) Look.SOLID else Look.QUIET) { m.startQuiz() }
    Btn("Auswahl ändern", Modifier.fillMaxWidth(), Look.QUIET) { m.endQuiz() }
}
