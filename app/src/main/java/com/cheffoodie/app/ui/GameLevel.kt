package com.cheffoodie.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 四款共用的关卡曲线。
 *
 * 手感目标是「一直想再开一局」：每三关提一档，第 7、13、19 关往回松一格 —— 
 * 玩家刚觉得吃力就被送一关，正上瘾时再狠狠加难度。
 * 所有倍率都从第 1 关的 1.0 起算，方便各游戏自己乘上去。
 */
data class LevelTune(
    val level: Int,
    /** 难度档，从 0 起，每三关 +1 */
    val tier: Int,
    /** 这一关是「喘气关」：难度回落到上一档 */
    val breath: Boolean,
    /** 出怪 / 掉落 / 翻牌的整体速度倍率 */
    val speed: Float,
    /** 密度：出怪频率、牌数、道具率 */
    val density: Float,
    /** 容错：给的时间与命数倍率，越低越紧 */
    val margin: Float
)

fun tuneOf(level: Int): LevelTune {
    val lv = level.coerceAtLeast(1)
    val raw = ((lv - 1) / 3).coerceIn(0, 9)
    // 第 7、13、19、25 关往回松一档
    val breath = lv > 3 && (lv - 1) % 6 == 0
    val tier = if (breath) (raw - 1).coerceAtLeast(0) else raw
    return LevelTune(
        level = lv,
        tier = tier,
        breath = breath,
        speed = 1f + tier * 0.15f,
        density = 1f + tier * 0.18f,
        margin = (1f - tier * 0.055f).coerceAtLeast(0.6f)
    )
}

/** 关卡名：给玩家一个「到哪儿了」的感觉，不写玩法说明 */
fun levelTag(tune: LevelTune): String = when {
    tune.breath -> "松口气"
    tune.level <= 3 -> "热身"
    tune.level <= 6 -> "上劲"
    tune.level <= 9 -> "起势"
    tune.level <= 12 -> "硬茬"
    tune.level <= 15 -> "老手"
    else -> "灶王"
}

// ————————————————————— 关卡之间的小卡 —————————————————————

/**
 * 开局前的关卡卡：只报关卡与目标，不写玩法。
 * 玩法靠界面自己解释，玩家点两下就懂了。
 */
@Composable
fun androidx.compose.foundation.layout.ColumnScope.LevelBanner(
    level: Int,
    goal: String,
    accent: Color,
    startLabel: String = "开始",
    muted: Boolean = false,
    onStart: () -> Unit
) {
    val tune = tuneOf(level)
    Spacer(Modifier.weight(1f))
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .clip(RoundedCornerShape(Tokens.RCard))
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.12f), accent.copy(alpha = 0.04f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.2f), RoundedCornerShape(Tokens.RCard))
                .padding(horizontal = 30.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "第 $level 关",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = Tokens.Ink
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        levelTag(tune),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(Tokens.RChip))
                            .background(accent.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(goal, fontSize = 12.5.sp, color = Tokens.InkSoft)
            }
        }
        Spacer(Modifier.height(18.dp))
        PrimaryButton(
            text = startLabel,
            modifier = Modifier.fillMaxWidth(),
            tone = accent,
            enabled = !muted,
            onClick = onStart
        )
    }
    Spacer(Modifier.weight(1f))
}

/** 过关的浮层：报了成绩就往下一关 */
@Composable
fun LevelClearCard(
    level: Int,
    gained: String,
    accent: Color,
    onNext: () -> Unit
) {
    SoftCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp),
        padding = 22.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("过了", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(Modifier.height(6.dp))
            Text("第 $level 关", fontSize = 13.sp, color = Tokens.InkSoft)
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(Tokens.RChip))
                    .background(accent.copy(alpha = 0.1f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(gained, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = accent)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton(text = "下一关", modifier = Modifier.fillMaxWidth(), tone = accent, onClick = onNext)
        }
    }
}

/** 局终的浮层（比 GameOverCard 多一栏关卡进度） */
@Composable
fun RunOverCard(
    game: ArcadeGame,
    title: String,
    score: Int,
    level: Int,
    bestScore: Int,
    bestLevel: Int,
    isNew: Boolean,
    note: String,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    SoftCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
        padding = 22.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameArt(Modifier.width(40.dp).height(40.dp)) { u -> gameMarkArt(u, game.id) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
                Text(
                    if (isNew) "刷新了自己的纪录" else "自己最高 $bestScore 分",
                    fontSize = 11.5.sp,
                    color = if (isNew) game.accent else Tokens.InkFaint,
                    fontWeight = if (isNew) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$score", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Tokens.Ink)
            Spacer(Modifier.width(5.dp))
            Text("分", fontSize = 13.sp, color = Tokens.InkFaint, modifier = Modifier.padding(bottom = 7.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill("到达", "第 $level 关", game.accent)
            StatPill("最好", if (bestLevel > 0) "第 $bestLevel 关" else "—", Tokens.InkSoft)
        }
        if (note.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(note, fontSize = 12.sp, color = Tokens.InkSoft, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(text = "再来", modifier = Modifier.fillMaxWidth(), tone = game.accent, onClick = onRetry)
        Spacer(Modifier.height(10.dp))
        SecondaryButton(text = "退出", modifier = Modifier.fillMaxWidth(), tone = game.accent, onClick = onExit)
    }
}

@Composable
private fun StatPill(label: String, value: String, accent: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(Tokens.RChip))
            .background(accent.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 10.sp, color = Tokens.InkFaint)
        Spacer(Modifier.width(5.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}

/** 大厅与结算卡上的小图标：用同一套可爱素材，不再拿汉字顶替 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.gameMarkArt(u: Float, gameId: String) {
    when (gameId) {
        "merge" -> potArt(u, Face.HAPPY, gold = true)
        "mole" -> garlicArt(u, Face.HAPPY)
        "memory" -> ticketArt(u, 0, Face.HAPPY)
        else -> potArt(u, Face.HAPPY)
    }
}
