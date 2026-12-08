package com.cheffoodie.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel

/**
 * 进厨房的口令闸门。厨房码只是房间号，公开也没关系；
 * 口令才是钥匙，进不来就看不到菜单和聊天。
 */
@Composable
fun UnlockSheet(vm: AppViewModel) {
    var input by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    // 返回键 / 点空白：放弃这间房回角色选择。必须连本地房间一起清掉，
    // 否则 needsUnlock 仍成立，闸门会立刻再弹出来，人就退不出去了
    BottomPanel(onDismiss = { vm.abandonLockedKitchen() }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("这间厨房上了锁", style = MaterialTheme.typography.headlineSmall, color = Tokens.Ink)
            Spacer(Modifier.height(6.dp))
            Text(
                "厨房 ${vm.kitchen.code} 需要口令才能进。问一下对方那句话怎么说的。",
                style = MaterialTheme.typography.bodySmall,
                color = Tokens.InkFaint
            )
            Spacer(Modifier.height(18.dp))

            AppField(
                value = input,
                onValueChange = { input = it; err = "" },
                placeholder = "输入口令（区分大小写和符号）",
                textSize = 16
            )

            if (err.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(err, color = Tokens.Red, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = if (busy) "正在验证…" else "进去",
                enabled = input.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                busy = true
                vm.unlockKitchen(input) { ok, msg ->
                    busy = false
                    if (ok) {
                        // 解锁成功后把用户送回原来的位置
                        vm.enterRemembered()
                    } else {
                        err = msg.ifBlank { "口令不对" }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
