package de.palavras.app

import android.app.Application
import android.util.AtomicFile
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONException
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executors

enum class Tab(val label: String) { LEARN("Lernen"), QUIZ("Quiz"), WORDS("Wörter"), STATS("Stand") }

data class Question(val word: Word, val options: List<Word>)
data class QuizRun(
    val questions: List<Question>, val index: Int = 0, val pick: String? = null, val missed: List<Word> = emptyList(),
) {
    val current get() = questions.getOrNull(index)
    val correct get() = questions.size - missed.size
}

class AppModel(app: Application) : AndroidViewModel(app) {
    val lex = Lexicon(parseWords(app.assets.open("words.json").bufferedReader().use { it.readText() }))
    val speech = Speech(app)
    private val path = File(app.filesDir, "stand.json")
    private val file = AtomicFile(path)
    private val writer = Executors.newSingleThreadExecutor()

    var state by mutableStateOf(load())
        private set
    var day by mutableStateOf(today())
        private set
    val plan: Plan by derivedStateOf { planFor(state, lex, day) }
    var tab by mutableStateOf(Tab.LEARN)

    // Lernrunde
    private var last = emptyList<String>()
    var word by mutableStateOf(nextWord(state, lex, day, last))
        private set
    var open by mutableStateOf(false)
        private set
    var answer by mutableStateOf(TextFieldValue())
        private set
    var verdict by mutableStateOf<Verdict?>(null)
        private set
    private var undoState by mutableStateOf<Pair<State, Word>?>(null)
    val canUndo get() = undoState != null

    // Quiz
    var quiz by mutableStateOf<QuizRun?>(null)
        private set
    var quizDir by mutableStateOf(Dir.PT_DE)
    var quizPool by mutableStateOf("")

    private fun load(): State = try {
        parseState(file.openRead().bufferedReader().use { it.readText() }, lex)
    } catch (_: FileNotFoundException) {
        State()
    } catch (e: IOException) {
        Log.e("Palavras", "Stand nicht lesbar", e)
        State()
    } catch (e: JSONException) {
        // Defekte Datei aufheben statt überschreiben.
        Log.e("Palavras", "Stand defekt", e)
        path.renameTo(File(path.parentFile, "stand-defekt.json"))
        State()
    }

    private fun update(s: State) {
        state = s
        writer.execute {
            var out: FileOutputStream? = null
            try {
                out = file.startWrite()
                out.write(s.toJson().toByteArray())
                file.finishWrite(out)
            } catch (e: IOException) {
                Log.e("Palavras", "Stand nicht gespeichert", e)
                if (out != null) file.failWrite(out)
            }
        }
    }

    fun resume() {
        speech.refresh()
        val now = today()
        if (now != day) {
            day = now
            undoState = null
            if (!open) show(nextWord(state, lex, day, last))
        }
    }

    private fun show(w: Word?) {
        word = w
        open = false
        answer = TextFieldValue()
        verdict = null
        if (state.set.dir == Dir.PT_DE) autoSay()
    }

    private fun autoSay() {
        val w = word
        if (state.set.audio && w != null) speech.say(w.spoken)
    }

    fun change(set: Settings) {
        val old = state.set
        update(state.copy(set = set))
        if (old.copy(audio = set.audio) != set) show(nextWord(state, lex, day, last))
    }

    fun reveal() {
        open = true
        if (state.set.dir == Dir.DE_PT) autoSay()
    }

    fun type(v: TextFieldValue) {
        if (v.text != answer.text) verdict = null
        answer = v
    }

    fun insert(c: String) {
        val t = answer.text
        val at = answer.selection.min
        type(TextFieldValue(t.replaceRange(at, answer.selection.max, c), TextRange(at + c.length)))
    }

    /** Liefert true, wenn die Lösung jetzt sichtbar ist. */
    fun check(): Boolean {
        val w = word ?: return false
        if (answer.text.isBlank()) return false
        val v = lex.judge(answer.text, w, state.set.dir)
        verdict = v
        if (v == Verdict.SYNONYM) return false
        reveal()
        return true
    }

    fun giveUp() {
        verdict = Verdict.WRONG
        answer = TextFieldValue()
        reveal()
    }

    fun grade(g: Grade) {
        val w = word ?: return
        undoState = state to w
        update(state.graded(w, g, day))
        last = (last + w.id).takeLast(6)
        show(nextWord(state, lex, day, last))
    }

    fun undo() {
        val (s, w) = undoState ?: return
        update(s)
        last = last.dropLast(1)
        undoState = null
        show(w)
    }

    fun tenMore() {
        update(state.tenMore(day))
        show(nextWord(state, lex, day, last))
    }

    fun mark(w: Word, known: Boolean) {
        val cards = if (known) state.cards + (w.id to Card(day + 30, 30, 2.5, 1, 0)) else state.cards - w.id
        undoState = null
        update(state.copy(cards = cards))
        if (word?.id == w.id || word == null) show(nextWord(state, lex, day, last))
    }

    fun startQuiz(words: List<Word>? = null) {
        val pool = words ?: when (quizPool) {
            "" -> lex.words.take(300)
            LEARNED -> lex.words.filter { it.id in state.cards }
            else -> lex.words.filter { it.theme == quizPool }
        }
        quiz = QuizRun(pool.shuffled().take(QUIZ_SIZE).map { Question(it, lex.choices(it)) })
    }

    fun pick(o: Word) {
        val q = quiz ?: return
        val w = q.current?.word ?: return
        if (q.pick != null) return
        quiz = q.copy(pick = o.id, missed = if (o.id == w.id) q.missed else q.missed + w)
    }

    fun nextQuestion() {
        val q = quiz ?: return
        if (q.index + 1 == q.questions.size) {
            update(state.copy(quiz = (state.quiz + QuizResult(day, q.correct, q.questions.size)).takeLast(200)))
        }
        quiz = q.copy(index = q.index + 1, pick = null)
    }

    fun endQuiz() { quiz = null }

    /** Ersetzt den Stand. Gibt die Zahl der Wörter zurück oder null bei falschem Format. */
    fun restore(text: String): Int? = try {
        val s = parseState(text, lex)
        replaceAll(s)
        s.cards.size
    } catch (_: JSONException) {
        null
    }

    fun reset() = replaceAll(State(set = state.set))

    private fun replaceAll(s: State) {
        undoState = null
        last = emptyList()
        update(s)
        show(nextWord(s, lex, day, last))
    }

    override fun onCleared() {
        speech.close()
        writer.shutdown()
    }

    companion object {
        const val QUIZ_SIZE = 10
        const val LEARNED = "gelernt"
    }
}
