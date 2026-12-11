package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ScheduleCategory
import com.example.model.ScheduleItem
import com.example.ui.components.DreamyCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.DreamLavenderMist
import com.example.ui.theme.MintMist
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TimetableViewMode(val labelTh: String) {
    DAY("รายวัน"),
    WEEK("รายสัปดาห์"),
    MONTH("รายเดือน")
}

@Composable
fun TimetableScreen(
    schedules: List<ScheduleItem>,
    onSaveSchedule: (
        editingId: String?,
        title: String,
        category: ScheduleCategory,
        dateIso: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        notes: String,
        reminderEnabled: Boolean,
        linkedPlanId: String,
        linkedPlanItemId: String
    ) -> Unit,
    onToggleReminder: (ScheduleItem) -> Unit,
    onDeleteSchedule: (String) -> Unit
) {
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayMonthPrefix = todayIso.take(7)

    var viewMode by remember { mutableStateOf(TimetableViewMode.WEEK) }
    var filterCategory by remember { mutableStateOf<ScheduleCategory?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ScheduleItem?>(null) }

    val filtered = schedules.filter { item ->
        val catOk = filterCategory == null || item.categoryEnum() == filterCategory
        val viewOk = when (viewMode) {
            TimetableViewMode.DAY -> item.dateIso == todayIso
            TimetableViewMode.WEEK -> true
            TimetableViewMode.MONTH -> item.dateIso.startsWith(todayMonthPrefix) || item.dateIso >= todayIso
        }
        catOk && viewOk
    }

    if (showEditor) {
        ScheduleEditorDialog(
            initial = editingItem,
            defaultDateIso = todayIso,
            onDismiss = {
                showEditor = false
                editingItem = null
            },
            onConfirm = { title, cat, dateIso, dow, start, end, notes, reminder ->
                onSaveSchedule(
                    editingItem?.id,
                    title,
                    cat,
                    dateIso,
                    dow,
                    start,
                    end,
                    notes,
                    reminder,
                    editingItem?.linkedPlanId.orEmpty(),
                    editingItem?.linkedPlanItemId.orEmpty()
                )
                showEditor = false
                editingItem = null
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("timetable_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "เพิ่มตารางเวลา")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Smart Timetable",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "กำหนดว่าจะเรียนเมื่อไร ทั้งตารางเรียน อ่านหนังสือ กิจกรรม วันสอบ และกำหนดส่งงาน",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Day / Week / Month Switcher
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimetableViewMode.entries.forEach { mode ->
                        FilterChip(
                            selected = viewMode == mode,
                            onClick = { viewMode = mode },
                            label = { Text(mode.labelTh) },
                            modifier = Modifier.testTag("timetable_view_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Category Filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterCategory == null,
                        onClick = { filterCategory = null },
                        label = { Text("ทั้งหมด") }
                    )
                    ScheduleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = filterCategory == cat,
                            onClick = { filterCategory = if (filterCategory == cat) null else cat },
                            label = { Text(cat.titleTh) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "ยังไม่มีรายการในมุมมอง${viewMode.labelTh}",
                        subtitle = "กดปุ่ม + เพื่อเพิ่มตารางเรียน/วันสอบ หรือส่งหัวข้อมาจาก Smart Study Planner"
                    )
                }
            } else {
                val grouped = when (viewMode) {
                    TimetableViewMode.WEEK -> filtered.groupBy { dayOfWeekLabel(it.dayOfWeek) + " (${it.dateIso})" }
                    TimetableViewMode.MONTH -> filtered.groupBy { it.dateIso }
                    TimetableViewMode.DAY -> mapOf("วันนี้ ($todayIso)" to filtered)
                }
                grouped.forEach { (header, dayItems) ->
                    item {
                        Text(
                            text = header,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(dayItems, key = { it.id }) { sched ->
                        val badgeColor = when (sched.categoryEnum()) {
                            ScheduleCategory.CLASS -> DreamLavenderMist
                            ScheduleCategory.STUDY -> MintMist
                            ScheduleCategory.EXAM, ScheduleCategory.DEADLINE -> ChampagneGoldMist
                            ScheduleCategory.ACTIVITY -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        DreamyCard(contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(shape = RoundedCornerShape(50), color = badgeColor) {
                                            Text(
                                                text = sched.categoryEnum().titleTh,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "${sched.startTime} – ${sched.endTime}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = sched.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (sched.notes.isNotBlank()) {
                                        Text(
                                            text = sched.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (sched.linkedPlanId.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Link,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "เชื่อมโยงกับ Study Planner",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    IconButton(onClick = { onToggleReminder(sched) }) {
                                        Icon(
                                            imageVector = if (sched.reminderEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                            contentDescription = "สลับการแจ้งเตือน",
                                            tint = if (sched.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            editingItem = sched
                                            showEditor = true
                                        }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "แก้ไขตาราง", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteSchedule(sched.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "ลบตาราง",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleItem?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onConfirm: (String, ScheduleCategory, String, Int, String, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: ScheduleCategory.STUDY) }
    var dateIso by remember { mutableStateOf(initial?.dateIso?.ifBlank { defaultDateIso } ?: defaultDateIso) }
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: currentIsoDayOfWeek()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "19:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "20:00") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var reminder by remember { mutableStateOf(initial?.reminderEnabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "เพิ่มตารางเวลาใหม่" else "แก้ไขตารางเวลา") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ชื่อวิชา / กิจกรรม / วันสอบ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.titleTh, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("วันที่ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("เริ่ม (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("สิ้นสุด (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("รายละเอียดเพิ่มเติม") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("เปิดการแจ้งเตือนกิจกรรม", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, category, dateIso, dayOfWeek, startTime, endTime, notes, reminder)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}

private fun dayOfWeekLabel(dow: Int): String = when (dow) {
    1 -> "วันจันทร์"
    2 -> "วันอังคาร"
    3 -> "วันพุธ"
    4 -> "วันพฤหัสบดี"
    5 -> "วันศุกร์"
    6 -> "วันเสาร์"
    else -> "วันอาทิตย์"
}

private fun currentIsoDayOfWeek(): Int {
    val d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return if (d == Calendar.SUNDAY) 7 else d - 1
}
