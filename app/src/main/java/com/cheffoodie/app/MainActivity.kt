package com.cheffoodie.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cheffoodie.app.data.ChatNotifier
import com.cheffoodie.app.data.ChatWatchService
import com.cheffoodie.app.data.LocalStore
import com.cheffoodie.app.ui.AppRoot
import com.cheffoodie.app.ui.ChefFoodieTheme

class MainActivity : ComponentActivity() {

    /** 从通知点进来时要直接打开聊天页 */
    private var openChatRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openChatRequest = intent?.getBooleanExtra("open_chat", false) == true
        ChatNotifier.ensureChannels(this)

        setContent {
            ChefFoodieTheme {
                val vm: AppViewModel = viewModel()
                val permLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { /* 拒了也不影响用，只是收不到通知 */ }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                LaunchedEffect(openChatRequest) {
                    if (openChatRequest) {
                        openChatRequest = false
                        if (vm.kitchen.code.isNotBlank()) vm.openChat()
                    }
                }
                AppRoot(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_chat", false)) openChatRequest = true
    }

    override fun onStart() {
        super.onStart()
        ChatNotifier.appVisible = true
        ChatNotifier.clear(this)
        val store = LocalStore(this)
        if (store.chatNotify && store.lastCode.isNotBlank()) ChatWatchService.start(this)
    }

    override fun onStop() {
        ChatNotifier.appVisible = false
        super.onStop()
    }

    override fun onDestroy() {
        ChatWatchService.stop(this)
        super.onDestroy()
    }
}
