package com.cheffoodie.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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

/**
 * 灶台边的消遣：四款不用联网的小游戏，一盘两分钟左右。
 * 全部本地判定、本地记分，成绩只写进本机 prefs，不上云。
 */
data class ArcadeGame(
    val id: String,
    val name: String,
    val mark: String,
    val tagline: String,
    val how: String,
    val span: String,
    val accent: Color
)

val ARCADE_GAMES = listOf(
    ArcadeGame(
        "merge", "叠锅", "锅",
        "两个一样的并成一个，能叠到几层",
        "上下左右滑，合出「锅王」",
        "不限时", Tokens.Tomato
    ),
    ArcadeGame(
        "mole", "拍蒜", "蒜",
        "六十秒里看见蒜就拍，看见辣椒别碰",
        "九宫格里点蒜头，辣椒扣分",
        "60 秒", Tokens.Caramel
    ),
    ArcadeGame(
        "memory", "记菜单", "菜",
        "六道菜的牌，两两翻出来配对",
        "翻两张一样的就成一道菜",
        "1 分钟", Tokens.Green
    ),
    ArcadeGame(
        "catch", "接单", "单",
        "拖锅接住掉下来的单子，漏三个收摊",
        "左右拖锅，菜掉进锅里",
        "越快越乱", Tokens.Gold
    )
)

fun arcadeGameById(id: String): ArcadeGame? = ARCADE_GAMES.firstOrNull { it.id == id }

// ————————————————————— 大厅 —————————————————————

@Composable
fun ArcadeHubScreen(vm: AppViewModel) {
    val bests = vm.arcadeBest
    val totalBest = ARCADE_GAMES.sumOf { bests[it.id] ?: 0 }
    val played = ARCADE_GAMES.count { (bests[it.id] ?: 0) > 0 }

    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = "小游戏",
            onBack = { vm.pop() },
            subtitle = "不用网络 · 一盘两分钟"
        )
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            HeroCard(totalBest = totalBest, played = played)
            Spacer(Modifier.height(16.dp))

            ARCADE_GAMES.chunked(2).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { g ->
                        GameTile(
                            game = g,
                            best = bests[g.id] ?: 0,
                            modifier = Modifier.weight(1f)
                        ) { vm.push(com.cheffoodie.app.Route.Game(g.id)) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "成绩只记在这台手机上，换机就重新开始。想玩就玩，不耽误做饭。",
                fontSize = 11.5.sp,
                color = Tokens.InkFaint,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun HeroCard(totalBest: Int, played: Int) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(
                Brush.linearGradient(
                    listOf(Tokens.SurfaceWarm, Tokens.SurfaceDeep)
                )
            )
            .padding(18.dp)
    ) {
        Column {
            Text(
                "灶台边的消遣",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Tokens.Ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "四款小游戏，等菜的时候、收摊以后，一盘两分钟。",
                fontSize = 12.5.sp,
                color = Tokens.InkSoft,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiniStat("玩过", "$played / 4")
                Spacer(Modifier.width(10.dp))
                MiniStat("总纪录", "$totalBest")
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            GlyphIcon(Glyph.Fire, Tokens.Tomato, size = 26.dp, stroke = 1.9.dp)
        }
    }
}

@Composable
fun MiniStat(label: String, value: String) {
    Column(
        Modifier
            .clip(RoundedCornerShape(Tokens.RChip))
            .background(Color.White.copy(alpha = 0.7f))
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 9.5.sp, color = Tokens.InkFaint)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
    }
}

@Composable
private fun GameTile(game: ArcadeGame, best: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(Tokens.RCard))
            .background(game.accent.copy(alpha = 0.07f))
            .border(1.dp, game.accent.copy(alpha = 0.18f), RoundedCornerShape(Tokens.RCard))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(game.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Text(game.mark, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = game.accent)
        }
        Spacer(Modifier.height(12.dp))
        Text(game.name, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
        Spacer(Modifier.height(4.dp))
        Text(
            game.tagline,
            fontSize = 11.sp,
            color = Tokens.InkFaint,
            lineHeight = 15.5.sp,
            minLines = 2
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (best > 0) "最高 $best" else "还没玩过",
                fontSize = 11.sp,
                fontWeight = if (best > 0) FontWeight.SemiBold else FontWeight.Normal,
                color = if (best > 0) game.accent else Tokens.InkFaint
            )
            Spacer(Modifier.weight(1f))
            Text(game.span, fontSize = 10.sp, color = Tokens.InkFaint)
        }
    }
}

// ————————————————————— 单款游戏 —————————————————————

@Composable
fun ArcadeGameScreen(vm: AppViewModel, gameId: String) {
    val game = arcadeGameById(gameId)
    if (game == null) {
        Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
            AppTopBar(title = "小游戏", onBack = { vm.pop() })
            EmptyState(title = "没有这一款", desc = "回到大厅重新挑一个")
        }
        return
    }
    val best = vm.bestOf(game.id)
    val onScore: (Int) -> Boolean = { s -> vm.submitArcade(game.id, s) }
    val back = { vm.pop() }

    when (game.id) {
        "merge" -> MergePotScreen(game, best, onScore, back)
        "mole" -> TapGarlicScreen(game, best, onScore, back)
        "memory" -> MenuMemoryScreen(game, best, onScore, back)
        else -> CatchOrderScreen(game, best, onScore, back)
    }
}

/**
 * 每款游戏共用的外框：顶栏 + 最高分 + 一个可放结算层的区域。
 * hud 是一行状态胶囊（分数、倒计时、连击……），各游戏自己决定放什么。
 */
@Composable
fun GameScaffold(
    game: ArcadeGame,
    best: Int,
    onBack: () -> Unit,
    hud: @Composable RowScope.() -> Unit = {},
    overlay: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(Tokens.Cream)) {
        AppTopBar(
            title = game.name,
            onBack = onBack,
            subtitle = game.how,
            right = {
                Column(horizontalAlignment = Alignment.End) {
                    Text("最高", fontSize = 9.5.sp, color = Tokens.InkFaint)
                    Text(
                        if (best > 0) "$best" else "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (best > 0) game.accent else Tokens.InkFaint
                    )
                }
            }
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = hud
                )
                content()
            }
            if (overlay != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Tokens.Ink.copy(alpha = 0.32f)),
                    contentAlignment = Alignment.Center
                ) { overlay() }
            }
        }
    }
}

/** 一局结束的结算卡：报分数、破纪录给个标记、两个出口 */
@Composable
fun GameOverCard(
    game: ArcadeGame,
    title: String,
    score: Int,
    best: Int,
    isNew: Boolean,
    note: String,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    SoftCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp),
        padding = 22.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(game.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) { Text(game.mark, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = game.accent) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
                Text(
                    if (isNew) "刷新了自己的纪录" else "最高 $best",
                    fontSize = 11.5.sp,
                    color = if (isNew) game.accent else Tokens.InkFaint,
                    fontWeight = if (isNew) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$score", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
            Spacer(Modifier.width(6.dp))
            Text("分", fontSize = 13.sp, color = Tokens.InkFaint, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (note.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(note, fontSize = 12.sp, color = Tokens.InkSoft, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = "再来一局", modifier = Modifier.fillMaxWidth(), tone = game.accent, onClick = onRetry)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(text = "不玩了", modifier = Modifier.fillMaxWidth(), tone = game.accent, onClick = onExit)
    }
}

/** 游戏里的分数胶囊 */
@Composable
fun GameChip(label: String, value: String, accent: Color = Tokens.Ink, alert: Boolean = false) {
    Column(
        Modifier
            .clip(RoundedCornerShape(Tokens.RChip))
            .background(if (alert) Tokens.RedSoft else Color.White)
            .border(
                1.dp,
                if (alert) Tokens.Red.copy(alpha = 0.3f) else Tokens.Line,
                RoundedCornerShape(Tokens.RChip)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 9.5.sp, color = Tokens.InkFaint)
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (alert) Tokens.Red else accent)
    }
}

/** 未开始时的一句玩法说明 + 开始按钮 */
@Composable
fun ColumnScope.GameIntro(
    game: ArcadeGame,
    lines: List<String>,
    tip: String,
    onStart: () -> Unit
) {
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
            lines.forEach { l ->
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("·", fontSize = 13.sp, color = game.accent, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(7.dp))
                    Text(l, fontSize = 12.5.sp, color = Tokens.InkSoft, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(tip, fontSize = 11.5.sp, color = Tokens.InkFaint, lineHeight = 17.sp)
        }
    }
    Spacer(Modifier.height(18.dp))
    PrimaryButton(text = "开始", modifier = Modifier.fillMaxWidth(), tone = game.accent, onClick = onStart)
    Spacer(Modifier.weight(1f))
}
