package com.cheffoodie.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.Route
import com.cheffoodie.app.data.OrderStatus
import com.cheffoodie.app.data.Role

private val STAGES = listOf("预处理", "下锅", "控火", "上菜")

private val PREP_ITEMS = listOf("洗菜", "切配", "腌一下")
private val ADD_SEQ = listOf("热油", "下葱姜", "主料入锅", "调味")
private val HEAT_ROUNDS = listOf("爆炒" to "大火快翻", "收汁" to "转小火")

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

    if (isChef) {
        CookPlay(vm, orderId, order.items.joinToString("、") { it.name })
    } else {
        CookWatch(vm, orderId, order.items.joinToString("、") { it.name })
    }
}

/** 厨师端：四个阶段，每步都推给对方看 */
@Composable
private fun CookPlay(vm: AppViewModel, orderId: String, dishName: String) {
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

    fun bumpCombo(add: Int) {
        combo += 1
        if (combo > bestCombo) bestCombo = combo
        score = (score + add).coerceAtMost(100)
    }

    fun resetCombo() { combo = 0 }

    // 火候条：0..1 来回跑，落在 0.62~0.88 之间算准
    val transition = rememberInfiniteTransition(label = "heat")
    val heat by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "heatv"
    )

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = "正在做：$dishName",
            onBack = { vm.pop() },
            subtitle = "第 ${stage + 1}/4 步 · ${STAGES[stage.coerceAtMost(3)]}"
        )

        // 阶段进度
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            STAGES.forEachIndexed { i, name ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i <= stage) Tokens.Tomato else Tokens.SurfaceDeep)
                )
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

        Spacer(Modifier.height(14.dp))

        // 计分区
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoreChip("得分", "$score")
            Spacer(Modifier.width(8.dp))
            ScoreChip("连击", "x$combo")
            Spacer(Modifier.weight(1f))
            if (combo >= 3) Tag("顺手了", Tokens.Green, Tokens.GreenSoft)
        }

        Spacer(Modifier.height(14.dp))

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            when {
                finished && result != null -> ResultCard(result!!.first, result!!.second, result!!.third, dishName) {
                    vm.pop()
                }

                stage == 0 -> StagePrep(donePrep) { i ->
                    if (i !in donePrep) {
                        donePrep = donePrep + i
                        bumpCombo(8)
                        vm.pushCookStep(orderId, "PREP", PREP_ITEMS[i], combo, 0)
                        if (donePrep.size == PREP_ITEMS.size) stage = 1
                    }
                }

                stage == 1 -> StageAdd(addIndex) { i ->
                    if (i == addIndex) {
                        bumpCombo(10)
                        vm.pushCookStep(orderId, "ADD", ADD_SEQ[i], combo, 0)
                        addIndex += 1
                        if (addIndex >= ADD_SEQ.size) stage = 2
                    } else {
                        // 顺序错了不惩罚，只断连击——考核感会毁掉这东西
                        resetCombo()
                        vm.pushCookStep(orderId, "ADD", "顺序乱了，重新来", 0, 0)
                    }
                }

                stage == 2 -> StageHeat(
                    heat = heat,
                    round = heatRound,
                    onRelease = {
                        val acc = (1f - kotlin.math.abs(heat - 0.75f) / 0.25f).coerceIn(0f, 1f)
                        val gain = (acc * 16).toInt()
                        heatSum += (acc * 100).toInt()
                        if (acc > 0.6f) bumpCombo(gain) else resetCombo()
                        score = (score + gain).coerceAtMost(100)
                        vm.pushCookStep(orderId, "HEAT", HEAT_ROUNDS[heatRound].first, combo, (acc * 100).toInt())
                        heatRound += 1
                        if (heatRound >= HEAT_ROUNDS.size) stage = 3
                    }
                )

                else -> StagePlate {
                    val heatAvg = if (heatRound == 0) 0 else heatSum / heatRound
                    val total = score.coerceIn(0, 100)
                    val g = gradeOf(total)
                    result = Triple(total, g, bestCombo)
                    finished = true
                    vm.finishCookGame(orderId, total, g, bestCombo, heatAvg, dishName)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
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

@Composable
private fun StagePrep(done: Set<Int>, onTap: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("案板上的三道活，按顺序做完", style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
        Spacer(Modifier.height(4.dp))
        Text("点一下就算做完，不用真洗", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.height(16.dp))
        PREP_ITEMS.forEachIndexed { i, name ->
            val ok = i in done
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(Tokens.RCard))
                    .background(if (ok) Tokens.GreenSoft else Color.White)
                    .border(1.dp, if (ok) Tokens.Green.copy(alpha = 0.3f) else Tokens.Line,
                        RoundedCornerShape(Tokens.RCard))
                    .clickable(enabled = !ok) { onTap(i) }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, fontSize = 15.sp, color = if (ok) Tokens.Green else Tokens.Ink,
                    fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(if (ok) "好了" else "点我", fontSize = 12.sp,
                    color = if (ok) Tokens.Green else Tokens.Tomato)
            }
        }
    }
}

@Composable
private fun StageAdd(index: Int, onTap: (Int) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            if (index < ADD_SEQ.size) "下一步：${ADD_SEQ[index]}" else "料都下去了",
            style = MaterialTheme.typography.titleSmall, color = Tokens.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text("顺序错了只会断连击，锅不会糊", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.height(16.dp))
        ADD_SEQ.forEachIndexed { i, name ->
            val used = i < index
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(Tokens.RCard))
                    .background(if (used) Tokens.SurfaceWarm else Color.White)
                    .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RCard))
                    .clickable(enabled = !used) { onTap(i) }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, fontSize = 15.sp,
                    color = if (used) Tokens.InkFaint else Tokens.Ink, fontWeight = FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                if (used) Text("已下锅", fontSize = 12.sp, color = Tokens.InkFaint)
            }
        }
    }
}

@Composable
private fun StageHeat(heat: Float, round: Int, onRelease: () -> Unit) {
    val good = heat in 0.62f..0.88f
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "第 ${round + 1}/${HEAT_ROUNDS.size} 手：${HEAT_ROUNDS[round.coerceAtMost(HEAT_ROUNDS.size - 1)].second}",
            style = MaterialTheme.typography.titleSmall, color = Tokens.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text("火舌走到绿区再按「就这样」", fontSize = 12.sp, color = Tokens.InkFaint)
        Spacer(Modifier.height(26.dp))

        // 火候条
        Box(
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Tokens.SurfaceDeep)
        ) {
            // 绿区
            Box(
                Modifier
                    .fillMaxWidth(0.26f)
                    .fillMaxSize()
                    .padding(start = 0.dp)
            )
            Row(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(0.62f))
                Box(Modifier.weight(0.26f).fillMaxSize().background(Tokens.Green.copy(alpha = 0.22f)))
                Spacer(Modifier.weight(0.12f))
            }
            // 指针
            Row(Modifier.fillMaxSize()) {
                Spacer(Modifier.weight(heat.coerceIn(0.001f, 0.999f)))
                Box(Modifier.width(4.dp).fillMaxSize().background(if (good) Tokens.Green else Tokens.Tomato))
                Spacer(Modifier.weight((1f - heat).coerceIn(0.001f, 0.999f)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (good) "就在这儿！" else if (heat < 0.62f) "火还小" else "要糊了",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (good) Tokens.Green else Tokens.InkSoft
        )

        Spacer(Modifier.weight(1f))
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
        Box(
            Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(Color(0xFFFFF3E4), Tokens.SurfaceDeep))
                ),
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
private fun ResultCard(score: Int, grade: String, combo: Int, dishName: String, onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Text(grade, fontSize = 72.sp, fontWeight = FontWeight.Bold, color = gradeColor(grade))
        Text("$dishName 出餐", fontSize = 15.sp, color = Tokens.InkSoft)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScoreChip("得分", "$score")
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

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(title = "厨神在做菜", onBack = { vm.pop() }, subtitle = dishName)

        if (st == null) {
            EmptyState(
                title = "还没开始",
                desc = "等他点「开始做菜」，这里就会实时显示他在干什么"
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                STAGES.forEachIndexed { i, _ ->
                    Box(
                        Modifier
                            .weight(1f).height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i <= stageIdx) Tokens.Tomato else Tokens.SurfaceDeep)
                    )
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

            // 锅 + 火苗，随 heat 起伏
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(150.dp)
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
                        GlyphIcon(Glyph.Fire, (if (st.heat > 60) Tokens.Tomato else Tokens.Caramel), size = 18.dp)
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
