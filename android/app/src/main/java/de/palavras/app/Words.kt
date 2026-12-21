package de.palavras.app

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

const val CORE = 1000

enum class Dir(val key: String) { PT_DE("pt-de"), DE_PT("de-pt") }

/** SYNONYM: anderes Wort mit gleicher Bedeutung. ACCENT: nur Akzente falsch. */
enum class Verdict { OK, ACCENT, SYNONYM, WRONG }

private val KINDS = mapOf(
    "m" to "Nomen, männlich", "f" to "Nomen, weiblich", "mf" to "Nomen, beide Geschlechter",
    "mp" to "Nomen, Mehrzahl", "fp" to "Nomen, Mehrzahl", "v" to "Verb", "a" to "Adjektiv", "d" to "Adverb",
    "p" to "Präposition", "c" to "Konjunktion", "r" to "Begleiter oder Pronomen", "n" to "Zahl", "e" to "Ausdruck",
)
private val ARTICLES = mapOf("m" to "o", "f" to "a", "mf" to "o/a", "mp" to "os", "fp" to "as")
private val MONTHS = setOf(
    "janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
)
private val SPACES = Regex("\\s+")
private val PARENS = Regex("\\([^)]*\\)")
private val ART_DE = Regex("^(der|die|das|ein|eine|sich) (?=\\S)")
private val ART_PT = Regex("^(os|as|o/a|o|a|um|uma) (?=\\S)")
private val PUNCT = Regex("[.!?„“\"…]")
private val MARKS = Regex("[\\u0300-\\u036f]")

fun normDe(s: String): String = s.lowercase(Locale.ROOT)
    .replace("ß", "ss").replace("ä", "ae").replace("ö", "oe").replace("ü", "ue")
    .replace(PUNCT, "").replace(SPACES, " ").trim().replace(ART_DE, "")

fun normPt(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)
    .replace(PUNCT, "").replace(SPACES, " ").trim().replace(ART_PT, "")

/** Ohne Akzente und Bindestriche, für Suche und Vergleich. */
fun bare(s: String): String =
    Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(MARKS, "").replace("-", " ")

data class Word(
    val rank: Int, val pt: String, val kind: String, val de: String,
    val ex: String, val exDe: String, val theme: String,
) {
    val id = "$pt|$kind"
    private val article = if (pt in MONTHS) "" else ARTICLES[kind].orEmpty()
    val full = if (article.isEmpty()) pt else "$article $pt"
    val spoken = if (kind == "mf") pt else full
    val kindName = KINDS[kind].orEmpty()
    val glosses = de.replace(PARENS, "").split(',', '/').map(::normDe).filter { it.isNotEmpty() }.toSet()

    fun sharesGloss(o: Word) = glosses.any { it in o.glosses }
}

class Lexicon(val words: List<Word>) {
    val byId = words.associateBy { it.id }
    val themes: List<String> = words.map { it.theme }.distinct().sortedWith(Collator.getInstance(Locale.GERMAN))
    private val byPt = words.groupBy { normPt(it.pt) }

    fun judge(input: String, w: Word, dir: Dir): Verdict {
        if (dir == Dir.PT_DE) {
            val same = byPt[normPt(w.pt)] ?: listOf(w)
            val parts = (listOf(input) + input.split(',')).map { normDe(it.replace(PARENS, "")) }
            return if (parts.any { p -> same.any { p in it.glosses } }) Verdict.OK else Verdict.WRONG
        }
        val given = normPt(input)
        val target = normPt(w.pt)
        if (given == target) return Verdict.OK
        byPt[given]?.let { others ->
            return if (others.any { it.sharesGloss(w) }) Verdict.SYNONYM else Verdict.WRONG
        }
        return if (bare(given) == bare(target)) Verdict.ACCENT else Verdict.WRONG
    }

    /** Das richtige Wort und drei eindeutig falsche, möglichst aus demselben Thema. */
    fun choices(w: Word): List<Word> {
        val ok = words.filter { it.pt != w.pt && !it.sharesGloss(w) }
        val near = ok.filter { it.kind == w.kind && it.theme == w.theme }.shuffled()
        val mid = ok.filter { it.kind == w.kind }.shuffled()
        val out = mutableListOf<Word>()
        for (o in near + mid + ok.shuffled()) {
            if (out.size == 3) break
            if (out.none { it.pt == o.pt || it.sharesGloss(o) }) out += o
        }
        return (out + w).shuffled()
    }

    fun search(query: String, filter: (Word) -> Boolean): List<Word> {
        val q = bare(query.trim())
        val hits = words.filter { filter(it) && (q.isEmpty() || q in bare(it.full) || q in bare(it.de)) }
        if (q.isEmpty()) return hits
        return hits.sortedBy {
            val pt = bare(it.pt)
            if (pt == q) 0 else if (pt.startsWith(q) || bare(it.de).startsWith(q)) 1 else 2
        }
    }
}
