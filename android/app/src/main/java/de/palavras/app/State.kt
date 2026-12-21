package de.palavras.app

data class Day(val neu: Int = 0, val wdh: Int = 0, val ok: Int = 0) { val sum get() = neu + wdh }
data class QuizResult(val d: Long, val ok: Int, val n: Int)
data class Settings(
    val perDay: Int = 15, val dir: Dir = Dir.PT_DE, val typing: Boolean = false,
    val theme: String = "", val audio: Boolean = false,
)
data class State(
    val cards: Map<String, Card> = emptyMap(),
    val log: Map<Long, Day> = emptyMap(),
    val quiz: List<QuizResult> = emptyList(),
    val extraDay: Long = 0,
    val extra: Int = 0,
    val set: Settings = Settings(),
) {
    fun day(d: Long) = log[d] ?: Day()

    fun graded(w: Word, g: Grade, now: Long): State {
        val old = cards[w.id]
        val l = day(now)
        return copy(
            cards = cards + (w.id to review(old, g, now)),
            log = log + (now to Day(
                neu = l.neu + if (old == null) 1 else 0,
                wdh = l.wdh + if (old == null) 0 else 1,
                ok = l.ok + if (g == Grade.AGAIN) 0 else 1,
            )),
        )
    }

    fun tenMore(now: Long) = copy(extraDay = now, extra = maxOf(0, day(now).neu - set.perDay) + 10)

    fun streak(now: Long): Int {
        var d = if (now in log) now else now - 1
        var n = 0
        while (d in log) { n++; d-- }
        return n
    }
}

data class Plan(val due: List<Word>, val fresh: List<Word>) { val size get() = due.size + fresh.size }

/** Fällige Wörter zuerst, danach neue bis zum Tagesziel. */
fun planFor(s: State, lex: Lexicon, now: Long): Plan {
    val due = lex.words.filter { w -> s.cards[w.id]?.let { it.due <= now } == true }
        .sortedWith(compareBy({ s.cards.getValue(it.id).due }, { s.cards.getValue(it.id).ivl }))
    val left = maxOf(0, s.set.perDay + (if (s.extraDay == now) s.extra else 0) - s.day(now).neu)
    val fresh = lex.words.asSequence()
        .filter { it.id !in s.cards && (s.set.theme.isEmpty() || it.theme == s.set.theme) }
        .take(left).toList()
    return Plan(due, fresh)
}

/** Mischt fällige und neue Wörter. Falsch beantwortete kommen nach einigen Karten wieder. */
fun nextWord(s: State, lex: Lexicon, now: Long, last: List<String>): Word? {
    val p = planFor(s, lex, now)
    val wait = last.takeLast(4)
    val ready = p.due.firstOrNull { it.id !in wait }
    if (ready != null && (s.day(now).wdh % 4 != 3 || p.fresh.isEmpty())) return ready
    return p.fresh.firstOrNull() ?: ready ?: p.due.firstOrNull { it.id != last.lastOrNull() } ?: p.due.firstOrNull()
}
