package com.cheffoodie.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.cheffoodie.app.data.ChatMessage
import com.cheffoodie.app.data.Role
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 快捷招呼语：日常聊天大量是固定表达，点一下比打一行字快 */
private val QUICK_PHRASES = listOf(
    "今晚想吃什么？",
    "我到家了",
    "辛苦啦",
    "好吃！",
    "还要一碗饭"
)

@Composable
fun ChatScreen(vm: AppViewModel) {
    val isChef = vm.role == Role.CHEF
    val otherName = if (isChef) "吃货" else (vm.kitchen.chefName.ifBlank { "厨神" })
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) vm.sendImageFromUri(uri) }

    LaunchedEffect(Unit) { vm.refreshChat() }
    LaunchedEffect(vm.chat.size) {
        if (vm.chat.isNotEmpty()) listState.animateScrollToItem(vm.chat.lastIndex)
    }

    Column(
        Modifier.fillMaxSize().background(Tokens.Cream)
    ) {
        AppTopBar(
            title = "打个招呼",
            onBack = { vm.pop() },
            subtitle = if (vm.kitchen.code.isBlank()) "还没进厨房" else "和 $otherName 说句话"
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (vm.chat.isEmpty()) {
                EmptyState(
                    title = if (vm.chatLoading) "正在翻聊天记录" else "还没说过话",
                    desc = if (vm.chatLoading) "稍等一下" else "发一句「今晚想吃什么」，比在菜单里猜快得多"
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vm.chat, key = { it.id }) { m ->
                        Bubble(
                            msg = m,
                            mine = m.from == (vm.nick.ifBlank { if (isChef) "厨神" else "吃货" }),
                            onRetry = { vm.retryChat(m.id) }
                        )
                    }
                }
            }
        }

        // 快捷招呼语
        androidx.compose.foundation.lazy.LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(QUICK_PHRASES) { p ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(Tokens.RPill))
                        .background(Tokens.Surface)
                        .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RPill))
                        .clickable { vm.sendText(p) }
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Text(p, fontSize = 13.sp, color = Tokens.InkSoft)
                }
            }
        }

        // 输入区：相机 + 输入框 + 发送
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Tokens.SurfaceWarm)
                    .clickable { pickImage.launch("image/*") },
                contentAlignment = Alignment.Center
            ) { GlyphIcon(Glyph.Camera, Tokens.InkSoft, size = 20.dp) }

            Spacer(Modifier.width(8.dp))

            Box(Modifier.weight(1f)) {
                AppField(
                    value = draft,
                    onValueChange = { if (it.length <= 300) draft = it },
                    placeholder = "说点什么…",
                    textSize = 15
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (draft.isBlank()) Tokens.SurfaceDeep else Tokens.Tomato)
                    .clickable(enabled = draft.isNotBlank()) {
                        vm.sendText(draft)
                        draft = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                GlyphIcon(
                    Glyph.Share,
                    if (draft.isBlank()) Tokens.InkFaint else Color.White,
                    size = 19.dp
                )
            }
        }
    }
}

@Composable
private fun Bubble(msg: ChatMessage, mine: Boolean, onRetry: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!mine) {
                Text(
                    msg.from.ifBlank { "对方" },
                    fontSize = 11.sp,
                    color = Tokens.InkFaint,
                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                )
            }

            val shape = RoundedCornerShape(
                topStart = if (mine) 18.dp else 6.dp,
                topEnd = if (mine) 6.dp else 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 18.dp
            )

            Box(
                Modifier
                    .clip(shape)
                    .background(if (mine) Tokens.Tomato else Tokens.Surface)
                    .then(
                        if (mine) Modifier else Modifier.border(1.dp, Tokens.Line, shape)
                    )
                    .clickable(
                        enabled = msg.state == "FAILED",
                        onClick = onRetry
                    )
            ) {
                if (msg.isImage) {
                    PhotoOrArt(
                        photo = msg.photo,
                        art = 0,
                        modifier = Modifier
                            .width(200.dp)
                            .heightIn(max = 240.dp)
                    )
                } else {
                    Text(
                        msg.text,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        color = if (mine) Color.White else Tokens.Ink,
                        fontSize = 15.sp
                    )
                }
            }

            Row(
                Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when (msg.state) {
                        "SENDING" -> "发送中"
                        "FAILED" -> "没发出去 · 点一下重试"
                        else -> fmtTime(msg.at)
                    },
                    fontSize = 10.sp,
                    color = if (msg.state == "FAILED") Tokens.Red else Tokens.InkFaint,
                    fontWeight = if (msg.state == "FAILED") FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

private fun fmtTime(at: Long): String {
    if (at <= 0L) return ""
    val now = System.currentTimeMillis()
    val sameDay = runCatching {
        val f = SimpleDateFormat("yyyyMMdd", Locale.CHINA)
        f.format(Date(now)) == f.format(Date(at))
    }.getOrDefault(false)
    if (sameDay) return SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(at))
    return SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(at))
}
