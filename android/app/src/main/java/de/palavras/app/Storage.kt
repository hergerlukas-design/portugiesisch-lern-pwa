package de.palavras.app

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

fun parseWords(text: String): List<Word> {
    val a = JSONArray(text)
    return List(a.length()) { i ->
        val w = a.getJSONArray(i)
        Word(i + 1, w.getString(0), w.getString(1), w.getString(2), w.getString(3), w.getString(4), w.getString(5))
    }
}

fun State.toJson(): String = JSONObject().apply {
    put("cards", JSONObject().also { o ->
        cards.forEach { (id, c) ->
            o.put(id, JSONObject().put("due", c.due).put("ivl", c.ivl).put("ease", c.ease).put("reps", c.reps).put("lapses", c.lapses))
        }
    })
    put("log", JSONObject().also { o ->
        log.forEach { (d, l) -> o.put(d.toString(), JSONObject().put("neu", l.neu).put("wdh", l.wdh).put("ok", l.ok)) }
    })
    put("quiz", JSONArray().also { a -> quiz.forEach { a.put(JSONObject().put("d", it.d).put("ok", it.ok).put("n", it.n)) } })
    put("extra", JSONObject().put("d", extraDay).put("n", extra))
    put("set", JSONObject().put("perDay", set.perDay).put("dir", set.dir.key)
        .put("mode", if (set.typing) "tippen" else "karten").put("theme", set.theme).put("audio", set.audio))
}.toString()

/** Liest eigene und aus der Web-App kopierte Stände. Wirft JSONException, wenn das Format nicht passt. */
@Throws(JSONException::class)
fun parseState(text: String, lex: Lexicon): State {
    val j = JSONObject(text)
    val cards = mutableMapOf<String, Card>()
    val jc = j.getJSONObject("cards")
    for (id in jc.keys()) {
        if (id !in lex.byId) continue
        val c = jc.getJSONObject(id)
        val ease = c.getDouble("ease")
        cards[id] = Card(
            c.getLong("due"), c.getInt("ivl").coerceIn(0, 365),
            if (ease.isNaN()) 2.5 else ease.coerceIn(1.3, 3.0), c.getInt("reps"), c.getInt("lapses"),
        )
    }
    val log = mutableMapOf<Long, Day>()
    j.optJSONObject("log")?.let { jl ->
        for (k in jl.keys()) {
            val d = k.toLongOrNull() ?: continue
            val l = jl.getJSONObject(k)
            log[d] = Day(l.getInt("neu"), l.getInt("wdh"), l.getInt("ok"))
        }
    }
    val quiz = j.optJSONArray("quiz")?.let { a ->
        List(a.length()) { i -> a.getJSONObject(i).let { QuizResult(it.getLong("d"), it.getInt("ok"), it.getInt("n")) } }
            .filter { it.n > 0 && it.ok in 0..it.n }.takeLast(200)
    }.orEmpty()
    val extra = j.optJSONObject("extra")
    val set = j.optJSONObject("set") ?: JSONObject()
    return State(
        cards, log, quiz, extra?.optLong("d") ?: 0L, extra?.optInt("n") ?: 0,
        Settings(
            perDay = set.optInt("perDay", 15).coerceIn(0, 100),
            dir = if (set.optString("dir") == Dir.DE_PT.key) Dir.DE_PT else Dir.PT_DE,
            typing = set.optString("mode") == "tippen",
            theme = set.optString("theme").takeIf { it in lex.themes }.orEmpty(),
            audio = set.optBoolean("audio", false),
        ),
    )
}
