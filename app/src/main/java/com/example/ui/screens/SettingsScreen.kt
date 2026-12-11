package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.ProviderStatus
import com.example.core.FeatureAccessPolicy
import com.example.model.AnswerMode
import com.example.model.DepthLevel
import com.example.model.UserProfile
import com.example.ui.components.AnswerModeChipRow
import com.example.ui.components.DepthLevelChipRow
import com.example.ui.components.DreamyCard
import com.example.ui.components.PrivacyTempImageNotice
import com.example.ui.components.ProviderStatusBadge
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.ScientificMonoFontFamily

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    providerStatus: ProviderStatus,
    exportedJson: String?,
    onUpdatePreferences: (
        firstName: String?,
        lastName: String?,
        nickname: String?,
        depth: DepthLevel?,
        answerMode: AnswerMode?,
        memoryEnabled: Boolean?
    ) -> Unit,
    onExportData: () -> Unit,
    onClearExport: () -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var firstNameInput by remember(profile?.firstName) { mutableStateOf(profile?.firstName.orEmpty()) }
    var lastNameInput by remember(profile?.lastName) { mutableStateOf(profile?.lastName.orEmpty()) }
    var nicknameInput by remember(profile?.nickname) { mutableStateOf(profile?.nickname.orEmpty()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tierConfig = FeatureAccessPolicy.configFor(profile?.tierEnum() ?: com.example.model.ServiceTier.FREE)

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("ส่งออกข้อมูลส่วนบุคคล (JSON)") },
            text = {
                Column(
                    modifier = Modifier
                        .height(280.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = exportedJson,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScientificMonoFontFamily)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(exportedJson))
                    onClearExport()
                }) {
                    Text("คัดลอก JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearExport) { Text("ปิด") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("ยืนยันการลบข้อมูลบัญชีทั้งหมด") },
            text = {
                Text("ประวัติการสนทนา ความจำ AI บทเรียน แผนการเรียน และตารางเวลาทั้งหมดจะถูกลบออกจากคลาวด์อย่างถาวรและไม่สามารถกู้คืนได้")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("ลบข้อมูลทั้งหมด")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("ยกเลิก") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings & Privacy",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "ตั้งค่าโปรไฟล์ ระดับการเรียนรู้ โควตาบริการ และความเป็นส่วนตัวของข้อมูลนักเรียน",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Profile & Learning Preferences
        item {
            DreamyCard {
                Text("โปรไฟล์และค่าเริ่มต้นการเรียนรู้", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = firstNameInput,
                    onValueChange = { firstNameInput = it },
                    label = { Text("ชื่อจริง") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastNameInput,
                    onValueChange = { lastNameInput = it },
                    label = { Text("นามสกุล") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { nicknameInput = it },
                    label = { Text("ชื่อเล่น (ให้ AI เรียกชื่อนี้)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!profile?.email.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "บัญชี Google: ${profile?.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                val nameChanged = firstNameInput.trim() != profile?.firstName.orEmpty() ||
                    lastNameInput.trim() != profile?.lastName.orEmpty() ||
                    nicknameInput.trim() != profile?.nickname.orEmpty()
                Button(
                    onClick = {
                        onUpdatePreferences(
                            firstNameInput.trim(),
                            lastNameInput.trim(),
                            nicknameInput.trim(),
                            null,
                            null,
                            null
                        )
                    },
                    enabled = firstNameInput.isNotBlank() && lastNameInput.isNotBlank() && nicknameInput.isNotBlank() && nameChanged,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("บันทึกข้อมูลชื่อ")
                }

                Spacer(Modifier.height(14.dp))
                Text("ระดับความลึกเริ่มต้น (5 ระดับ)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                DepthLevelChipRow(
                    selected = profile?.depthEnum() ?: DepthLevel.UNIVERSITY,
                    onSelect = { onUpdatePreferences(null, null, null, it, null, null) }
                )

                Spacer(Modifier.height(12.dp))
                Text("โหมดคำตอบเริ่มต้น", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                AnswerModeChipRow(
                    selected = profile?.answerModeEnum() ?: AnswerMode.STEP_BY_STEP,
                    onSelect = { onUpdatePreferences(null, null, null, null, it, null) }
                )
            }
        }

        // 2. Service Model (Hybrid Free / Premium) & Live Usage Quota
        item {
            DreamyCard(containerColor = ChampagneGoldMist.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(tierConfig.titleTh, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    ProviderStatusBadge(status = providerStatus)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "AI Router: ${providerStatus.providerName} (${providerStatus.activeModel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                QuotaBar(
                    label = "ข้อความ AI วันนี้",
                    used = profile?.aiCallsToday ?: 0,
                    limit = tierConfig.dailyAiMessages
                )
                Spacer(Modifier.height(8.dp))
                QuotaBar(
                    label = "วิเคราะห์ภาพ (Vision AI)",
                    used = profile?.visionCallsToday ?: 0,
                    limit = tierConfig.dailyVisionAnalyses
                )
                Spacer(Modifier.height(8.dp))
                QuotaBar(
                    label = "แผนภาพ & ภาพประกอบ (Visual Engine)",
                    used = profile?.visualCallsToday ?: 0,
                    limit = tierConfig.dailyVisualDiagrams
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = FeatureAccessPolicy.premiumConfig.titleTh,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = FeatureAccessPolicy.premiumConfig.subtitleTh,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        FeatureAccessPolicy.premiumConfig.highlightsTh.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // 3. Privacy & Data Controls
        item {
            DreamyCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("ความเป็นส่วนตัวและความปลอดภัยข้อมูล", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                PrivacyTempImageNotice()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ระบบความจำการเรียนรู้ (Learning Memory)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "เปิดเพื่อให้ AI จดจำจุดอ่อนและหัวข้อที่เรียนแล้ว",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = profile?.memoryEnabled ?: true,
                        onCheckedChange = { onUpdatePreferences(null, null, null, null, null, it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportData,
                        modifier = Modifier.weight(1f).testTag("settings_export_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ส่งออกข้อมูล")
                    }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.weight(1f).testTag("settings_delete_data_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ลบข้อมูลทั้งหมด")
                    }
                }
            }
        }

        // 4. Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_sign_out_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("ออกจากระบบบัญชี Google")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun QuotaBar(label: String, used: Int, limit: Int) {
    val ratio = (used.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$used / $limit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
