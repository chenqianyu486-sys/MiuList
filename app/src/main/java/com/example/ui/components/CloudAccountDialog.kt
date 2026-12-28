package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.calendar.AppZone
import com.example.data.source.zju.ZjuFailureKind
import com.example.data.sync.SyncFailure
import com.example.ui.theme.AlertRedText
import com.example.ui.theme.ChipSurfaceNeutral
import com.example.ui.theme.LocalEffectiveFontScale
import com.example.ui.theme.TextMuted
import com.example.ui.theme.LimeGreenOnLight
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ZjuTermOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CloudAccountDialog(
    boundStudentId: String?,
    isRememberCredentials: Boolean,
    lastSyncTimestamp: Long?,
    lastSyncAttemptTime: Long?,
    lastSyncFailureKind: ZjuFailureKind?,
    isSyncing: Boolean,
    zjuTermOptions: List<ZjuTermOption>,
    syncFailure: SyncFailure?,
    errorMessage: String?,
    onLoadTerms: () -> Unit,
    onSyncWithCredentials: (studentId: String, password: String, option: ZjuTermOption, remember: Boolean) -> Unit,
    onQuickSync: () -> Unit,
    onClearAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(Unit) {
        onLoadTerms()
    }

    var isEditing by remember(boundStudentId) {
        mutableStateOf(boundStudentId.isNullOrBlank())
    }
    var studentIdInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var rememberCredentials by remember { mutableStateOf(true) }
    var selectedTermKey by remember { mutableStateOf("") }

    // 凭据类的失败直接把表单推到眼前：用户已经停在这个页面上了，
    // 还要自己再点一次「修改账号/学期」才能修，等于把「给出解法」与「提供入口」拆成了两步。
    LaunchedEffect(syncFailure?.kind) {
        if (syncFailure?.kind?.needsCredentials == true) isEditing = true
    }

    val selectedOption = zjuTermOptions.firstOrNull { it.key == selectedTermKey }
        ?: zjuTermOptions.firstOrNull { it.term == 0 }
        ?: zjuTermOptions.firstOrNull()

    // 同步时间是给人看的墙上时间，钉北京时区（见 AppZone）。
    val timeFormat = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).apply {
            timeZone = AppZone.TIME_ZONE
        }
    }

    GlassOverlayHost(
        onDismissRequest = onDismiss,
        // 弹层里有密码框：挂着期间整个窗口禁止截屏/录屏。
        secure = true,
        title = {
            Text(
                text = "教务账号与同步",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSyncing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                            .padding(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "正在连接浙大教务系统拉取最新课表与校历…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                syncFailure?.let { failure ->
                    SyncFailureCard(
                        failure = failure,
                        onRetry = onQuickSync,
                        onEditCredentials = { isEditing = true },
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // 导入源那条链路（文件 / ZJU 源）的老式裸红字。与同步失败卡并存，
                // 因为两者互斥触发，但不该共用一个「错误色文本」的位置。
                errorMessage?.takeIf { syncFailure == null }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // 状态卡片
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(OverlaySurfaceLight)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (boundStudentId != null) Icons.Outlined.CloudDone else Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = if (boundStudentId != null) LimeGreenOnLight else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (boundStudentId != null) "已绑定学号：$boundStudentId" else "尚未绑定教务账号",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "当前状态：优先使用本地数据，断网也能用",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )

                    lastSyncTimestamp?.let { ts ->
                        Text(
                            text = "上次成功同步：${timeFormat.format(Date(ts))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    // 失败的那次要单独占一行。
                    // 只留上面那条「上次成功」的话，刚失败过的用户看到的是一条
                    // 看上去很健康的旧时间戳，完全看不出「刚才那次没成」——
                    // 于是在他眼里同步这件事仍然是正常的。
                    val failedAt = lastSyncAttemptTime
                    if (lastSyncFailureKind != null && failedAt != null) {
                        Text(
                            text = "最近一次尝试（${timeFormat.format(Date(failedAt))}）失败：" +
                                lastSyncFailureKind.title,
                            style = MaterialTheme.typography.labelSmall,
                            // 文字档红，不是图标档的 AlertRed：这一行只有 11sp，
                            // 实测 #EF4444 压在这里只有 3.4:1，过不了 AA（详见 AlertRedText）。
                            color = AlertRedText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!isEditing && boundStudentId != null) {
                    // 已绑定展示操作
                    GlassPrimaryButton(
                        text = if (isSyncing) "同步中…" else "立即从教务网更新",
                        leadingIcon = Icons.Outlined.CloudSync,
                        enabled = !isSyncing,
                        onClick = onQuickSync,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "quick_cloud_sync_button"
                    )

                    val stackSecondaryActions = LocalEffectiveFontScale > 1.3f
                    if (stackSecondaryActions) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassTonalButton(
                                text = "修改账号/学期",
                                enabled = !isSyncing,
                                onClick = { isEditing = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                            GlassTonalButton(
                                text = "清除已存凭据",
                                destructive = true,
                                enabled = !isSyncing,
                                onClick = onClearAccount,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassTonalButton(
                                text = "修改账号/学期",
                                enabled = !isSyncing,
                                onClick = { isEditing = true },
                                modifier = Modifier.weight(1f)
                            )
                            GlassTonalButton(
                                text = "清除已存凭据",
                                destructive = true,
                                enabled = !isSyncing,
                                onClick = onClearAccount,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // 输入表单
                    GlassTextField(
                        value = studentIdInput,
                        onValueChange = { studentIdInput = it },
                        label = "学号",
                        placeholder = "输入学号",
                        singleLine = true,
                        enabled = !isSyncing,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cloud_student_id_input"
                    )

                    GlassTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = "密码",
                        placeholder = "输入密码",
                        singleLine = true,
                        enabled = !isSyncing,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cloud_password_input"
                    )

                    Text(
                        text = "选择同步学期",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(zjuTermOptions) { option ->
                            val isSelected = option == selectedOption
                            GlassChoiceChip(
                                label = option.label,
                                selected = isSelected,
                                onClick = { selectedTermKey = option.key }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rememberCredentials = !rememberCredentials }
                    ) {
                        Checkbox(
                            checked = rememberCredentials,
                            onCheckedChange = { rememberCredentials = it },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "安全记住学号密码",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "加密保存在这台手机上，不会同步到其他设备",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    GlassPrimaryButton(
                        text = if (isSyncing) "正在更新…" else "从教务网更新课表",
                        leadingIcon = Icons.Outlined.CloudDownload,
                        enabled = !isSyncing && selectedOption != null &&
                            studentIdInput.isNotBlank() && passwordInput.isNotBlank(),
                        onClick = {
                            selectedOption?.let {
                                onSyncWithCredentials(studentIdInput, passwordInput, it, rememberCredentials)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "cloud_fetch_and_cache_button"
                    )

                    if (boundStudentId != null) {
                        GlassQuietButton(
                            text = "返回绑定状态",
                            color = LimeGreenOnLight,
                            onClick = { isEditing = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        },
        confirmButton = {
            GlassQuietButton(
                text = "关闭",
                onClick = onDismiss
            )
        }
    )
}
