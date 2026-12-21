package de.palavras.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { PalavrasTheme { App(model) } }
    }

    override fun onResume() {
        super.onResume()
        model.resume()
    }
}

@Composable
fun App(m: AppModel) {
    val p = LocalPalette.current
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    BackHandler(enabled = m.tab != Tab.LEARN) {
        if (m.tab == Tab.QUIZ && m.quiz != null) m.endQuiz() else m.tab = Tab.LEARN
    }
    Column(Modifier.fillMaxSize().background(p.ground).imePadding()) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                when (m.tab) {
                    Tab.LEARN -> LearnScreen(m)
                    Tab.QUIZ -> QuizScreen(m)
                    Tab.WORDS -> WordsScreen(m)
                    Tab.STATS -> StatsScreen(m)
                }
            }
        }
        if (!typing) {
            Row(Modifier.fillMaxWidth().background(p.tile).navigationBarsPadding()) {
                Tab.entries.forEach { t ->
                    val on = m.tab == t
                    val tint = if (on) p.cobalt else p.soft
                    Column(
                        Modifier.weight(1f).selectable(selected = on, role = Role.Tab) { m.tab = t },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.fillMaxWidth().height(4.dp).background(if (on) p.roof else p.tile))
                        Column(
                            Modifier.heightIn(min = 56.dp).padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                when (t) {
                                    Tab.LEARN -> Icons.learn
                                    Tab.QUIZ -> Icons.quiz
                                    Tab.WORDS -> Icons.words
                                    Tab.STATS -> Icons.stats
                                },
                                contentDescription = null, tint = tint,
                            )
                            val open = m.plan.size
                            Text(
                                if (t == Tab.LEARN && open > 0) "${t.label} ($open)" else t.label,
                                color = tint, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
