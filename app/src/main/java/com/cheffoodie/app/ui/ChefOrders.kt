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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.cheffoodie.app.Route
import com.cheffoodie.app.data.Order
import com.cheffoodie.app.data.OrderStatus

@Composable
fun ChefOrdersScreen(vm: AppViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    // 开发模式下才允许删单，先弹一次确认，免得顺手点掉
    var pendingDelete by remember { mutableStateOf<Order?>(null) }
    val pending = vm.orders.filter { it.status == OrderStatus.PENDING }
    val cooking = vm.orders.filter { it.status == OrderStatus.ACCEPTED }
    val done = vm.orders.filter { it.status == OrderStatus.DONE || it.status == OrderStatus.REJECTED }
    val list = listOf(pending, cooking, done)[tab]

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(title = "订单中心", onBack = { vm.root(Route.ChefHome) })
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(Tokens.RBtn))
                .background(Tokens.SurfaceWarm)
                .padding(4.dp)
        ) {
            TabSeg("待接单", pending.size, tab == 0, Modifier.weight(1f)) { tab = 0 }
            TabSeg("制作中", cooking.size, tab == 1, Modifier.weight(1f)) { tab = 1 }
            TabSeg("已结束", done.size, tab == 2, Modifier.weight(1f)) { tab = 2 }
        }
        if (vm.devMode) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF6F1EC))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.Trash, Tokens.Red, size = 14.dp)
                Spacer(Modifier.width(8.dp))
                Text("开发模式：卡片右上角可以直接删单，两端一起消失", fontSize = 11.5.sp, color = Tokens.InkSoft)
            }
        }
        Spacer(Modifier.height(14.dp))

        if (list.isEmpty()) {
            EmptyState(
                title = when (tab) {
                    0 -> "没有待处理的单子"
                    1 -> "灶台上空着"
                    else -> "还没有完成的记录"
                },
                desc = when (tab) {
                    0 -> "吃货下单后，这里会立刻响起来。"
                    1 -> "接了的单子会出现在这，做完记得点完成。"
                    else -> "做完的和拒绝的，都会留在这。"
                }
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 2.dp)
            ) {
                items(list.size) { i ->
                    val o = list[i]
                    ChefOrderCard(
                        order = o,
                        onAccept = { vm.acceptOrder(o.id) },
                        onReject = { vm.pendingReject = o.id },
                        onFinish = { vm.finishOrder(o.id) },
                        onCook = if (vm.cookGame) ({ vm.push(Route.CookGame(o.id)) }) else null,
                        artFor = { id -> vm.dishById(id)?.art ?: 0 },
                        onDelete = if (vm.devMode) ({ pendingDelete = o }) else null
                    )
                    Spacer(Modifier.height(12.dp))
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }

        pendingDelete?.let { o ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("删掉这条订单？", color = Tokens.Ink) },
                text = {
                    Text(
                        "「${o.items.joinToString("、") { it.name }.take(24)}」会从两台手机上一起消失。" +
                            "用来清测试单和误单，日常不需要。",
                        color = Tokens.InkSoft,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        vm.deleteOrder(o.id)
                        pendingDelete = null
                    }) { Text("删除", color = Tokens.Red, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) { Text("算了", color = Tokens.InkSoft) }
                },
                containerColor = Color.White
            )
        }
    }
}

@Composable
private fun TabSeg(text: String, count: Int, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text,
                color = if (selected) Tokens.Ink else Tokens.InkSoft,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
            if (count > 0) {
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier.clip(CircleShape).background(if (selected) Tokens.Tomato else Tokens.InkFaint)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text("$count", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ChefOrderCard(
    order: Order,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onFinish: () -> Unit,
    /** 传了它就用「做菜」小游戏代替「做完啦」 */
    onCook: (() -> Unit)? = null,
    artFor: (String) -> Int = { 0 },
    /** 开发模式才给：删掉这条订单 */
    onDelete: (() -> Unit)? = null
) {
    SoftCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Tokens.SurfaceWarm), contentAlignment = Alignment.Center) {
                Text(order.fromName.take(1), color = Tokens.TomatoDeep, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(order.fromName, style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
                Text("${clock(order.createdAt)} · ${timeAgo(order.createdAt)}", style = MaterialTheme.typography.bodySmall, color = Tokens.InkFaint)
            }
            when (order.status) {
                OrderStatus.PENDING -> Tag("待接单", Tokens.Tomato, Tokens.RedSoft)
                OrderStatus.ACCEPTED -> Tag("制作中", Tokens.Green, Tokens.GreenSoft)
                OrderStatus.DONE -> Tag("已完成", Tokens.InkSoft, Tokens.SurfaceWarm)
                OrderStatus.REJECTED -> Tag("已拒绝", Tokens.Red, Tokens.RedSoft)
            }
            if (onDelete != null) {
                Spacer(Modifier.width(7.dp))
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Tokens.RedSoft)
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) { GlyphIcon(Glyph.Trash, Tokens.Red, size = 15.dp) }
            }
        }

        Spacer(Modifier.height(13.dp))
        SoftDivider()
        Spacer(Modifier.height(11.dp))

        order.items.forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Tokens.SurfaceWarm)
                ) {
                    DishArt(if (item.custom) -1 else artFor(item.dishId), Modifier.fillMaxSize())
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, fontSize = 14.sp, color = Tokens.Ink, fontWeight = FontWeight.Medium)
                        if (item.custom) {
                            Spacer(Modifier.width(5.dp))
                            Tag("自定义", Tokens.Caramel, Color(0xFFFFF1DE))
                        }
                    }
                    Text(
                        "¥${fmtMoney(item.price)} × ${item.qty}" +
                            if (item.custom) " · 吃货报的价" else "",
                        fontSize = 12.sp,
                        color = Tokens.InkFaint
                    )
                    if (item.note.isNotBlank()) {
                        Text(
                            "这道菜：${item.note}",
                            fontSize = 11.5.sp,
                            color = Tokens.Caramel,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text("¥${fmtMoney(item.price * item.qty)}", fontSize = 14.sp, color = Tokens.Ink, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
        }

        if (order.note.isNotBlank()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFF6E2))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("备注：${order.note}", fontSize = 12.5.sp, color = Color(0xFF7A5B12))
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("合计", fontSize = 12.sp, color = Tokens.InkFaint)
            Spacer(Modifier.width(6.dp))
            Money(order.total, Tokens.Ink, 19)
            Spacer(Modifier.weight(1f))
            when (order.status) {
                OrderStatus.PENDING -> {
                    RejectButton(onReject)
                    Spacer(Modifier.width(9.dp))
                    SmallPrimary("接单", Tokens.Tomato, onAccept)
                }
                OrderStatus.ACCEPTED -> {
                    if (onCook != null) {
                        SmallPrimary("做菜", Tokens.Tomato, onCook)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            "直接出餐",
                            fontSize = 12.5.sp,
                            color = Tokens.InkFaint,
                            modifier = Modifier
                                .clip(RoundedCornerShape(Tokens.RChip))
                                .clickable { onFinish() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    } else {
                        SmallPrimary("做完啦", Tokens.Green, onFinish)
                    }
                }
                OrderStatus.DONE -> Text("已出餐", fontSize = 12.5.sp, color = Tokens.InkFaint)
                OrderStatus.REJECTED -> Text("原因：${order.rejectReason ?: "—"}", fontSize = 12.sp, color = Tokens.Red)
            }
        }

        // 出餐后吃货的评价
        if (order.status == OrderStatus.DONE) {
            Spacer(Modifier.height(11.dp))
            if (order.reviewed) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF9EC))
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StarRow(order.stars, size = 13.dp, emptyTone = Color(0xFFE7D9CC))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "${order.fromName} 的评价",
                            fontSize = 11.sp,
                            color = Color(0xFF7A5B12)
                        )
                    }
                    if (order.reviewText.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(order.reviewText, fontSize = 12.5.sp, color = Tokens.InkSoft)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphIcon(Glyph.Star, Tokens.InkFaint, size = 13.dp, stroke = 1.8.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("等 ${order.fromName} 评价", fontSize = 11.5.sp, color = Tokens.InkFaint)
                }
            }
        }
    }
}

@Composable
fun SmallPrimary(text: String, tone: Color, onClick: () -> Unit, filled: Boolean = true) {
    Box(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (filled) tone else tone.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (filled) Color.White else tone, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RejectSheet(vm: AppViewModel) {
    val orderId = vm.pendingReject ?: return
    var custom by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<String?>(null) }
    val reason = picked ?: custom

    BottomPanel(onDismiss = { vm.pendingReject = null }) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("拒绝这单", style = MaterialTheme.typography.headlineSmall, color = Tokens.Ink)
            Spacer(Modifier.height(4.dp))
            Text("说清楚原因，他那边会立刻收到提示。", style = MaterialTheme.typography.bodySmall, color = Tokens.InkFaint)
            Spacer(Modifier.height(18.dp))

            QUICK_REASONS.forEach { r ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (picked == r) Tokens.RedSoft else Tokens.SurfaceWarm)
                        .border(1.dp, if (picked == r) Tokens.Red.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(13.dp))
                        .clickable { picked = r; custom = "" }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(r, fontSize = 14.sp, color = if (picked == r) Tokens.Red else Tokens.Ink, modifier = Modifier.weight(1f))
                    if (picked == r) GlyphIcon(Glyph.Check, Tokens.Red, size = 16.dp, stroke = 2.4.dp)
                }
            }

            Spacer(Modifier.height(8.dp))
            AppField(custom, { custom = it.take(30); picked = null }, "或者自己说一句", Modifier.fillMaxWidth(), textSize = 14)

            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = "确认拒绝",
                modifier = Modifier.fillMaxWidth(),
                enabled = reason.isNotBlank(),
                tone = Tokens.Red,
                onClick = {
                    vm.rejectOrder(orderId, reason)
                    vm.pendingReject = null
                }
            )
        }
    }
}
