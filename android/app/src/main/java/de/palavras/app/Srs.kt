package de.palavras.app

import java.time.LocalDate
import kotlin.math.floor

/** Vereinfachtes SM-2. "due" ist die Tagesnummer seit 1970, passend zur Web-App. */
data class Card(val due: Long, val ivl: Int, val ease: Double, val reps: Int, val lapses: Int)

enum class Grade(val label: String) { AGAIN("Nochmal"), HARD("Schwer"), GOOD("Gut"), EASY("Einfach") }
enum class Status(val label: String) { NEW("neu"), LEARNING("im Training"), SOLID("sicher") }

const val SOLID_DAYS = 21

fun today(): Long = LocalDate.now().toEpochDay()

private fun round(x: Double) = floor(x + 0.5).toInt()

fun review(c: Card?, g: Grade, now: Long): Card {
    val ease = c?.ease ?: 2.5
    val ivl = c?.ivl ?: 0
    val reps = (c?.reps ?: 0) + 1
    val lapses = (c?.lapses ?: 0) + if (g == Grade.AGAIN && ivl > 0) 1 else 0
    if (g == Grade.AGAIN) return Card(now, 0, maxOf(1.3, ease - 0.2), reps, lapses)
    val next = if (ivl == 0) {
        if (g == Grade.EASY) 4 else 1
    } else when (g) {
        Grade.HARD -> maxOf(ivl + 1, round(ivl * 1.2))
        Grade.GOOD -> maxOf(ivl + 2, round(ivl * ease))
        else -> maxOf(ivl + 3, round(ivl * ease * 1.3))
    }
    val shift = when (g) { Grade.HARD -> -0.15; Grade.EASY -> 0.15; else -> 0.0 }
    val days = minOf(next, 365)
    return Card(now + days, days, (ease + shift).coerceIn(1.3, 3.0), reps, lapses)
}

fun statusOf(c: Card?) = when {
    c == null -> Status.NEW
    c.ivl >= SOLID_DAYS -> Status.SOLID
    else -> Status.LEARNING
}

fun span(days: Int) = when {
    days == 0 -> "gleich"
    days == 1 -> "1 Tag"
    days < 60 -> "$days Tage"
    else -> "${round(days / 30.0)} Monate"
}

fun dueText(days: Long) = when {
    days <= 0 -> "heute"
    days == 1L -> "morgen"
    days < 60 -> "in $days Tagen"
    else -> "in ${round(days / 30.0)} Monaten"
}
