package com.cheffoodie.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.data.Ingredient
import com.cheffoodie.app.data.Pantry
import com.cheffoodie.app.data.Role
import com.cheffoodie.app.data.Stock

/** 常用的几样，厨师点一下就能加，不用每次都打字 */
private val QUICK_PANTRY = listOf(
    "土豆", "番茄", "鸡蛋", "青菜", "牛腩", "五花肉",
    "意大利面", "泡面", "葱", "姜", "蒜", "辣椒", "豆腐", "米饭"
)

@Composable
fun PantryScreen(vm: AppViewModel) {
    val isChef = vm.role == Role.CHEF
    val pantry = vm.pantry
    var draft by remember { mutableStateOf("") }
    // 改库存后先别挪位置：手指刚离开，列表就跳走会点错下一行。
    // 先冻结当前顺序，最后一次改动过 3 秒再按「没了 → 不多了 → 够用」重排。
    var pinnedOrder by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(pantry.items.map { it.id to it.stock }, pinnedOrder.isEmpty()) {
        if (pinnedOrder.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(3000)
        pinnedOrder = emptyList()
    }

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = "今天的食材",
            onBack = { vm.pop() },
            subtitle = pantryStamp(pantry)
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            PantrySummary(vm, pantry, isChef)

            if (isChef) {
                Spacer(Modifier.height(16.dp))
                AddIngredientCard(
                    draft = draft,
                    onDraft = { draft = it },
                    existing = pantry.items.map { it.name }.toSet(),
                    onAdd = { name ->
                        vm.addIngredient(name)
                        draft = ""
                    }
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(
                if (pantry.items.isEmpty()) "清单" else "清单 · ${pantry.items.size} 样",
                trailing = if (isChef && pantry.items.isNotEmpty()) {
                    {
                        Text(
                            "点状态可改",
                            fontSize = 11.5.sp,
                            color = Tokens.InkFaint
                        )
                    }
                } else null
            )
            Spacer(Modifier.height(10.dp))

            if (pantry.items.isEmpty()) {
                EmptyState(
                    title = if (isChef) "还没填食材" else "厨神还没填食材",
                    desc = if (isChef) "把冰箱里有的写下来，吃货点菜时心里有底。"
                    else "等他更新之后，这里会显示今天能用的食材。",
                    icon = { GlyphIcon(Glyph.List, Tokens.InkFaint, size = 40.dp, stroke = 1.4.dp) }
                )
            } else {
                val byStock = pantry.items.sortedBy { stockRank(it.stock) }
                val rows = if (pinnedOrder.isEmpty()) byStock else {
                    // 冻结期间：老条目守原位，新加的条目按库存排到后面
                    val alive = pantry.items.associateBy { it.id }
                    val kept = pinnedOrder.filter { alive.containsKey(it) }.mapNotNull { alive[it] }
                    kept + byStock.filter { it.id !in pinnedOrder }
                }
                SoftCard(padding = 6.dp) {
                    rows.forEachIndexed { i, item ->
                        IngredientRow(
                            item = item,
                            editable = isChef,
                            onCycle = {
                                if (pinnedOrder.isEmpty()) pinnedOrder = rows.map { it.id }
                                vm.cycleIngredient(item.id)
                            },
                            onRemove = { vm.removeIngredient(item.id) }
                        )
                        if (i != rows.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .height(1.dp)
                                    .background(Tokens.Line)
                            )
                        }
                    }
                }
            }

            if (!isChef) {
                Spacer(Modifier.height(20.dp))
                PingCard(vm, pantry)
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun stockRank(s: Stock): Int = when (s) {
    Stock.OUT -> 0
    Stock.LOW -> 1
    Stock.ENOUGH -> 2
}

/** 顶部那句更新时间：今天几点、昨天、还是几天前 */
private fun pantryStamp(p: Pantry): String {
    if (p.updatedAt <= 0L) return "还没填过"
    val who = p.updatedBy.ifBlank { "厨神" }
    return "$who 更新于 ${timeAgo(p.updatedAt)}"
}

@Composable
private fun PantrySummary(vm: AppViewModel, pantry: Pantry, isChef: Boolean) {
    val low = pantry.items.count { it.stock == Stock.LOW }
    val out = pantry.items.count { it.stock == Stock.OUT }
    val pendingPing = pantry.ping?.let { it.at > pantry.updatedAt } == true

    SoftCard(color = Tokens.SurfaceWarm, elevation = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (isChef) "灶台边有什么" else "厨神今天有的",
                    fontSize = 12.sp,
                    color = Tokens.InkFaint,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${pantry.items.size}",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Tokens.Ink
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("样食材", fontSize = 13.sp, color = Tokens.InkSoft, modifier = Modifier.padding(bottom = 5.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (out > 0) Tag("$out 样没了", Tokens.Red, Tokens.RedSoft)
                if (out > 0 && low > 0) Spacer(Modifier.height(6.dp))
                if (low > 0) Tag("$low 样不多了", Tokens.Gold, Color(0xFFFDF3DC))
                if (out == 0 && low == 0 && pantry.items.isNotEmpty()) {
                    Tag("都还够用", Tokens.Green, Tokens.GreenSoft)
                }
            }
        }

        // 吃货催过、而厨师还没动过这份清单
        if (pendingPing && isChef) {
            val ping = pantry.ping!!
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Tokens.RChip))
                    .background(Color.White)
                    .border(1.dp, Tokens.Caramel.copy(alpha = 0.45f), RoundedCornerShape(Tokens.RChip))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.Bell, Tokens.Caramel, size = 15.dp, stroke = 2.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${ping.by.ifBlank { "吃货" }} 在 ${timeAgo(ping.at)} 提醒你更新",
                        fontSize = 12.5.sp,
                        color = Tokens.Ink,
                        fontWeight = FontWeight.Medium
                    )
                    if (ping.note.isNotBlank()) {
                        Text("「${ping.note}」", fontSize = 11.5.sp, color = Tokens.InkFaint)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddIngredientCard(
    draft: String,
    onDraft: (String) -> Unit,
    existing: Set<String>,
    onAdd: (String) -> Unit
) {
    val canAdd = draft.isNotBlank() && draft.trim() !in existing
    SoftCard {
        FieldLabel("加一样食材")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppField(
                draft,
                { onDraft(it.take(16)) },
                "比如：番茄",
                Modifier.weight(1f),
                textSize = 15
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(Tokens.RBtn))
                    .background(if (canAdd) Tokens.Tomato else Tokens.SurfaceDeep)
                    .clickable(enabled = canAdd) { onAdd(draft.trim()) },
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(Glyph.Plus, if (canAdd) Color.White else Tokens.InkFaint, size = 22.dp, stroke = 2.2.dp)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUICK_PANTRY.filter { it !in existing }.forEach { name ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(Tokens.RChip))
                        .background(Tokens.SurfaceWarm)
                        .clickable { onAdd(name) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(name, fontSize = 12.5.sp, color = Tokens.InkSoft, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun IngredientRow(
    item: Ingredient,
    editable: Boolean,
    onCycle: () -> Unit,
    onRemove: () -> Unit
) {
    val (fg, bg) = when (item.stock) {
        Stock.ENOUGH -> Tokens.Green to Tokens.GreenSoft
        Stock.LOW -> Tokens.Gold to Color(0xFFFDF3DC)
        Stock.OUT -> Tokens.Red to Tokens.RedSoft
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                item.name.take(1),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.stock == Stock.OUT) Tokens.InkSoft else Tokens.Ink
            )
            if (item.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(item.note, fontSize = 11.5.sp, color = Tokens.InkFaint, maxLines = 1)
            }
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(Tokens.RPill))
                .background(bg)
                .then(
                    if (editable) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onCycle() } else Modifier
                )
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Text(item.stock.label, fontSize = 11.5.sp, color = fg, fontWeight = FontWeight.SemiBold)
        }
        if (editable) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(Glyph.Trash, Tokens.InkFaint, size = 16.dp, stroke = 1.8.dp)
            }
        }
    }
}

@Composable
private fun PingCard(vm: AppViewModel, pantry: Pantry) {
    val ping = pantry.ping
    val waiting = ping != null && ping.at > pantry.updatedAt

    SoftCard(color = Tokens.SurfaceWarm, elevation = 0.dp) {
        Text(
            if (waiting) "已经催过了" else "食材对不上？",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Tokens.Ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (waiting) {
                "你在 ${timeAgo(ping!!.at)} 提醒过，等厨神更新这一版。"
            } else {
                "想让厨神补点什么、或者清单太旧了，喊他一声，他那会响。"
            },
            fontSize = 12.sp,
            color = Tokens.InkFaint,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = if (waiting) "再催一次" else "提醒厨神更新食材",
            modifier = Modifier.fillMaxWidth(),
            tone = if (waiting) Tokens.Caramel else Tokens.Tomato,
            onClick = { vm.pingPantry() }
        )
        if (waiting && ping!!.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "附言：「${ping.note}」",
                fontSize = 11.5.sp,
                color = Tokens.InkFaint
            )
        }
    }
}
