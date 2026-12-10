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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val GARLIC = 1
private const val PEPPER = 2
private const val MOLE_TOTAL_MS = 60_000

@Composable
fun TapGarlicScreen(game: ArcadeGame, best: Int, onScore: (Int) -> Boolean, onBack: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }
    var isNew by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var garlicHit by remember { mutableIntStateOf(0) }
    var pepperHit by remember { mutableIntStateOf(0) }
    var leftMs by remember { mutableIntStateOf(MOLE_TOTAL_MS) }
    var holes by remember { mutableStateOf(List(9) { 0 }) }
    var stamps by remember { mutableStateOf(List(9) { 0 }) }
    var round by remember { mutableIntStateOf(0) }

    val haptic = LocalHapticFeedback.current

    fun reset() {
        running = true; over = false; isNew = false
        score = 0; combo = 0; garlicHit = 0; pepperHit = 0
        leftMs = MOLE_TOTAL_MS
        holes = List(9) { 0 }
        stamps = List(9) { 0 }
        round += 1
    }

    fun endRound() {
        if (over) return
        running = false
        holes = List(9) { 0 }
        over = true
        isNew = onScore(score)
    }

    // 倒计时：每 100ms 掉一格，归零收摊
    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        while (leftMs > 0 && running) {
            delay(100)
            leftMs = (leftMs - 100).coerceAtLeast(0)
        }
        if (leftMs <= 0) endRound()
    }

    // 出蒜：越到后面停留越短、间隔越密
    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        while (running) {
            val progress = ((MOLE_TOTAL_MS - leftMs).toFloat() / MOLE_TOTAL_MS).coerceIn(0f, 1f)
            val stay = (900 - 480 * progress).toLong()
            val gap = (560 - 300 * progress).toLong()
            delay(gap)
            if (!running) break
            val free = holes.indices.filter { holes[it] == 0 }
            if (free.isNotEmpty()) {
                val i = free[Random.nextInt(free.size)]
                val token = (stamps[i]) + 1
                val kind = if (Random.nextInt(100) < 16) PEPPER else GARLIC
                stamps = stamps.toMutableList().also { it[i] = token }
                holes = holes.toMutableList().also { it[i] = kind }
                launch {
                    delay(stay)
                    if (stamps[i] == token) {
                        holes = holes.toMutableList().also { it[i] = 0 }
                    }
                }
            }
        }
    }

    fun tap(i: Int) {
        if (!running) return
        val kind = holes[i]
        if (kind == 0) { combo = 0; return }
        holes = holes.toMutableList().also { it[i] = 0 }
        when (kind) {
            GARLIC -> {
                garlicHit += 1
                combo += 1
                score += 1 + if (combo % 5 == 0) 2 else 0
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            PEPPER -> {
                pepperHit += 1
                combo = 0
                score = (score - 3).coerceAtLeast(0)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    GameScaffold(
        game = game,
        best = best,
        onBack = onBack,
        hud = {
            GameChip("分数", "$score", accent = game.accent)
            GameChip("剩余", "${(leftMs + 999) / 1000}s", alert = leftMs <= 10_000)
            GameChip("连击", "x$combo", accent = if (combo >= 5) Tokens.Green else Tokens.Ink)
        },
        overlay = if (over) {
            {
                GameOverCard(
                    game = game,
                    title = "收摊了",
                    score = score,
                    best = best,
                    isNew = isNew,
                    note = "拍中 $garlicHit 颗蒜，误碰 $pepperHit 次辣椒。",
                    onRetry = { reset() },
                    onExit = onBack
                )
            }
        } else null
    ) {
        if (running || over) {
            MoleBoard(holes = holes, accent = game.accent, modifier = Modifier.weight(1f)) { tap(it) }
        }

        if (!running && !over) {
            Spacer(Modifier.height(8.dp))
            GameIntro(
                game = game,
                lines = listOf(
                    "六十秒，蒜头随机从九个洞里冒出来",
                    "看见蒜就点，连击每满 5 次多给 2 分",
                    "红辣椒别碰，碰一次扣 3 分还断连击"
                ),
                tip = "后面出得越来越快、停留越来越短。手指别一直按着，点一下就抬。",
                onStart = { reset() }
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SecondaryButton(
                    text = "这局不玩了",
                    modifier = Modifier.fillMaxWidth(),
                    tone = game.accent,
                    height = 44.dp
                ) { endRound() }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun MoleBoard(holes: List<Int>, accent: Color, modifier: Modifier = Modifier, onTap: (Int) -> Unit) {
    Box(modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(Tokens.RCard))
                .background(Tokens.SurfaceWarm)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (r in 0..2) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0..2) {
                        MoleHole(
                            kind = holes[r * 3 + c],
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        ) { onTap(r * 3 + c) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoleHole(kind: Int, accent: Color, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val active = kind != 0
    val pop by animateFloatAsState(if (active) 1f else 0.86f, tween(110), label = "pop")
    val bg = when (kind) {
        GARLIC -> Color.White
        PEPPER -> Tokens.RedSoft
        else -> Tokens.SurfaceDeep
    }
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                if (active) 1.6.dp else 1.dp,
                when (kind) {
                    GARLIC -> accent.copy(alpha = 0.45f)
                    PEPPER -> Tokens.Red.copy(alpha = 0.45f)
                    else -> Tokens.Line
                },
                RoundedCornerShape(18.dp)
            )
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        if (active) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.scale(pop)
            ) {
                Text(
                    if (kind == GARLIC) "蒜" else "辣",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (kind == GARLIC) accent else Tokens.Red
                )
                Text(
                    if (kind == GARLIC) "+1" else "-3",
                    fontSize = 10.sp,
                    color = if (kind == GARLIC) Tokens.InkFaint else Tokens.Red
                )
            }
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Tokens.SurfaceWarm)
            )
        }
    }
}
