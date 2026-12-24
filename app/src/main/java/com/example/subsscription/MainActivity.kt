package com.example.subsscription

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subsscription.ui.AppViewModel
import com.example.subsscription.ui.AppViewModelFactory
import com.example.subsscription.ui.navigation.AppNav
import com.example.subsscription.ui.theme.SubsscriptionTheme
import com.example.subsscription.work.DailyWorker

class MainActivity : ComponentActivity() {

    private var sharedText by mutableStateOf<String?>(null)
    private var openServiceId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModelFactory)
            val theme by vm.theme.collectAsStateWithLifecycle()
            SubsscriptionTheme(theme) {
                AppNav(
                    vm = vm,
                    sharedText = sharedText,
                    onSharedConsumed = { sharedText = null },
                    openServiceId = openServiceId,
                    onOpenConsumed = { openServiceId = null },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        DailyWorker.checkNow(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** รับเฉพาะข้อความที่ผู้ใช้แชร์เข้ามาเอง ไม่อ่าน SMS/อีเมลโดยตรง (ข้อ 3) */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(10_000)
        }
        intent.getLongExtra(EXTRA_SERVICE_ID, -1L).takeIf { it > 0 }?.let { openServiceId = it }
    }

    companion object {
        const val EXTRA_SERVICE_ID = "service_id"
    }
}
