package com.example.subsscription.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.subsscription.R
import com.example.subsscription.data.UserCard
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.domain.Nickname
import com.example.subsscription.ui.components.GhostButton
import com.example.subsscription.ui.components.TextLink
import com.example.subsscription.ui.components.TinyLabel
import com.example.subsscription.ui.components.UserAvatar
import com.example.subsscription.ui.components.WsTextField
import com.example.subsscription.ui.theme.Ws

/** แก้ชื่อเล่นและรูป — รูปมีผลทันทีที่เลือก ชื่อมีผลเมื่อกดบันทึก */
@Composable
internal fun ProfileEditDialog(card: UserCard, participant: ParticipantEntity?, vm: ProfileViewModel, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(card.nickname) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setPhoto(uri) { ok -> failed = !ok }
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Ws.colors.surface,
        title = { Text(stringResource(R.string.prof_edit)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                UserAvatar(card, participant, 96.dp)
                GhostButton(stringResource(R.string.prof_pick_photo), {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
                if (card.photo != null) TextLink(stringResource(R.string.prof_remove_photo), { vm.removePhoto() }, color = Ws.colors.bad)
                if (failed) Text(stringResource(R.string.prof_photo_failed), color = Ws.colors.bad, style = MaterialTheme.typography.bodySmall)
                WsTextField(name, { name = it.take(Nickname.MAX) }, stringResource(R.string.prof_nickname))
                TinyLabel(stringResource(R.string.prof_edit_note))
            }
        },
        confirmButton = { TextButton(onClick = { vm.setNickname(name); onClose() }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}
