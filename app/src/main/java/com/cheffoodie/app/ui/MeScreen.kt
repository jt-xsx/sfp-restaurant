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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.Route
import com.cheffoodie.app.data.Role

@Composable
fun MeScreen(vm: AppViewModel) {
    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf(vm.nick) }
    var confirmReset by remember { mutableStateOf(false) }
    var showServer by remember { mutableStateOf(false) }
    var serverDraft by remember { mutableStateOf(vm.serverUrl) }
    val clipboard = LocalClipboardManager.current
    val isChef = vm.role == Role.CHEF

    Column(
        Modifier
            .fillMaxSize()
            .background(Tokens.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        AppTopBar(
            title = "我的",
            onBack = { vm.root(if (isChef) Route.ChefHome else Route.Menu) }
        )

        Spacer(Modifier.height(6.dp))

        SoftCard(Modifier.fillMaxWidth(), padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(60.dp).clip(CircleShape).background(Tokens.Tomato), contentAlignment = Alignment.Center) {
                    Text(vm.nick.take(1).ifBlank { "我" }, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    if (!editing) {
                        Text(
                            vm.nick.ifBlank { "还没起名" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Tokens.Ink
                        )
                    } else {
                        AppField(
                            nameDraft,
                            { nameDraft = it.take(12) },
                            "你的名字",
                            Modifier.fillMaxWidth(),
                            textSize = 15
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tag(
                            if (isChef) "厨神" else "吃货",
                            if (isChef) Tokens.TomatoDeep else Tokens.Green,
                            if (isChef) Tokens.SurfaceDeep else Tokens.GreenSoft
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("厨房 ${vm.kitchen.code}", fontSize = 12.sp, color = Tokens.InkFaint)
                    }
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Tokens.SurfaceWarm)
                        .clickable {
                            if (editing) {
                                vm.updateNick(nameDraft)
                                vm.renameKitchen(nameDraft)
                            } else {
                                nameDraft = vm.nick
                            }
                            editing = !editing
                        }
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Text(
                        if (editing) "保存" else "改名",
                        color = Tokens.Tomato,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        if (isChef) {
            SoftCard(Modifier.fillMaxWidth(), color = Color(0xFFFFF3E7), elevation = 0.dp) {
                Text("厨房邀请码", fontSize = 11.5.sp, color = Tokens.InkSoft)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        vm.kitchen.code,
                        color = Tokens.TomatoDeep,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .clickable { clipboard.setText(AnnotatedString(vm.kitchen.code)) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) { Text("复制", color = Tokens.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                }
                Spacer(Modifier.height(6.dp))
                Text("把这 6 位发给他，他就能进你的厨房点菜。", fontSize = 11.5.sp, color = Tokens.InkFaint)
            }
            Spacer(Modifier.height(18.dp))
        }

        SectionTitle("设置")
        Spacer(Modifier.height(10.dp))

        SettingRow(
            title = "云端同步",
            sub = if (vm.connected) "已连接 · 两台手机实时互通" else "未连接 · 现在只在本机",
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(if (vm.connected) Tokens.Green else Tokens.InkFaint, size = 8.dp)
                    Spacer(Modifier.width(7.dp))
                    GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp)
                }
            },
            onClick = { serverDraft = vm.serverUrl; showServer = true }
        )
        Spacer(Modifier.height(9.dp))
        SettingRow(
            title = "提示音",
            sub = if (vm.soundOn) "下单、接单、拒单都有声音" else "静音，只看横幅",
            trailing = {
                Switch(
                    checked = vm.soundOn,
                    onCheckedChange = { vm.toggleSound() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Tokens.Tomato,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFE2D3C6),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        )
        Spacer(Modifier.height(9.dp))
        SettingRow(
            title = "开发模式",
            sub = if (vm.devMode) "已开启 · 下面多了实验性选项" else "默认关闭 · 不影响日常使用",
            trailing = {
                Switch(
                    checked = vm.devMode,
                    onCheckedChange = { vm.toggleDevMode(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Tokens.InkSoft,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFE2D3C6),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
        )
        if (vm.devMode) {
            Spacer(Modifier.height(9.dp))
            SettingRow(
                title = "菜品照片上传云端",
                sub = if (vm.cloudPhotos) {
                    "开启 · 新配的照片两台手机都看得见"
                } else {
                    "关闭 · 照片只留在这台手机，对端看到插画"
                },
                trailing = {
                    Switch(
                        checked = vm.cloudPhotos,
                        onCheckedChange = { vm.toggleCloudPhotos(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Tokens.Green,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFE2D3C6),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
        }
        Spacer(Modifier.height(9.dp))
        SettingRow(
            title = "换个角色",
            sub = if (isChef) "切成吃货，看看菜单长什么样" else "切成厨神，去接单",
            trailing = { GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp) },
            onClick = {
                vm.pickRole(if (isChef) Role.FOODIE else Role.CHEF)
            }
        )
        Spacer(Modifier.height(9.dp))
        SettingRow(
            title = "退出厨房",
            sub = "回到角色选择，数据还在",
            trailing = { GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp) },
            onClick = { vm.backToRolePick() }
        )
        Spacer(Modifier.height(9.dp))
        SettingRow(
            title = "清空所有数据",
            sub = "菜品、订单、厨房码全部删除",
            tone = Tokens.Red,
            trailing = { GlyphIcon(Glyph.Trash, Tokens.Red, size = 18.dp) },
            onClick = { confirmReset = true }
        )

        Spacer(Modifier.height(24.dp))
        Text(
            "sfp餐馆 · v1.1\n一份菜，两个人，一顿饭。",
            fontSize = 11.5.sp,
            color = Tokens.InkFaint,
            lineHeight = 18.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(40.dp))
    }

    if (showServer) {
        AlertDialog(
            onDismissRequest = { showServer = false },
            title = { Text("云端服务器", color = Tokens.Ink) },
            text = {
                Column {
                    Text(
                        "两台手机要连同一个地址才能互相收单。默认已经填好，换环境时才需要改。",
                        color = Tokens.InkSoft,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    AppField(serverDraft, { serverDraft = it }, "https://…/?sharecode=…", Modifier.fillMaxWidth(), textSize = 13)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setServer(serverDraft)
                    showServer = false
                }) { Text("保存", color = Tokens.Tomato, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showServer = false }) { Text("取消", color = Tokens.InkSoft) }
            },
            containerColor = Color.White
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("清空所有数据？", color = Tokens.Ink) },
            text = { Text("菜品、订单和厨房码都会消失，无法恢复。", color = Tokens.InkSoft, fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { vm.resetAll(); confirmReset = false }) {
                    Text("清空", color = Tokens.Red, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("算了", color = Tokens.InkSoft)
                }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    sub: String,
    tone: Color = Tokens.Ink,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Tokens.RBtn))
            .background(Color.White)
            .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RBtn))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tone)
            Spacer(Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Tokens.InkFaint)
        }
        trailing()
    }
}
