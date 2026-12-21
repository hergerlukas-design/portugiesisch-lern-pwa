package de.palavras.app

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LogicTest {
    private val lex = Lexicon(parseWords(File("src/main/assets/words.json").readText()))
    private fun w(id: String) = lex.byId.getValue(id)

    @Test fun wortschatz() {
        assertEquals(1225, lex.words.size)
        assertEquals(1225, lex.byId.size)
        assertEquals(17, lex.themes.size)
        assertTrue(lex.words.all { it.glosses.isNotEmpty() && it.kindName.isNotEmpty() })
        assertEquals("a casa", w("casa|f").full)
        assertEquals("janeiro", w("janeiro|m").full)
    }

    @Test fun eigeneLoesungIstImmerRichtig() {
        for (x in lex.words) {
            assertEquals(x.pt, Verdict.OK, lex.judge(x.full, x, Dir.DE_PT))
            for (g in x.glosses) assertEquals(x.pt, Verdict.OK, lex.judge(g, x, Dir.PT_DE))
        }
    }

    @Test fun bewertung() {
        assertEquals(Verdict.ACCENT, lex.judge("maca", w("maçã|f"), Dir.DE_PT))
        assertEquals(Verdict.WRONG, lex.judge("avó", w("avô|m"), Dir.DE_PT))
        assertEquals(Verdict.SYNONYM, lex.judge("belo", w("bonito|a"), Dir.DE_PT))
        assertEquals(Verdict.OK, lex.judge("Das Fruehstueck", w("pequeno-almoço|m"), Dir.PT_DE))
        assertEquals(Verdict.WRONG, lex.judge("xyz", w("casa|f"), Dir.PT_DE))
    }

    @Test fun quizAntwortenSindEindeutig() {
        for (x in lex.words) {
            val c = lex.choices(x)
            assertEquals(4, c.size)
            assertEquals(1, c.count { it.id == x.id })
            assertTrue(c.all { it.id == x.id || !it.sharesGloss(x) })
        }
    }

    @Test fun abstaende() {
        val a = review(null, Grade.GOOD, 100)
        assertEquals(101L, a.due)
        val b = review(a, Grade.GOOD, 101)
        assertEquals(3, b.ivl)
        assertEquals(8, review(b, Grade.GOOD, 104).ivl)
        val f = review(b, Grade.AGAIN, 104)
        assertEquals(104L, f.due)
        assertEquals(1, f.lapses)
        assertEquals(4, review(null, Grade.EASY, 0).ivl)
    }

    @Test fun lerntagEndetUndFehlerKommenWieder() {
        var s = State()
        var last = emptyList<String>()
        val first = nextWord(s, lex, 100, last)!!
        var seen = 0
        var n = 0
        while (true) {
            val x = nextWord(s, lex, 100, last) ?: break
            if (x.id == first.id) seen++
            s = s.graded(x, if (n == 0) Grade.AGAIN else Grade.GOOD, 100)
            last = (last + x.id).takeLast(6)
            assertTrue(++n < 100)
        }
        assertEquals(2, seen)
        assertEquals(Day(15, 1, 15), s.day(100))
        assertEquals(1, s.streak(100))
        assertEquals(1, s.streak(101))
        assertEquals(0, s.streak(102))
        assertEquals(10, planFor(s.tenMore(100), lex, 100).fresh.size)
        assertEquals(15, planFor(s, lex, 101).due.size)
        assertNull(nextWord(s, lex, 100, last))
    }

    @Test fun suche() {
        assertEquals("cão|m", lex.search("cao") { true }.first().id)
        assertFalse(lex.search("frühstück") { true }.isEmpty())
    }

    @Test fun sicherung() {
        val s = State().graded(lex.words[0], Grade.EASY, 100).copy(
            quiz = listOf(QuizResult(100, 7, 10)), set = Settings(20, Dir.DE_PT, true, "Zuhause", true),
        )
        assertEquals(s, parseState(s.toJson(), lex))
        val web = """{"cards":{"casa|f":{"due":20809,"ivl":1,"ease":2.5,"reps":1,"lapses":0},"weg|x":{"due":1,"ivl":1,"ease":2.5,"reps":1,"lapses":0}},"log":{"20808":{"neu":1,"wdh":0,"ok":1}},"quiz":[],"extra":{"d":0,"n":0},"set":{"perDay":15,"dir":"pt-de","mode":"karten","theme":"","audio":false}}"""
        assertEquals(setOf("casa|f"), parseState(web, lex).cards.keys)
        assertThrows(JSONException::class.java) { parseState("kein json", lex) }
        assertNotEquals(State(), parseState(web, lex))
    }
}
