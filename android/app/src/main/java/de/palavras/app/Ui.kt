package de.palavras.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Rounded = RoundedCornerShape(8.dp)
val CardShape = RoundedCornerShape(10.dp)

private fun lineIcon(name: String, d: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString(d).toNodes(),
        stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()

object Icons {
    val learn = lineIcon("lernen", "M4 6h11v13H4zM9 6V3h11v13h-5")
    val quiz = lineIcon("quiz", "M12 3a9 9 0 1 0 0 18a9 9 0 0 0 0 -18zM9.5 9.5a2.5 2.5 0 1 1 3.6 2.2c-0.7 0.4 -1.1 0.9 -1.1 1.8M12 16.8v0.2")
    val words = lineIcon("woerter", "M4 6h16M4 12h16M4 18h10")
    val stats = lineIcon("stand", "M5 20v-7M12 20V5M19 20v-11")
    val sound = lineIcon("ton", "M4 9.5v5h3.5L12 18.5v-13L7.5 9.5zM15.5 9a4 4 0 0 1 0 6M18 6.5a8 8 0 0 1 0 11")
}

private val CORNER = PathParser().parsePathString("M0 0h44a44 44 0 0 1 -44 44z").toPath()
private val HEART = PathParser().parsePathString("M0 0h20a20 20 0 0 1 -20 20z").toPath()
private val RING = PathParser().parsePathString("M58 0a58 58 0 0 1 -58 58").toPath()
private val LEAVES = PathParser().parsePathString(
    "M44 44c8 -2 16 2 20 12c-10 2 -18 -3 -20 -12zM68 14c-6 4 -7 11 -3 17c6 -4 7 -11 3 -17zM14 68c4 -6 11 -7 17 -3c-4 6 -11 7 -17 3z",
).toPath()

/** Große Azulejo-Kachel mit gemalten Ecken. */
@Composable
fun Tile(minHeight: Int, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    CompositionLocalProvider(LocalContentColor provides p.ink) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = minHeight.dp).clip(CardShape).background(p.tile).drawBehind {
                val k = 1.dp.toPx()
                for ((sx, sy) in listOf(1f to 1f, -1f to 1f, 1f to -1f, -1f to -1f)) {
                    // Pivot in der Mitte spiegelt die Ecke auf die jeweils andere Seite.
                    scale(sx, sy, pivot = center) {
                        scale(k, k, pivot = Offset.Zero) {
                            drawPath(CORNER, p.cobalt)
                            drawPath(HEART, p.roof)
                            drawPath(RING, p.cobalt, style = Stroke(3f))
                            drawPath(LEAVES, p.cobalt, alpha = 0.45f)
                        }
                    }
                }
            }.padding(horizontal = 24.dp, vertical = 66.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    CompositionLocalProvider(LocalContentColor provides p.ink) {
        Column(modifier.fillMaxWidth().clip(CardShape).background(p.tile).padding(18.dp), content = content)
    }
}

@Composable
fun Title(text: String) = Text(
    text, Modifier.padding(bottom = 12.dp).semantics { heading() },
    fontFamily = WordFont, fontSize = 32.sp, lineHeight = 36.sp,
)

@Composable
fun Heading(text: String) =
    Text(text, Modifier.semantics { heading() }, fontWeight = FontWeight.Bold, fontSize = 18.sp)

@Composable
fun WordText(text: String, size: TextUnit) = Text(
    text, fontFamily = WordFont, fontSize = size, lineHeight = size * 1.12f, textAlign = TextAlign.Center,
)

enum class Look { SOLID, ACCENT, QUIET, DANGER }

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, look: Look = Look.SOLID, onClick: () -> Unit) {
    val p = LocalPalette.current
    val (bg, fg) = when (look) {
        Look.SOLID -> p.tile to p.ink
        Look.ACCENT -> p.cobalt to p.tile
        Look.QUIET -> Color.Transparent to LocalContentColor.current
        Look.DANGER -> p.roof to p.tile
    }
    Box(
        modifier.heightIn(min = 48.dp).clip(Rounded).background(bg)
            .then(if (look == Look.QUIET) Modifier.border(BorderStroke(2.dp, p.line), Rounded) else Modifier)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

@Composable
fun GradeBtn(label: String, sub: String, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier.heightIn(min = 60.dp).clip(Rounded).background(p.tile)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 2.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = p.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = p.soft, fontSize = 13.sp, lineHeight = 17.sp)
    }
}

@Composable
fun <T> Segment(value: T, items: List<Pair<T, String>>, modifier: Modifier = Modifier, onChange: (T) -> Unit) {
    val p = LocalPalette.current
    Row(modifier.clip(Rounded).background(p.well).padding(4.dp)) {
        items.forEach { (v, label) ->
            val on = v == value
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(6.dp))
                    .background(if (on) p.tile else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { onChange(v) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) p.ink else p.on, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1) }
        }
    }
}

/** Auswahlfeld mit Aufklappliste. */
@Composable
fun <T> Picker(label: String, value: T, items: List<Pair<T, String>>, modifier: Modifier = Modifier, onChange: (T) -> Unit) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        Box {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(Rounded).background(p.tile)
                    .border(BorderStroke(2.dp, p.line), Rounded)
                    .clickable(role = Role.DropdownList) { open = true }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    items.firstOrNull { it.first == value }?.second.orEmpty(), Modifier.weight(1f),
                    color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text("▾", color = p.soft)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                items.forEach { (v, t) ->
                    DropdownMenuItem(text = { Text(t, color = p.ink) }, onClick = { open = false; onChange(v) })
                }
            }
        }
    }
}

@Composable
fun Speak(m: AppModel, text: String, what: String) {
    if (m.speech.voice == Voice.NONE) return
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { m.speech.say(text) },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.sound, contentDescription = "$what anhören", tint = LocalPalette.current.cobalt) }
}

@Composable
fun Bar(part: Float, modifier: Modifier = Modifier, height: Int = 8, color: Color = LocalPalette.current.cobalt, track: Color = LocalPalette.current.wash) {
    Box(modifier.fillMaxWidth().height(height.dp).background(track)) {
        Box(Modifier.fillMaxWidth(part.coerceIn(0f, 1f)).fillMaxHeight().background(color))
    }
}
