package com.cheffoodie.app.ui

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.Route
import com.cheffoodie.app.data.Role

@Composable
fun RolePickScreen(vm: AppViewModel) {
    Box(Modifier.fillMaxSize().background(Tokens.Cream)) {
        // 顶部暖色光晕
        Box(
            Modifier
                .size(430.dp)
                .offset(x = 130.dp, y = (-210).dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0x33F2994A), Color(0x00F2994A))))
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(46.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Tokens.Tomato),
                    contentAlignment = Alignment.Center
                ) { GlyphIcon(Glyph.Pot, Color.White, size = 24.dp, stroke = 2.dp) }
                Spacer(Modifier.width(10.dp))
                Text("SFP 餐馆", color = Tokens.InkFaint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp)
            }

            Spacer(Modifier.height(26.dp))
            Text("今天这顿饭", style = MaterialTheme.typography.displayLarge, color = Tokens.Ink)
            Text("谁说了算？", style = MaterialTheme.typography.displayLarge, color = Tokens.Tomato)
            Spacer(Modifier.height(12.dp))
            Text(
                "一个掌勺，一个点单。选好你的角色，进同一间厨房。",
                style = MaterialTheme.typography.bodyMedium,
                color = Tokens.InkSoft
            )

            Spacer(Modifier.height(34.dp))

            RoleCardChef { vm.pickRole(Role.CHEF) }
            Spacer(Modifier.height(14.dp))
            RoleCardFoodie { vm.pickRole(Role.FOODIE) }

            Spacer(Modifier.height(26.dp))

            if (vm.kitchen.code.isNotBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Tokens.RBtn))
                        .background(Color.White)
                        .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RBtn))
                        .clickable { vm.enterRemembered() }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Dot(Tokens.Green)
                    Spacer(Modifier.width(9.dp))
                    Text("上次的厨房", style = MaterialTheme.typography.bodyMedium, color = Tokens.InkSoft)
                    Spacer(Modifier.weight(1f))
                    Text(
                        vm.kitchen.chefName.ifBlank { "继续" },
                        color = Tokens.Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp)
                }
            }

            Spacer(Modifier.height(30.dp))
            Text(
                "同一间厨房的两个人，能看到同一份菜单和同一张订单。",
                style = MaterialTheme.typography.bodySmall,
                color = Tokens.InkFaint,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun RoleCardChef(onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(152.dp)
            .shadow(18.dp, RoundedCornerShape(Tokens.RCard), ambientColor = Color(0x33C13F1B), spotColor = Color(0x33C13F1B))
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(Brush.linearGradient(listOf(Tokens.Tomato, Tokens.Caramel)))
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        // 装饰圆
        Box(
            Modifier
                .size(150.dp)
                .offset(x = 210.dp, y = 42.dp)
                .clip(CircleShape)
                .background(Color(0x1FFFFFFF))
        )
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("厨神", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x33FFFFFF))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) { Text("掌勺的", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(6.dp))
            Text("我有拿手菜，报个价", color = Color(0xE6FFFFFF), fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("设置菜单 · 接单 · 出餐", color = Color(0xB3FFFFFF), fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("开厨房", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(2.dp))
                    GlyphIcon(Glyph.Chevron, Color.White, size = 16.dp, stroke = 2.2.dp)
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0x2EFFFFFF)),
            contentAlignment = Alignment.Center
        ) { GlyphIcon(Glyph.Pot, Color.White, size = 30.dp, stroke = 1.9.dp) }
    }
}

@Composable
private fun RoleCardFoodie(onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(152.dp)
            .shadow(12.dp, RoundedCornerShape(Tokens.RCard), ambientColor = Tokens.Shadow, spotColor = Tokens.Shadow)
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(Color.White)
            .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RCard))
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("吃货", color = Tokens.Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(6.dp)).background(Tokens.SurfaceWarm)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) { Text("点单的", color = Tokens.InkSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(6.dp))
            Text("我负责挑选和期待", color = Tokens.InkSoft, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("逛菜单 · 下单 · 催饭", color = Tokens.InkFaint, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("点菜", color = Tokens.Tomato, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(2.dp))
                    GlyphIcon(Glyph.Chevron, Tokens.Tomato, size = 16.dp, stroke = 2.2.dp)
                }
            }
        }
        Box(
            Modifier.align(Alignment.TopEnd).size(54.dp).clip(CircleShape).background(Tokens.SurfaceWarm),
            contentAlignment = Alignment.Center
        ) {
            DishArt(6, Modifier.size(46.dp))
        }
    }
}

@Composable
fun SetupScreen(vm: AppViewModel) {
    var isChef by remember { mutableStateOf(vm.role != Role.FOODIE) }
    var name by remember { mutableStateOf(vm.nick) }
    var passDraft by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val remembered = vm.kitchen
    val hasRemembered = remembered.code.isNotBlank()

    Column(
        Modifier
            .fillMaxSize()
            .background(Tokens.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        AppTopBar(
            title = if (isChef) "厨房" else "进厨房",
            onBack = { vm.backToRolePick() }
        )
        Spacer(Modifier.height(6.dp))

        Text(
            if (isChef) "一句话就是门牌。继续上次那间，或者今天重新开一间。"
            else "问厨神要那句话，输进来就上桌。",
            style = MaterialTheme.typography.bodyMedium,
            color = Tokens.InkSoft
        )
        Spacer(Modifier.height(24.dp))

        // 角色切换
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Tokens.RBtn))
                .background(Tokens.SurfaceWarm)
                .padding(4.dp)
        ) {
            SegItem("我是厨神", isChef, Modifier.weight(1f)) { isChef = true; error = null }
            SegItem("我是吃货", !isChef, Modifier.weight(1f)) { isChef = false; error = null }
        }

        Spacer(Modifier.height(26.dp))

        // 老房客：先给一张「回上次那间」的卡，别逼着重新开
        if (hasRemembered) {
            ContinueCard(
                title = remembered.chefName.ifBlank { "上次的厨房" },
                sub = if (isChef) "口令还在这台手机上，直接推门" else "上次待过的那间，直接回去"
            ) { vm.enterRemembered() }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SoftDivider(Modifier.weight(1f))
                Text(
                    if (isChef) "或者新开一间" else "或者用另一句口令进",
                    fontSize = 11.5.sp,
                    color = Tokens.InkFaint,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                SoftDivider(Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
        }

        FieldLabel(if (isChef) "招牌上写谁" else "你的名字")
        AppField(
            value = name,
            onValueChange = { name = it.take(12) },
            placeholder = if (isChef) "比如：老王 / 陈家小灶" else "比如：小王 / 隔壁饿狼",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(20.dp))
        FieldLabel("厨房口令")
        AppField(
            value = passDraft,
            onValueChange = {
                if (it.codePointCount(0, it.length) <= 20) { passDraft = it; error = null }
            },
            placeholder = if (isChef) "想一句好记的，比如：今晚吃面" else "厨神告诉你的那句话",
            modifier = Modifier.fillMaxWidth(),
            trailing = {
                if (passDraft.isNotEmpty()) {
                    Text(
                        "${passDraft.codePointCount(0, passDraft.length)}/20",
                        fontSize = 11.sp,
                        color = Tokens.InkFaint
                    )
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (isChef) "这句话就是门牌：两个人用同一句进同一间厨房，也拿它加密聊天备份。中文、大小写、符号都行，最多 20 个字符。"
            else "和厨神用的是同一句。区分大小写，符号也要一模一样。",
            style = MaterialTheme.typography.bodySmall,
            color = Tokens.InkFaint,
            lineHeight = 17.sp
        )

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlyphIcon(Glyph.Close, Tokens.Red, size = 14.dp, stroke = 2.dp)
                Spacer(Modifier.width(6.dp))
                Text(error!!, color = Tokens.Red, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(28.dp))
        PrimaryButton(
            text = when {
                busy -> "正在推门…"
                isChef -> "挂招牌，开张"
                else -> "推门进去"
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && passDraft.isNotBlank(),
            onClick = {
                error = null
                busy = true
                val done: (Boolean, String) -> Unit = { ok, msg ->
                    busy = false
                    if (!ok) error = msg
                }
                if (isChef) vm.createKitchen(name, passDraft, done)
                else vm.joinKitchen(passDraft, name, done)
            }
        )

        Spacer(Modifier.height(18.dp))
        if (isChef) {
            TipCard(
                "开张后系统会放入 29 道示例菜，你可以改价格、换图、删掉重写。"
            )
            Spacer(Modifier.height(22.dp))
            Text("开张后你会拿到", style = MaterialTheme.typography.labelMedium, color = Tokens.InkFaint)
            Spacer(Modifier.height(10.dp))
            PerkRow(Glyph.List, "一张自己的菜单", "写菜名、标价、配图，随时上下架")
            PerkRow(Glyph.Lock, "一句门牌口令", "告诉他同一句，推门就进")
            PerkRow(Glyph.Bell, "一个会响的订单台", "有人下单，手机立刻提醒")
        } else {
            TipCard("进去以后菜单是实时同步的，厨神改价你这边立刻能看到。")
            Spacer(Modifier.height(22.dp))
            Text("进去以后你能做", style = MaterialTheme.typography.labelMedium, color = Tokens.InkFaint)
            Spacer(Modifier.height(10.dp))
            PerkRow(Glyph.Pot, "逛他挂出来的菜单", "按分类挑，看图和介绍")
            PerkRow(Glyph.Cart, "下单并留言", "少放辣、几点吃，都能写")
            PerkRow(Glyph.Check, "盯住订单状态", "接单、拒绝，都会告诉你")
        }
        Spacer(Modifier.height(30.dp))
    }
}

/** 老房客回上次那间：比让人重填一遍口令友好得多 */
@Composable
private fun ContinueCard(title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(Tokens.RCard), ambientColor = Tokens.Shadow, spotColor = Tokens.Shadow)
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(Color.White)
            .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RCard))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Tokens.SurfaceWarm),
            contentAlignment = Alignment.Center
        ) { GlyphIcon(Glyph.Pot, Tokens.Tomato, size = 22.dp) }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text("回到「$title」", fontSize = 15.5.sp, color = Tokens.Ink, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(sub, fontSize = 11.5.sp, color = Tokens.InkFaint)
        }
        GlyphIcon(Glyph.Chevron, Tokens.Tomato, size = 18.dp, stroke = 2.2.dp)
    }
}

@Composable
private fun PerkRow(glyph: Glyph, title: String, sub: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Tokens.SurfaceWarm),
            contentAlignment = Alignment.Center
        ) { GlyphIcon(glyph, Tokens.Tomato, size = 16.dp) }
        Spacer(Modifier.width(11.dp))
        Column {
            Text(title, fontSize = 14.sp, color = Tokens.Ink, fontWeight = FontWeight.Medium)
            Text(sub, fontSize = 11.5.sp, color = Tokens.InkFaint)
        }
    }
}

@Composable
private fun SegItem(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .then(
                if (selected) Modifier.shadow(4.dp, RoundedCornerShape(13.dp), ambientColor = Tokens.Shadow, spotColor = Tokens.Shadow)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) Tokens.Tomato else Tokens.InkSoft,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = Tokens.InkSoft,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
fun TipCard(text: String, tone: Color = Tokens.Gold) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFF6E2))
            .padding(14.dp)
    ) {
        GlyphIcon(Glyph.Fire, tone, size = 16.dp, filled = true)
        Spacer(Modifier.width(9.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A5B12))
    }
}
