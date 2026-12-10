package com.cheffoodie.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

/** 层级 → 食材。1 是最小的一颗蒜，11 是传说中的锅王 */
private val POT_LABELS = listOf("蒜", "葱", "蛋", "肉", "虾", "蟹", "鲍", "翅", "参", "肚", "锅王")
private const val MAX_LEVEL = 11

private val POT_COLORS = listOf(
    Color(0xFFF7E4D4),
    Color(0xFFF3D2B6),
    Color(0xFFEFC094),
    Color(0xFFF0A868),
    Color(0xFFF2994A),
    Color(0xFFE8703C),
    Color(0xFFE4572E),
    Color(0xFFC13F1B),
    Color(0xFF9E2F12),
    Color(0xFF7A2410),
    Color(0xFF3F8F5B)
)

/** 把一行挤到左边并合并：返回结果行与本轮得分 */
private fun mergeLine(vals: List<Int>): Pair<List<Int>, Int> {
    val nums = vals.filter { it > 0 }
    val out = ArrayList<Int>(4)
    var gain = 0
    var i = 0
    while (i < nums.size) {
        if (i + 1 < nums.size && nums[i] == nums[i + 1] && nums[i] < MAX_LEVEL) {
            val nv = nums[i] + 1
            out.add(nv)
            gain += (1 shl nv)
            i += 2
        } else {
            out.add(nums[i])
            i += 1
        }
    }
    while (out.size < 4) out.add(0)
    return out to gain
}

/** dir: 0 左 1 右 2 上 3 下 */
private fun slide(board: IntArray, dir: Int): Pair<IntArray, Int> {
    val nb = IntArray(16)
    var gain = 0
    for (i in 0..3) {
        val line = List(4) { j ->
            when (dir) {
                0 -> board[i * 4 + j]
                1 -> board[i * 4 + (3 - j)]
                2 -> board[j * 4 + i]
                else -> board[(3 - j) * 4 + i]
            }
        }
        val (m, g) = mergeLine(line)
        gain += g
        for (j in 0..3) {
            when (dir) {
                0 -> nb[i * 4 + j] = m[j]
                1 -> nb[i * 4 + (3 - j)] = m[j]
                2 -> nb[j * 4 + i] = m[j]
                else -> nb[(3 - j) * 4 + i] = m[j]
            }
        }
    }
    return nb to gain
}

private fun spawn(board: IntArray): Int {
    val empty = board.indices.filter { board[it] == 0 }
    if (empty.isEmpty()) return -1
    val idx = empty[Random.nextInt(empty.size)]
    board[idx] = if (Random.nextInt(100) < 86) 1 else 2
    return idx
}

private fun stuck(board: IntArray): Boolean {
    if (board.any { it == 0 }) return false
    for (r in 0..3) for (c in 0..3) {
        val v = board[r * 4 + c]
        if (c < 3 && board[r * 4 + c + 1] == v) return false
        if (r < 3 && board[(r + 1) * 4 + c] == v) return false
    }
    return true
}

private fun topLevel(board: IntArray): Int = board.maxOrNull() ?: 1

@Composable
fun MergePotScreen(game: ArcadeGame, best: Int, onScore: (Int) -> Boolean, onBack: () -> Unit) {
    var board by remember { mutableStateOf(IntArray(16)) }
    var score by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) }
    var isNew by remember { mutableStateOf(false) }
    var gainPop by remember { mutableStateOf(0) }
    var shownGain by remember { mutableStateOf(0) }

    fun restart() {
        val b = IntArray(16)
        spawn(b); spawn(b)
        board = b; score = 0; over = false; isNew = false; started = true
    }

    fun finish() {
        over = true
        isNew = onScore(score)
    }

    fun play(dir: Int) {
        if (over || !started) return
        val (nb, gain) = slide(board, dir)
        if (nb.contentEquals(board)) return
        spawn(nb)
        board = nb
        if (gain > 0) {
            score += gain
            shownGain = gain
            gainPop += 1
        }
        if (stuck(nb)) finish()
    }

    // 加分提示淡出
    LaunchedEffect(gainPop) {
        if (gainPop > 0) { delay(650); shownGain = 0 }
    }

    val animScore by animateIntAsState(score, tween(220), label = "potScore")

    GameScaffold(
        game = game,
        best = best,
        onBack = onBack,
        hud = {
            GameChip("分数", "$animScore", accent = game.accent)
            GameChip("最高层", if (started) POT_LABELS[(topLevel(board) - 1).coerceIn(0, MAX_LEVEL - 1)] else "—")
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(visible = shownGain > 0, enter = fadeIn(tween(120)), exit = fadeOut(tween(240))) {
                Text(
                    "+$shownGain",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = game.accent
                )
            }
        },
        overlay = if (over) {
            {
                GameOverCard(
                    game = game,
                    title = "锅装满了",
                    score = score,
                    best = best,
                    isNew = isNew,
                    note = "最高叠到 ${POT_LABELS[(topLevel(board) - 1).coerceIn(0, MAX_LEVEL - 1)]}。",
                    onRetry = { restart() },
                    onExit = onBack
                )
            }
        } else null
    ) {
        if (started) {
            PotBoard(board = board, enabled = !over, modifier = Modifier.weight(1f)) { play(it) }
        }

        if (!started) {
            Spacer(Modifier.height(8.dp))
            GameIntro(
                game = game,
                lines = listOf(
                    "上下左右滑，两个一样的食材并成下一级",
                    "蒜 → 葱 → 蛋 → 肉 → 虾 → 蟹 → 鲍 → 翅 → 参 → 肚 → 锅王",
                    "锅满了就收盘，合出来的分都算你的"
                ),
                tip = "滑一点点就够，不用滑到底。手别抖，锅会歪。",
                onStart = { restart() }
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                SecondaryButton(
                    text = "重开一锅",
                    modifier = Modifier.width(150.dp),
                    tone = game.accent,
                    height = 44.dp
                ) { restart() }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun PotBoard(board: IntArray, enabled: Boolean, modifier: Modifier = Modifier, onDir: (Int) -> Unit) {
    var drag by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(Tokens.RCard))
                .background(Tokens.SurfaceDeep)
                .padding(10.dp)
                .then(
                    if (enabled) Modifier.pointerInput(enabled) {
                        detectDragGestures(
                            onDragStart = { drag = Offset.Zero },
                            onDrag = { _, d -> drag += d },
                            onDragEnd = {
                                val dx = drag.x
                                val dy = drag.y
                                if (max(abs(dx), abs(dy)) > 26f) {
                                    onDir(if (abs(dx) > abs(dy)) (if (dx > 0) 1 else 0) else (if (dy > 0) 3 else 2))
                                }
                            },
                            onDragCancel = { drag = Offset.Zero }
                        )
                    } else Modifier
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0..3) {
                Row(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0..3) {
                        PotCell(board[r * 4 + c], Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PotCell(level: Int, modifier: Modifier = Modifier) {
    val bg = if (level == 0) Color(0xFFFDF0E5) else POT_COLORS[(level - 1).coerceIn(0, POT_COLORS.size - 1)]
    val fg = when {
        level == 0 -> Color.Transparent
        level <= 2 -> Tokens.Ink
        else -> Color.White
    }
    Box(
        modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .then(if (level == 0) Modifier.border(1.dp, Tokens.Line, RoundedCornerShape(13.dp)) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (level > 0) {
            Text(
                POT_LABELS[(level - 1).coerceIn(0, POT_LABELS.size - 1)],
                fontSize = if (level >= 10) 13.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}
