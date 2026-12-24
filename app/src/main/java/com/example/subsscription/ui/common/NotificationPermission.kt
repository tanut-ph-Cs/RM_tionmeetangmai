package com.example.subsscription.ui.common

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.subsscription.work.DailyWorker

/** คืนฟังก์ชันเปิดแจ้งเตือน: ขอสิทธิ์ก่อน ถ้าระบบไม่ให้ถามแล้ว (เคยปฏิเสธถาวร/ปิดเอง) พาไปหน้าตั้งค่าของเครื่อง */
@Composable
fun rememberEnableNotifications(onChanged: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) DailyWorker.checkNow(context) // แจ้งรายการที่ถึงกำหนดแล้วทันที
        else if (Build.VERSION.SDK_INT >= 33 && context.activity()?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false) {
            context.openNotificationSettings()
        }
        onChanged()
    }
    return { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else context.openNotificationSettings() }
}

private fun Context.openNotificationSettings() =
    startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
