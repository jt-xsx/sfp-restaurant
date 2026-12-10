package com.cheffoodie.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/** 六道菜，两两成对 */
private val MENU_PAIRS = listOf(
    "肉" to "红烧肉",
    "虾" to "油焖虾",
    "蛋" to "蒸蛋",
    "菜" to "炒青菜",
    "面" to "阳春面",
    "汤" to "例汤"
)

@Composable
fun MenuMemoryScreen(game: ArcadeGame, best: Int, onScore: (Int) -> Boolean, onBack: () -> Unit) {
    var deck by remember { mutableStateOf(List(12) { 0 }) }
    var flipped by remember { mutableStateOf(listOf<Int>()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var moves by remember { mutableIntStateOf(0) }
    var elapsed by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }
    var isNew by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }

    fun freshDeck(): List<Int> {
        val base = (0..5).flatMap { listOf(it, it) }.shuffled(Random(round * 7919L + System.nanoTime()))
        return base
    }

    fun reset() {
        deck = freshDeck()
        flipped = emptyList(); matched = emptySet(); moves = 0; elapsed = 0
        over = false; isNew = false; running = true
        round += 1
    }

    fun finish() {
        running = false
        over = true
        val s = memoryScore(moves, elapsed)
        isNew = onScore(s)
    }

    // 计时
    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        while (running) {
            delay(1000)
            if (running) elapsed += 1
        }
    }

    // 翻满两张就判一次
    LaunchedEffect(flipped) {
        if (flipped.size == 2) {
            moves += 1
            val a = flipped[0]
            val b = flipped[1]
            if (deck.getOrNull(a) == deck.getOrNull(b)) {
                matched = matched + a + b
                flipped = emptyList()
                if (matched.size == 12) finish()
            } else {
                // 留够时间看清两个菜名，640ms 对中文菜名太赶了
                delay(900)
                flipped = emptyList()
            }
        }
    }

    fun tapCard(i: Int) {
        if (!running || over) return
        if (i in matched || i in flipped || flipped.size >= 2) return
        flipped = flipped + i
    }

    GameScaffold(
        game = game,
        best = best,
        onBack = onBack,
        hud = {
            GameChip("步数", "$moves", accent = game.accent)
            GameChip("用时", "${elapsed}s")
            GameChip("配上", "${matched.size / 2}/6", accent = Tokens.Green)
        },
        overlay = if (over) {
            {
                GameOverCard(
                    game = game,
                    title = "菜单记全了",
                    score = memoryScore(moves, elapsed),
                    best = best,
                    isNew = isNew,
                    note = "$moves 步、${elapsed} 秒。步数越少、翻得越快，分越高。",
                    onRetry = { reset() },
                    onExit = onBack
                )
            }
        } else null
    ) {
        if (running || over) {
            MemoryBoard(
                deck = deck,
                flipped = flipped,
                matched = matched,
                accent = game.accent,
                modifier = Modifier.weight(1f)
            ) { tapCard(it) }
        }

        if (!running && !over) {
            Spacer(Modifier.height(8.dp))
            GameIntro(
                game = game,
                lines = listOf(
                    "十二张牌扣着摆，六道菜各两张",
                    "一次翻两张，一样就配上，不一样盖回去",
                    "六对全配上就结束，步数和用时都算进分数"
                ),
                tip = "先随便翻两张记位置，再一对一对收。别急着点，看完再动。",
                onStart = { reset() }
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SecondaryButton(
                    text = "重新洗牌",
                    modifier = Modifier.fillMaxWidth(),
                    tone = game.accent,
                    height = 44.dp
                ) { reset() }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

private fun memoryScore(moves: Int, elapsed: Int): Int {
    val base = 60 - (moves - 6) * 3
    val speed = 40 - elapsed
    return (base.coerceAtLeast(15) + speed.coerceAtLeast(0))
}

@Composable
private fun MemoryBoard(
    deck: List<Int>,
    flipped: List<Int>,
    matched: Set<Int>,
    accent: Color,
    modifier: Modifier = Modifier,
    onTap: (Int) -> Unit
) {
    Box(modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            for (r in 0..2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    for (c in 0..3) {
                        val i = r * 4 + c
                        val pair = MENU_PAIRS[deck.getOrElse(i) { 0 }]
                        MemoryCard(
                            face = pair.first,
                            name = pair.second,
                            open = i in flipped || i in matched,
                            done = i in matched,
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        ) { onTap(i) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCard(
    face: String,
    name: String,
    open: Boolean,
    done: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val scale by animateFloatAsState(if (open) 1f else 0.985f, tween(120), label = "card")
    Box(
        modifier
            .aspectRatio(0.74f)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    done -> Tokens.GreenSoft
                    open -> Color.White
                    else -> Tokens.SurfaceDeep
                }
            )
            .border(
                1.dp,
                when {
                    done -> Tokens.Green.copy(alpha = 0.35f)
                    open -> accent.copy(alpha = 0.3f)
                    else -> Tokens.Line
                },
                RoundedCornerShape(14.dp)
            )
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        if (open) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    face,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (done) Tokens.Green else accent
                )
                Text(
                    name,
                    fontSize = 8.5.sp,
                    color = if (done) Tokens.Green else Tokens.InkFaint,
                    maxLines = 1
                )
            }
        } else {
            Text("菜", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Tokens.InkFaint.copy(alpha = 0.55f))
        }
    }
}
