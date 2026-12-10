package com.cheffoodie.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.random.Random

/** 掉下来的东西：x 是横向位置（0~1），y 是竖向进度（0~1） */
private data class Drop(val x: Float, val y: Float, val vy: Float, val mark: String, val color: Color)

private val CATCH_MARKS = listOf(
    "菜" to Tokens.Green,
    "汤" to Tokens.Caramel,
    "饭" to Tokens.Gold,
    "面" to Tokens.Tomato
)

@Composable
fun CatchOrderScreen(game: ArcadeGame, best: Int, onScore: (Int) -> Boolean, onBack: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }
    var isNew by remember { mutableStateOf(false) }
    var caught by remember { mutableIntStateOf(0) }
    var missed by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf(listOf<Drop>()) }
    var basketX by remember { mutableFloatStateOf(0.5f) }
    var round by remember { mutableIntStateOf(0) }

    fun reset() {
        caught = 0; missed = 0; combo = 0; maxCombo = 0; items = emptyList(); basketX = 0.5f
        over = false; isNew = false; running = true
        round += 1
    }

    fun endRound() {
        if (over) return
        running = false
        items = emptyList()
        over = true
        isNew = onScore(caught)
    }

    LaunchedEffect(round) {
        if (round == 0) return@LaunchedEffect
        var last = 0L
        var spawnAcc = 0.35f
        while (running) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now

                spawnAcc -= dt
                if (spawnAcc <= 0f) {
                    spawnAcc = (0.95f - caught * 0.02f).coerceAtLeast(0.42f)
                    val (mark, color) = CATCH_MARKS[Random.nextInt(CATCH_MARKS.size)]
                    items = items + Drop(
                        x = Random.nextFloat().coerceIn(0.12f, 0.88f),
                        y = 0f,
                        vy = (0.30f + caught * 0.012f).coerceAtMost(0.78f),
                        mark = mark,
                        color = color
                    )
                }

                var hit = 0
                var leak = 0
                val kept = ArrayList<Drop>(items.size)
                items.forEach { d ->
                    val ny = d.y + d.vy * dt
                    if (ny >= 0.80f && d.y < 0.80f) {
                        if (abs(d.x - basketX) <= 0.135f) hit += 1 else leak += 1
                    } else if (ny < 1.05f) {
                        kept.add(d.copy(y = ny))
                    }
                }
                items = kept
                if (hit > 0) {
                    caught += hit
                    combo += hit
                    if (combo > maxCombo) maxCombo = combo
                }
                if (leak > 0) {
                    missed += leak
                    combo = 0
                }
                if (missed >= 3) endRound()
            }
        }
    }

    GameScaffold(
        game = game,
        best = best,
        onBack = onBack,
        hud = {
            GameChip("接到", "$caught", accent = game.accent)
            GameChip("连击", "x$combo", accent = if (combo >= 5) Tokens.Green else Tokens.Ink)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("漏", fontSize = 10.sp, color = Tokens.InkFaint)
                Spacer(Modifier.size(6.dp))
                repeat(3) { i ->
                    Box(
                        Modifier
                            .padding(end = 4.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (i < missed) Tokens.Red else Tokens.Line)
                    )
                }
            }
        },
        overlay = if (over) {
            {
                GameOverCard(
                    game = game,
                    title = "收摊了",
                    score = caught,
                    best = best,
                    isNew = isNew,
                    note = "漏掉三单就收摊。锅里接住 $caught 单，最长连击 $maxCombo。",
                    onRetry = { reset() },
                    onExit = onBack
                )
            }
        } else null
    ) {
        if (running || over) BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(Tokens.RCard))
                .background(Tokens.SurfaceWarm)
                .then(
                    if (running && !over) Modifier.pointerInput(running) {
                        detectHorizontalDragGestures { change, amount ->
                            change.consume()
                            basketX = (basketX + amount / size.width).coerceIn(0.14f, 0.86f)
                        }
                    } else Modifier
                )
        ) {
            val w: Dp = maxWidth
            val h: Dp = maxHeight
            val itemSize = 42.dp

            // 掉下来的菜
            items.forEach { d ->
                Box(
                    Modifier
                        .offset(
                            x = w * d.x - itemSize / 2,
                            y = h * d.y.coerceAtMost(0.98f)
                        )
                        .size(itemSize)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White)
                        .border(1.dp, d.color.copy(alpha = 0.4f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(d.mark, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = d.color)
                }
            }

            // 接单的锅
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = w * (basketX - 0.5f), y = (-26).dp)
                    .size(width = w * 0.27f, height = 54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(game.accent)
                    .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("锅", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        if (!running && !over) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Tokens.RCard))
                    .background(game.accent.copy(alpha = 0.07f))
                    .border(1.dp, game.accent.copy(alpha = 0.16f), RoundedCornerShape(Tokens.RCard))
                    .padding(18.dp)
            ) {
                Column {
                    Text("怎么玩", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
                    Spacer(Modifier.height(10.dp))
                    listOf(
                        "菜、汤、饭、面从上面掉下来",
                        "左右拖锅，让单子落进锅里",
                        "漏掉三单就收摊，接得越多掉得越快"
                    ).forEach { l ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text("·", fontSize = 13.sp, color = game.accent, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.size(7.dp))
                            Text(l, fontSize = 12.5.sp, color = Tokens.InkSoft, lineHeight = 18.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = "开始接单",
                modifier = Modifier.fillMaxWidth(),
                tone = game.accent,
                onClick = { reset() }
            )
            Spacer(Modifier.weight(1f))
        } else {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SecondaryButton(
                    text = "不接了",
                    modifier = Modifier.fillMaxWidth(),
                    tone = game.accent,
                    height = 44.dp
                ) { endRound() }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
