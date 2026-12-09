package com.cheffoodie.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.data.Role
import kotlinx.coroutines.delay
import kotlin.math.abs

private val STAGES = listOf("备料", "下锅", "火候", "上菜")

/** 三档难度：越难，火候口子越窄、火舌跑得越快、还要限时 */
private enum class Level(
    val title: String,
    val badge: String,
    val desc: String,
    val prepCount: Int,
    val addCount: Int,
    val heatRounds: Int,
    val halfWidth: Float,
    val speedMs: Int,
    val timeLimit: Int
) {
    EASY("轻松", "3 样活", "火候口子宽，不限时，闭眼也能端出去", 3, 4, 2, 0.22f, 1900, 0),
    NORMAL("标准", "5 样活", "限时 90 秒，口子收窄一半", 3, 5, 3, 0.13f, 1400, 90),
    HARD("挑战", "6 样活", "限时 60 秒，火舌快、手还抖", 4, 6, 4, 0.05f, 780, 60)
}

private data class HeatPlan(val name: String, val hint: String, val center: Float)

private val HEAT_PLANS = listOf(
    HeatPlan("热锅", "油面刚起烟", 0.55f),
    HeatPlan("爆炒", "大火快翻，别停手", 0.82f),
    HeatPlan("收汁", "转小火，慢慢收", 0.24f),
    HeatPlan("润锅", "余温兜一下", 0.48f)
)

private val PREP_POOL = listOf("冲洗", "切配", "腌一下", "控干水", "码味")
private val ADD_POOL = listOf("热油", "下葱姜", "主料入锅", "淋酱汁", "翻面", "撒配料", "起锅前调味")

private fun gradeOf(score: Int) = when {
    score >= 90 -> "S"
    score >= 75 -> "A"
    score >= 60 -> "B"
    else -> "C"
}

private fun gradeColor(g: String) = when (g) {
    "S" -> Tokens.Gold
    "A" -> Tokens.Green
    "B" -> Tokens.Caramel
    else -> Tokens.InkSoft
}

@Composable
fun CookGameScreen(vm: AppViewModel, orderId: String) {
    val order = vm.orders.firstOrNull { it.id == orderId }
    val isChef = vm.role == Role.CHEF

    if (order == null) {
        Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
            AppTopBar(title = "做菜", onBack = { vm.pop() })
            EmptyState(title = "这单找不到了", desc = "可能被删掉或者已经结束")
        }
        return
    }

    val dish = order.items.joinToString("、") { it.name }
    if (isChef) CookPlay(vm, orderId, dish) else CookWatch(vm, orderId, dish)
}

// ————————————————————— 厨师端 —————————————————————

@Composable
private fun CookPlay(vm: AppViewModel, orderId: String, dishName: String) {
    var level by remember { mutableStateOf<Level?>(null) }

    if (level == null) {
        LevelPicker(dishName, onBack = { vm.pop() }) { picked ->
            level = picked
            vm.pushCookStep(orderId, "PREP", "开始 · ${picked.title}", 0, 0)
        }
        return
    }

    PlayBoard(vm, orderId, dishName, level!!)
}

@Composable
private fun LevelPicker(dishName: String, onBack: () -> Unit, onPick: (Level) -> Unit) {
    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(title = "要做：$dishName", onBack = onBack, subtitle = "挑个手感")
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(6.dp))
            Text("难度决定火候窗口有多宽、火舌跑多快，还有没有倒计时。",
                style = MaterialTheme.typography.bodyMedium, color = Tokens.InkSoft)
            Spacer(Modifier.height(18.dp))
            Level.entries.forEach { lv ->
                LevelCard(lv) { onPick(lv) }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(6.dp))
            TipCard("对方会实时看到你的每一步，包括糊没糊。")
        }
    }
}

@Composable
private fun LevelCard(lv: Level, onClick: () -> Unit) {
    val accent = when (lv) {
        Level.EASY -> Tokens.Green
        Level.NORMAL -> Tokens.Tomato
        Level.HARD -> Tokens.TomatoDeep
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(Color.White)
            .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RCard))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            GlyphIcon(if (lv == Level.HARD) Glyph.Fire else Glyph.Pot, accent, size = 22.dp,
                filled = lv == Level.HARD)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(lv.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
                Spacer(Modifier.width(7.dp))
                Tag(lv.badge, accent, accent.copy(alpha = 0.12f))
            }
            Spacer(Modifier.height(4.dp))
            Text(lv.desc, fontSize = 11.5.sp, color = Tokens.InkFaint, lineHeight = 16.sp)
        }
        GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp)
    }
}

@Composable
private fun PlayBoard(vm: AppViewModel, orderId: String, dishName: String, level: Level) {
    var stage by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var donePrep by remember { mutableStateOf(setOf<Int>()) }
    var addIndex by remember { mutableIntStateOf(0) }
    var heatRound by remember { mutableIntStateOf(0) }
    var heatSum by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Triple<Int, String, Int>?>(null) }
    var left by remember { mutableIntStateOf(level.timeLimit) }
    var flash by remember { mutableStateOf<Pair<String, Color>?>(null) }
    var flashSeq by remember { mutableIntStateOf(0) }

    val prep = remember(level) { PREP_POOL.take(level.prepCount) }
    val adds = remember(level) { ADD_POOL.take(level.addCount) }
    val plans = remember(level) {
        buildList {
            repeat(level.heatRounds) { i -> add(HEAT_PLANS[(i + if (level == Level.HARD) 1 else 0) % HEAT_PLANS.size]) }
        }
    }

    fun bumpCombo(add: Int) {
        combo += 1
        if (combo > bestCombo) bestCombo = combo
        score = (score + add).coerceAtMost(100)
    }

    fun pop(text: String, color: Color) {
        flash = text to color
        flashSeq += 1
    }

    // 火舌：0..1 来回跑；挑战档额外叠一层手抖
    val transition = rememberInfiniteTransition(label = "heat")
    val base by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(level.speedMs), RepeatMode.Reverse), label = "heatv"
    )
    val shake by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "shake"
    )
    val heat = (base + if (level == Level.HARD) (shake - 0.5f) * 0.09f else 0f).coerceIn(0f, 1f)

    fun settle() {
        if (finished) return
        val heatAvg = if (heatRound == 0) 0 else heatSum / heatRound
        val total = score.coerceIn(0, 100)
        val g = gradeOf(total)
        result = Triple(total, g, bestCombo)
        finished = true
        vm.finishCookGame(orderId, total, g, bestCombo, heatAvg, dishName)
    }

    // 倒计时
    LaunchedEffect(stage, finished) {
        if (level.timeLimit == 0 || finished) return@LaunchedEffect
        if (left <= 0) return@LaunchedEffect
        while (!finished && left > 0) {
            delay(1000)
            left -= 1
        }
        if (!finished && left <= 0) settle()
    }

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = "正在做：$dishName",
            onBack = { vm.pop() },
            subtitle = "${level.title} · 第 ${(stage + 1).coerceAtMost(4)}/4 步 · ${STAGES[stage.coerceAtMost(3)]}"
        )

        // 阶段进度（带填充动画）
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            STAGES.forEachIndexed { i, _ ->
                val target = if (i < stage) 1f else if (i == stage) 0.45f else 0f
                val fill by animateFloatAsState(target, tween(320), label = "stage$i")
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(Tokens.SurfaceDeep)
                ) {
                    Box(
                        Modifier.fillMaxSize().fillMaxWidth(fill.coerceIn(0f, 1f))
                            .background(Tokens.Tomato)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            STAGES.forEachIndexed { i, n ->
                Text(
                    n,
                    modifier = Modifier.weight(1f),
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    color = if (i == stage) Tokens.Tomato else Tokens.InkFaint,
                    fontWeight = if (i == stage) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 计分区
        val shownScore by animateIntAsState(score, tween(220), label = "sc")
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoreChip("得分", "$shownScore")
            Spacer(Modifier.width(8.dp))
            ComboChip(combo)
            if (level.timeLimit > 0) {
                Spacer(Modifier.width(8.dp))
                ScoreChip("剩余", "${left.coerceAtLeast(0)}s")
            }
            Spacer(Modifier.weight(1f))
            if (bestCombo >= 4) Tag("手感来了", Tokens.Green, Tokens.GreenSoft)
            else if (combo == 0 && bestCombo >= 3) Tag("断了", Tokens.InkSoft, Tokens.SurfaceWarm)
        }

        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            when {
                finished && result != null -> ResultCard(
                    result!!.first, result!!.second, result!!.third, dishName, level
                ) { vm.pop() }

                stage == 0 -> StagePrep(prep, donePrep) { i ->
                    if (i !in donePrep) {
                        donePrep = donePrep + i
                        bumpCombo(7)
                        pop("+7 ${prep[i]}", Tokens.Green)
                        vm.pushCookStep(orderId, "PREP", prep[i], combo, 0)
                        if (donePrep.size == prep.size) stage = 1
                    }
                }

                stage == 1 -> StageAdd(adds, addIndex) { i ->
                    if (i == addIndex) {
                        bumpCombo(8)
                        pop("+8 ${adds[i]}", Tokens.Green)
                        vm.pushCookStep(orderId, "ADD", adds[i], combo, 0)
                        addIndex += 1
                        if (addIndex >= adds.size) stage = 2
                    } else {
                        combo = 0
                        pop("顺序乱了，连击清零", Tokens.Red)
                        vm.pushCookStep(orderId, "ADD", "顺序乱了，重新来", 0, 0)
                    }
                }

                stage == 2 -> StageHeat(
                    plan = plans[heatRound.coerceAtMost(plans.size - 1)],
                    round = heatRound,
                    total = plans.size,
                    heat = heat,
                    half = level.halfWidth,
                    combo = combo,
                    onRelease = {
                        val plan = plans[heatRound.coerceAtMost(plans.size - 1)]
                        val acc = (1f - abs(heat - plan.center) / level.halfWidth).coerceIn(0f, 1f)
                        val pct = (acc * 100).toInt()
                        heatSum += pct
                        if (acc >= 0.55f) {
                            bumpCombo((acc * 26).toInt().coerceAtLeast(3))
                            pop(
                                when {
                                    acc > 0.92f -> "正好！${plan.name}"
                                    acc > 0.75f -> "稳，${plan.name}"
                                    else -> "勉强够火"
                                },
                                if (acc > 0.75f) Tokens.Green else Tokens.Caramel
                            )
                        } else {
                            combo = 0
                            pop(if (heat > plan.center) "火大了" else "火不够", Tokens.Red)
                        }
                        vm.pushCookStep(orderId, "HEAT", plan.name, combo, pct)
                        heatRound += 1
                        if (heatRound >= plans.size) stage = 3
                    }
                )

                else -> StagePlate(onServe = { settle() })
            }

            // 反馈气泡：每次操作浮一下，比数字自己跳更容易被看见
            val flashScale by animateFloatAsState(if (flash != null) 1f else 0.82f, tween(150), label = "fs")
            flash?.let { (text, color) ->
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .scale(flashScale)
                        .alpha(flashScale.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) { Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }

            LaunchedEffect(flashSeq) {
                if (flash != null) { delay(520); flash = null }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun ScoreChip(label: String, value: String) {
    Column(
        Modifier
            .clip(RoundedCornerShape(Tokens.RChip))
            .background(Tokens.Surface)
            .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RChip))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 10.sp, color = Tokens.InkFaint)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
    }
}

/** 连击数字变化时弹一下，比纯数字更有"手感" */
@Composable
private fun ComboChip(combo: Int) {
    val scale by animateFloatAsState(
        targetValue = if (combo >= 2) 1.12f else 1f,
        animationSpec = tween(140),
        label = "comboScale"
    )
    Column(
        Modifier
            .clip(RoundedCornerShape(Tokens.RChip))
            .background(if (combo >= 3) Tokens.GreenSoft else Tokens.Surface)
            .border(
                1.dp,
                if (combo >= 3) Tokens.Green.copy(alpha = 0.35f) else Tokens.Line,
                RoundedCornerShape(Tokens.RChip)
            )
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text("连击", fontSize = 10.sp, color = Tokens.InkFaint)
        Text(
            "x$combo",
            fontSize = (15 * scale).sp,
            fontWeight = FontWeight.Bold,
            color = if (combo >= 3) Tokens.Green else Tokens.Ink
        )
    }
}

@Composable
private fun StagePrep(items: List<String>, done: Set<Int>, onTap: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("案板上的活，按顺序做完", style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
        Spacer(Modifier.height(4.dp))
        Text("点一下就算做完，顺序错了重来", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.height(14.dp))
        items.forEachIndexed { i, name ->
            val ok = i in done
            val pending = i == done.size && !ok
            val scale by animateFloatAsState(if (ok) 0.985f else 1f, tween(180), label = "p$i")
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(Tokens.RCard))
                    .background(if (ok) Tokens.GreenSoft else Color.White)
                    .border(
                        1.dp,
                        when {
                            ok -> Tokens.Green.copy(alpha = 0.3f)
                            pending -> Tokens.Tomato.copy(alpha = 0.4f)
                            else -> Tokens.Line
                        },
                        RoundedCornerShape(Tokens.RCard)
                    )
                    .clickable(enabled = !ok) { onTap(i) }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape)
                        .background(if (ok) Tokens.Green else Tokens.SurfaceWarm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (ok) "✓" else "${i + 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (ok) Color.White else Tokens.InkSoft
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    name,
                    fontSize = 15.sp,
                    color = if (ok) Tokens.Green else Tokens.Ink,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (ok) "好了" else if (pending) "下一步" else "",
                    fontSize = 12.sp,
                    color = if (ok) Tokens.Green else Tokens.Tomato
                )
            }
        }
    }
}

@Composable
private fun StageAdd(items: List<String>, index: Int, onTap: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            if (index < items.size) "下一步：${items[index]}" else "料都下去了",
            style = MaterialTheme.typography.titleSmall, color = Tokens.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text("顺序错了只会断连击，锅不会糊", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.height(14.dp))
        items.forEachIndexed { i, name ->
            val used = i < index
            val next = i == index
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(Tokens.RCard))
                    .background(if (used) Tokens.SurfaceWarm else Color.White)
                    .border(
                        1.dp,
                        if (next) Tokens.Tomato.copy(alpha = 0.45f) else Tokens.Line,
                        RoundedCornerShape(Tokens.RCard)
                    )
                    .clickable(enabled = !used) { onTap(i) }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    name,
                    fontSize = 15.sp,
                    color = if (used) Tokens.InkFaint else Tokens.Ink,
                    fontWeight = if (next) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (used) Text("已下锅", fontSize = 12.sp, color = Tokens.InkFaint)
                else if (next) Text("就它", fontSize = 12.sp, color = Tokens.Tomato, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StageHeat(
    plan: HeatPlan,
    round: Int,
    total: Int,
    heat: Float,
    half: Float,
    combo: Int,
    onRelease: () -> Unit
) {
    val lo = (plan.center - half).coerceIn(0f, 1f)
    val hi = (plan.center + half).coerceIn(0f, 1f)
    val good = heat in lo..hi
    val glow by animateFloatAsState(if (good) 1f else 0f, tween(120), label = "glow")

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "第 ${round + 1}/$total 手：${plan.hint}",
            style = MaterialTheme.typography.titleSmall, color = Tokens.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (good) "就在这儿，按！" else "火舌进绿区再按",
            fontSize = 12.sp,
            color = if (good) Tokens.Green else Tokens.InkFaint,
            fontWeight = if (good) FontWeight.SemiBold else FontWeight.Normal
        )
        Spacer(Modifier.height(24.dp))

        // 火候条：绿区按难度收窄，指针越准越亮
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Tokens.SurfaceDeep)
        ) {
            Row(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(lo.coerceIn(0.001f, 0.998f)))
                Box(
                    Modifier.weight((hi - lo).coerceIn(0.001f, 1f)).fillMaxSize()
                        .background(Tokens.Green.copy(alpha = 0.2f + 0.16f * glow))
                )
                Spacer(Modifier.weight((1f - hi).coerceIn(0.001f, 0.998f)))
            }
            Row(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(heat.coerceIn(0.001f, 0.999f)))
                Box(
                    Modifier.width(5.dp).fillMaxSize()
                        .background(if (good) Tokens.Green else Tokens.Tomato)
                )
                Spacer(Modifier.weight((1f - heat).coerceIn(0.001f, 0.999f)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(
                Glyph.Fire,
                if (heat > hi) Tokens.Tomato else if (heat < lo) Tokens.Caramel else Tokens.Green,
                size = 16.dp,
                filled = true
            )
            Spacer(Modifier.width(6.dp))
            Text(
                when {
                    heat > hi -> "要糊了，松一点"
                    heat < lo -> "火还小，等等"
                    else -> "正是这时候"
                },
                fontSize = 12.5.sp,
                color = if (good) Tokens.Green else Tokens.InkSoft
            )
        }

        Spacer(Modifier.weight(1f))
        if (combo >= 3) {
            Text("连击 x$combo 保住了", fontSize = 12.sp, color = Tokens.Green)
            Spacer(Modifier.height(8.dp))
        }
        PrimaryButton("就这样", Modifier.fillMaxWidth(), tone = if (good) Tokens.Green else Tokens.Tomato) {
            onRelease()
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StagePlate(onServe: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        val pulse by rememberInfiniteTransition(label = "plate").animateFloat(
            initialValue = 0.96f, targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse"
        )
        Box(
            Modifier
                .size((120 * pulse).dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFFF3E4), Tokens.SurfaceDeep))),
            contentAlignment = Alignment.Center
        ) { GlyphIcon(Glyph.Pot, Tokens.Caramel, size = 52.dp, stroke = 1.6.dp) }
        Spacer(Modifier.height(20.dp))
        Text("装盘，端出去", style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
        Spacer(Modifier.height(6.dp))
        Text("对方已经等半天了", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.weight(1f))
        PrimaryButton("上菜", Modifier.fillMaxWidth()) { onServe() }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ResultCard(
    score: Int,
    grade: String,
    combo: Int,
    dishName: String,
    level: Level,
    onClose: () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val shownScore by animateIntAsState(if (shown) score else 0, tween(700), label = "final")

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.6f, animationSpec = tween(320))
        ) {
            Text(grade, fontSize = 78.sp, fontWeight = FontWeight.Bold, color = gradeColor(grade))
        }
        Text("$dishName 出餐 · ${level.title}", fontSize = 14.sp, color = Tokens.InkSoft)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScoreChip("得分", "$shownScore")
            ScoreChip("最高连击", "x$combo")
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when (grade) {
                "S" -> "这手稳得像是开了十年灶"
                "A" -> "火候在线，可以端出去"
                "B" -> "能吃，下次再稳一点"
                else -> "手忙脚乱，但对方不会嫌弃"
            },
            fontSize = 13.sp,
            color = Tokens.InkFaint
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton("回订单", Modifier.fillMaxWidth()) { onClose() }
        Spacer(Modifier.height(10.dp))
    }
}

// ————————————————————— 吃货端 —————————————————————

/** 吃货端：只读观看，看的是服务端推过来的进度 */
@Composable
private fun CookWatch(vm: AppViewModel, orderId: String, dishName: String) {
    val st = vm.cookStates[orderId]

    LaunchedEffect(Unit) { vm.markChatSeen() }

    val stageIdx = when (st?.stage) {
        "PREP" -> 0
        "ADD" -> 1
        "HEAT" -> 2
        "PLATE" -> 3
        else -> 0
    }
    val levelTag = st?.steps?.firstOrNull()?.name?.removePrefix("开始 · ")

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = "厨神在做菜",
            onBack = { vm.pop() },
            subtitle = if (levelTag.isNullOrBlank()) dishName else "$dishName · $levelTag"
        )

        if (st == null) {
            EmptyState(
                title = "还没开始",
                desc = "等他挑好难度，这里就会实时显示他在干什么"
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                STAGES.forEachIndexed { i, _ ->
                    val fill by animateFloatAsState(
                        if (i < stageIdx) 1f else if (i == stageIdx) 0.45f else 0f,
                        tween(320), label = "w$i"
                    )
                    Box(
                        Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                            .background(Tokens.SurfaceDeep)
                    ) {
                        Box(Modifier.fillMaxSize().fillMaxWidth(fill).background(Tokens.Tomato))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                STAGES.forEachIndexed { i, n ->
                    Text(
                        n, modifier = Modifier.weight(1f), fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        color = if (i == stageIdx) Tokens.Tomato else Tokens.InkFaint,
                        fontWeight = if (i == stageIdx) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 锅 + 火苗，随热量起伏
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val pulse by rememberInfiniteTransition(label = "watch").animateFloat(
                        initialValue = 0.97f, targetValue = 1.03f,
                        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "wp"
                    )
                    Box(
                        Modifier
                            .size((150 * pulse).dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFFFF3E4), Tokens.SurfaceDeep))),
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(
                            Glyph.Pot, Tokens.Caramel,
                            size = (56 + (st.heat / 100f) * 10).dp, stroke = 1.6.dp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.Fire, if (st.heat > 60) Tokens.Tomato else Tokens.Caramel, size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("火力 ${st.heat}%", fontSize = 12.sp, color = Tokens.InkSoft)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScoreChip("连击", "x${st.combo}")
                ScoreChip("已做", "${st.steps.size} 步")
            }

            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text("他刚做了", fontSize = 12.sp, color = Tokens.InkFaint)
                Spacer(Modifier.height(6.dp))
                st.steps.takeLast(4).reversed().forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Tokens.Tomato))
                        Spacer(Modifier.width(9.dp))
                        Text(s.name, fontSize = 13.5.sp, color = Tokens.Ink)
                    }
                }
            }
        }
    }
}
