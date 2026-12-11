package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ProviderStatus
import com.example.model.ChatModule
import com.example.model.Conversation
import com.example.model.LearningMemory
import com.example.model.ScheduleItem
import com.example.model.StudyPlan
import com.example.model.TeachingLesson
import com.example.model.UserProfile
import com.example.ui.components.DreamyCard
import com.example.ui.components.ProviderStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.DreamLavenderMist
import com.example.ui.theme.MintMist

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    providerStatus: ProviderStatus,
    conversations: List<Conversation>,
    lessons: List<TeachingLesson>,
    studyPlans: List<StudyPlan>,
    schedules: List<ScheduleItem>,
    memories: List<LearningMemory>,
    onQuickAsk: (String, ChatModule) -> Unit,
    onOpenBiology: () -> Unit,
    onOpenResearch: () -> Unit,
    onResumeLesson: (TeachingLesson) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenConversation: (Conversation) -> Unit
) {
    var quickPrompt by remember { mutableStateOf("") }

    val avgPlanProgress = if (studyPlans.isEmpty()) 0 else studyPlans.map { it.progressPercent }.average().toInt()
    val completedLessonsCount = lessons.count { it.completed }
    val latestLesson = lessons.firstOrNull { !it.completed } ?: lessons.firstOrNull()
    val upcomingSchedules = schedules.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting Header
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "สวัสดี, คุณ${profile?.preferredCallName() ?: "ผู้เรียน"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ProviderStatusBadge(status = providerStatus)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.greeting_prompt),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                profile?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ระดับปัจจุบัน: ${it.depthEnum().titleTh} (${it.depthEnum().titleEn}) • ความจำ AI ${if (it.memoryEnabled) "เปิดอยู่" else "ปิดอยู่"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Quick Ask AI Bar
        item {
            DreamyCard(contentPadding = PaddingValues(14.dp)) {
                OutlinedTextField(
                    value = quickPrompt,
                    onValueChange = { quickPrompt = it },
                    placeholder = {
                        Text(
                            "ถาม AI หรือสั่งอธิบายหัวข้อ เช่น กลไก DNA Replication...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_quick_ask_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    trailingIcon = {
                        FilledIconButton(
                            onClick = {
                                if (quickPrompt.isNotBlank()) {
                                    val q = quickPrompt.trim()
                                    quickPrompt = ""
                                    onQuickAsk(q, ChatModule.ASSISTANT)
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("dashboard_quick_ask_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "ส่งคำถามถึง AI",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionPill(
                        label = "ถาม Biology AI",
                        icon = Icons.Rounded.Biotech,
                        container = MintMist,
                        onClick = {
                            if (quickPrompt.isNotBlank()) {
                                val q = quickPrompt.trim()
                                quickPrompt = ""
                                onQuickAsk(q, ChatModule.BIOLOGY)
                            } else onOpenBiology()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionPill(
                        label = "ผู้ช่วยงานวิจัย",
                        icon = Icons.Rounded.Science,
                        container = DreamLavenderMist,
                        onClick = {
                            if (quickPrompt.isNotBlank()) {
                                val q = quickPrompt.trim()
                                quickPrompt = ""
                                onQuickAsk(q, ChatModule.RESEARCH)
                            } else onOpenResearch()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Bento Row 1: Learning Progress & My Memory
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DreamyCard(
                    modifier = Modifier.weight(1f),
                    containerColor = MintMist.copy(alpha = 0.55f),
                    onClick = onOpenPlanner,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "$avgPlanProgress%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ความคืบหน้าแผนเรียน",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { avgPlanProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                DreamyCard(
                    modifier = Modifier.weight(1f),
                    containerColor = DreamLavenderMist.copy(alpha = 0.65f),
                    onClick = onOpenMemory,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${memories.size}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "ความจำ AI ที่คัดกรอง",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "บทเรียนจบแล้ว $completedLessonsCount บท",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Featured Biology Intelligence Shortcut Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenBiology)
                    .testTag("dashboard_bio_shortcut"),
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bio_banner_1796911181456),
                        contentDescription = "Biology Intelligence",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE81E5643),
                                        Color(0xB81E5643),
                                        Color(0x337A68C8)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "จุดเด่นหลัก • 14 สาขาชีววิทยา",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Biology Intelligence",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "กลไกระดับโมเลกุล • แผนภาพอินเทอร์แอกทีฟ • วิเคราะห์งานวิจัย",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // 5. Continue Learning (AI Teaching Studio)
        item {
            SectionHeader(
                title = "เรียนต่อจากจุดเดิม (Continue Learning)",
                trailing = {
                    TextButton(onClick = onOpenStudio) {
                        Text("ห้องเรียน AI")
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (latestLesson != null) {
                DreamyCard(
                    onClick = { onResumeLesson(latestLesson) },
                    containerColor = ChampagneGoldMist.copy(alpha = 0.5f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = latestLesson.topic,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ขั้นตอนที่ ${latestLesson.currentStepIndex + 1} / ${latestLesson.steps.size.coerceAtLeast(1)} • ${latestLesson.progressPercent()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "เรียนต่อ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                DreamyCard(onClick = onOpenStudio) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "เปิดห้องเรียน AI Teaching Studio",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "ลองสั่ง \"สอนเรื่อง DNA Replication ตั้งแต่พื้นฐานถึงมหาวิทยาลัย\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 6. Bento Row 2: Study Planner & Upcoming Schedule
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DreamyCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPlanner,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "Study Planner",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val firstPlan = studyPlans.firstOrNull()
                    if (firstPlan != null) {
                        Text(
                            text = firstPlan.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${firstPlan.items.count { it.done }}/${firstPlan.items.size} หัวข้อ (${firstPlan.progressPercent}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "สร้างแผนอ่านหนังสือด้วย AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                DreamyCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTimetable,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ตารางถัดไป",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val nextSched = upcomingSchedules.firstOrNull()
                    if (nextSched != null) {
                        Text(
                            text = nextSched.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${nextSched.dateIso} • ${nextSched.startTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "ยังไม่มีตารางเวลา กดเพื่อเพิ่ม",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 7. Recent Conversations
        item {
            SectionHeader(
                title = "บทสนทนาล่าสุด (Recent Conversations)",
                subtitle = if (conversations.isEmpty()) "เริ่มถาม AI เพื่อสร้างคลังความรู้ของคุณ" else null
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (conversations.isEmpty()) {
                DreamyCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ยังไม่มีประวัติการสนทนา พิมพ์คำถามด้านบนได้เลยครับ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    conversations.take(4).forEach { conv ->
                        DreamyCard(
                            onClick = { onOpenConversation(conv) },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = conv.lastMessagePreview.replace("**", "").replace("### ", ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = conv.moduleEnum().titleTh,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
