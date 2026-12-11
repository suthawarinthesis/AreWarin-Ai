package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.PlanPriority
import com.example.model.StudyPlan
import com.example.model.StudyPlanItem
import com.example.ui.components.DreamyCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.MintMist

@Composable
fun StudyPlannerScreen(
    plans: List<StudyPlan>,
    isGeneratingPlan: Boolean,
    onGeneratePlan: (String) -> Unit,
    onToggleItem: (StudyPlan, String) -> Unit,
    onAutoRebalance: (StudyPlan) -> Unit,
    onSendToTimetable: (StudyPlan, StudyPlanItem) -> Unit,
    onDeletePlan: (String) -> Unit,
    onOpenTimetable: () -> Unit
) {
    var goalInput by remember { mutableStateOf("") }
    val sampleGoals = listOf(
        "ช่วยวางแผนอ่านชีววิทยาให้จบภายใน 14 วัน",
        "วางแผนเตรียมสอบ Molecular Biology และ Genetics ภายใน 7 วัน วันละ 90 นาที"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Study Planner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "วางแผนว่าจะเรียนอะไร แตกหัวข้อย่อย ประเมินเวลา และส่งลงตารางเวลาได้ทันที",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenTimetable,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ตารางเวลา", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Natural language AI planner creator
        item {
            DreamyCard {
                Text(
                    text = "สั่ง AI วางแผนการเรียนด้วยภาษาธรรมชาติ",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    placeholder = { Text("เช่น ช่วยวางแผนอ่านชีววิทยาให้จบภายใน 14 วัน") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_goal_input"),
                    shape = RoundedCornerShape(16.dp),
                    minLines = 2,
                    maxLines = 4
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (goalInput.isNotBlank()) {
                            val g = goalInput.trim()
                            goalInput = ""
                            onGeneratePlan(g)
                        }
                    },
                    enabled = !isGeneratingPlan && goalInput.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("planner_generate_button")
                ) {
                    if (isGeneratingPlan) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("AI กำลังจัดลำดับความสำคัญและแตกหัวข้อย่อย...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("สร้างแผนการเรียนอัจฉริยะ")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sampleGoals.forEach { sample ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { goalInput = sample }
                        ) {
                            Text(
                                text = "ตัวอย่าง: $sample",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "แผนการเรียนของฉัน (${plans.size})")
        }

        if (plans.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Checklist,
                    title = "ยังไม่มีแผนการเรียน",
                    subtitle = "พิมพ์เป้าหมายด้านบน เช่น อ่านชีววิทยาจบใน 14 วัน แล้วระบบจะแบ่งหัวข้อและเวลาให้อัตโนมัติ"
                )
            }
        } else {
            items(plans, key = { it.id }) { plan ->
                StudyPlanCard(
                    plan = plan,
                    onToggleItem = { itemId -> onToggleItem(plan, itemId) },
                    onAutoRebalance = { onAutoRebalance(plan) },
                    onSendToTimetable = { item -> onSendToTimetable(plan, item) },
                    onDeletePlan = { onDeletePlan(plan.id) }
                )
            }
        }
    }
}

@Composable
private fun StudyPlanCard(
    plan: StudyPlan,
    onToggleItem: (String) -> Unit,
    onAutoRebalance: () -> Unit,
    onSendToTimetable: (StudyPlanItem) -> Unit,
    onDeletePlan: () -> Unit
) {
    var expanded by remember(plan.id) { mutableStateOf(true) }

    DreamyCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${plan.subject} • ${plan.totalDays} วัน • เป้าหมาย ${plan.targetDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDeletePlan) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "ลบแผนการเรียน",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "สำเร็จ ${plan.items.count { it.done }}/${plan.items.size} หัวข้อ",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = "${plan.progressPercent}%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { plan.progressPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
                onClick = onAutoRebalance,
                label = { Text("ปรับแผนอัตโนมัติ (ทำไม่ทัน)", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { expanded = !expanded },
                label = { Text(if (expanded) "ซ่อนรายการ" else "ดูรายการ (${plan.items.size})", style = MaterialTheme.typography.labelSmall) }
            )
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                plan.items.sortedBy { it.dayNumber }.forEach { item ->
                    val priorityColor = when (item.priorityEnum()) {
                        PlanPriority.HIGH -> ChampagneGoldMist
                        PlanPriority.MEDIUM -> MintMist.copy(alpha = 0.6f)
                        PlanPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { onToggleItem(item.itemId) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "วันที่ ${item.dayNumber}: ${item.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (item.done) TextDecoration.LineThrough else null,
                                        color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.subtopics.isNotBlank()) {
                                        Text(
                                            text = item.subtopics,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(50), color = priorityColor) {
                                        Text(
                                            text = item.priorityEnum().titleTh,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(3.dp))
                                        Text("${item.estimatedMinutes} นาที", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                AssistChip(
                                    onClick = { onSendToTimetable(item) },
                                    enabled = !item.scheduledInTimetable,
                                    label = {
                                        Text(
                                            if (item.scheduledInTimetable) "อยู่ในตารางแล้ว" else "ลงตารางเวลา",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (item.scheduledInTimetable) Icons.Rounded.EventAvailable else Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
