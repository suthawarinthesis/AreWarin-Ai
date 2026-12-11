package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DepthLevel
import com.example.model.TeachingLesson
import com.example.ui.components.AiIllustrationDialog
import com.example.ui.components.DepthLevelChipRow
import com.example.ui.components.DreamyCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RichMarkdownText
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.DreamLavenderMist
import com.example.ui.theme.MintMist
import com.example.viewmodel.IllustrationUiState

@Composable
fun TeachingStudioScreen(
    lessons: List<TeachingLesson>,
    activeLessonId: String?,
    defaultDepth: DepthLevel,
    isCreatingLesson: Boolean,
    isAnsweringSideQuestion: Boolean,
    illustrationState: IllustrationUiState,
    onCreateLesson: (String, DepthLevel) -> Unit,
    onOpenLesson: (String?) -> Unit,
    onNavigateStep: (TeachingLesson, Int) -> Unit,
    onMarkCompleted: (TeachingLesson) -> Unit,
    onAskSideQuestion: (TeachingLesson, String) -> Unit,
    onGenerateStepIllustration: (String) -> Unit,
    onDismissIllustration: () -> Unit,
    onDeleteLesson: (String) -> Unit
) {
    val activeLesson = lessons.firstOrNull { it.id == activeLessonId }

    AiIllustrationDialog(
        state = illustrationState,
        onDismiss = onDismissIllustration
    )

    if (activeLesson != null) {
        ActiveClassroomView(
            lesson = activeLesson,
            isAnswering = isAnsweringSideQuestion,
            onBackToList = { onOpenLesson(null) },
            onNavigateStep = { idx -> onNavigateStep(activeLesson, idx) },
            onMarkCompleted = { onMarkCompleted(activeLesson) },
            onAskSideQuestion = { q -> onAskSideQuestion(activeLesson, q) },
            onGenerateStepIllustration = onGenerateStepIllustration
        )
    } else {
        StudioHomeView(
            lessons = lessons,
            defaultDepth = defaultDepth,
            isCreating = isCreatingLesson,
            onCreateLesson = onCreateLesson,
            onOpenLesson = { onOpenLesson(it.id) },
            onDeleteLesson = onDeleteLesson
        )
    }
}

@Composable
private fun StudioHomeView(
    lessons: List<TeachingLesson>,
    defaultDepth: DepthLevel,
    isCreating: Boolean,
    onCreateLesson: (String, DepthLevel) -> Unit,
    onOpenLesson: (TeachingLesson) -> Unit,
    onDeleteLesson: (String) -> Unit
) {
    var topicInput by remember { mutableStateOf("") }
    var chosenDepth by remember(defaultDepth) { mutableStateOf(defaultDepth) }

    val starterTopics = listOf(
        "สอนเรื่อง DNA Replication ตั้งแต่พื้นฐานจนถึงระดับมหาวิทยาลัย",
        "สอนกลไก Cellular Respiration (Glycolysis, Krebs Cycle, ETC) ทีละขั้น",
        "สอนหลักการ Gene Expression และ Epigenetics สำหรับระดับวิจัย"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "AI Teaching Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "ห้องเรียนส่วนตัวที่ AI สอนทีละขั้น ถามแทรกได้ตลอด และบันทึกจุดที่เรียนค้างไว้",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            DreamyCard {
                Text(
                    text = "เริ่มห้องเรียนหัวข้อใหม่",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    placeholder = { Text("เช่น สอนเรื่อง DNA Replication ตั้งแต่พื้นฐานถึงมหาวิทยาลัย") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_topic_input"),
                    shape = RoundedCornerShape(16.dp),
                    minLines = 2,
                    maxLines = 4
                )
                Spacer(Modifier.height(10.dp))
                Text("เลือกระดับความลึกของบทเรียน:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                DepthLevelChipRow(selected = chosenDepth, onSelect = { chosenDepth = it })
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (topicInput.isNotBlank()) {
                            val prompt = topicInput.trim()
                            topicInput = ""
                            onCreateLesson(prompt, chosenDepth)
                        }
                    },
                    enabled = !isCreating && topicInput.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_create_lesson_button")
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("กำลังออกแบบบทเรียนทีละขั้นตอน...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("สร้างห้องเรียน AI")
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    starterTopics.forEach { sample ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { topicInput = sample }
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
            SectionHeader(title = "บทเรียนของฉัน (${lessons.size})")
        }

        if (lessons.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.School,
                    title = "ยังไม่มีบทเรียนที่บันทึกไว้",
                    subtitle = "พิมพ์หัวข้อที่อยากเรียนด้านบน แล้ว AI จะแบ่งบทเรียนให้ทีละขั้นพร้อมสรุปท้ายบท"
                )
            }
        } else {
            items(lessons, key = { it.id }) { lesson ->
                val pct = lesson.progressPercent()
                DreamyCard(onClick = { onOpenLesson(lesson) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.topic,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${lesson.subject} • ${DepthLevel.fromName(lesson.depthLevel).titleTh} • ขั้น ${lesson.currentStepIndex + 1}/${lesson.steps.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "ลบบทเรียน",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (lesson.completed) "เรียนครบแล้ว (100%)" else "ความคืบหน้า $pct% — แตะเพื่อเรียนต่อ",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lesson.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveClassroomView(
    lesson: TeachingLesson,
    isAnswering: Boolean,
    onBackToList: () -> Unit,
    onNavigateStep: (Int) -> Unit,
    onMarkCompleted: () -> Unit,
    onAskSideQuestion: (String) -> Unit,
    onGenerateStepIllustration: (String) -> Unit
) {
    val currentIdx = lesson.currentStepIndex.coerceIn(0, (lesson.steps.lastIndex).coerceAtLeast(0))
    val step = lesson.steps.getOrNull(currentIdx)
    val stepQuestions = lesson.sideQuestions.filter { it.stepIndex == currentIdx }
    var sideQuestionInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBackToList) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "กลับไปรายการบทเรียน")
                    Spacer(Modifier.width(4.dp))
                    Text("บทเรียนทั้งหมด")
                }
            }
            Text(
                text = lesson.topic,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "ขั้นตอนที่ ${currentIdx + 1} จาก ${lesson.steps.size} • ${DepthLevel.fromName(lesson.depthLevel).titleTh}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (currentIdx + 1).toFloat() / lesson.steps.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )
        }

        if (step != null) {
            item {
                DreamyCard {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    RichMarkdownText(
                        markdown = step.explanation,
                        baseStyle = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { onGenerateStepIllustration("${lesson.topic}: ${step.title}") },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("สร้างภาพประกอบ AI สำหรับขั้นตอนนี้")
                    }
                }
            }

            if (step.analogy.isNotBlank()) {
                item {
                    DreamyCard(containerColor = MintMist.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("ตัวอย่างและการเปรียบเทียบ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        RichMarkdownText(markdown = step.analogy, baseStyle = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (step.checkQuestion.isNotBlank()) {
                item {
                    DreamyCard(containerColor = ChampagneGoldMist.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("คำถามชวนคิดเพื่อทบทวนความเข้าใจ", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Spacer(Modifier.height(6.dp))
                        RichMarkdownText(markdown = step.checkQuestion, baseStyle = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Interrupting mid-lesson Q&A panel
            item {
                DreamyCard(containerColor = DreamLavenderMist.copy(alpha = 0.45f)) {
                    Text(
                        text = "ถามแทรกระหว่างบทเรียน (ไม่หลุดจากขั้นปัจจุบัน)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sideQuestionInput,
                            onValueChange = { sideQuestionInput = it },
                            placeholder = { Text("สงสัยตรงไหนในขั้นนี้ พิมพ์ถามอาจารย์ AI ได้เลย...") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_side_question_input"),
                            shape = RoundedCornerShape(14.dp),
                            maxLines = 3
                        )
                        FilledIconButton(
                            onClick = {
                                if (sideQuestionInput.isNotBlank()) {
                                    val q = sideQuestionInput.trim()
                                    sideQuestionInput = ""
                                    onAskSideQuestion(q)
                                }
                            },
                            enabled = !isAnswering && sideQuestionInput.isNotBlank()
                        ) {
                            if (isAnswering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ถามแทรก")
                            }
                        }
                    }

                    if (stepQuestions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stepQuestions.forEach { qa ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "คำถาม: ${qa.question}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        RichMarkdownText(
                                            markdown = qa.answer,
                                            baseStyle = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Navigation Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigateStep(currentIdx - 1) },
                        enabled = currentIdx > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ขั้นก่อนหน้า")
                    }
                    if (currentIdx < lesson.steps.lastIndex) {
                        Button(
                            onClick = { onNavigateStep(currentIdx + 1) },
                            modifier = Modifier.weight(1f).testTag("studio_next_step_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("ขั้นตอนถัดไป")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = onMarkCompleted,
                            modifier = Modifier.weight(1f).testTag("studio_complete_lesson_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (lesson.completed) "เรียนจบแล้ว" else "สรุปและจบบทเรียน")
                        }
                    }
                }
            }

            // Summary visible on final step or after completion
            if ((currentIdx == lesson.steps.lastIndex || lesson.completed) && lesson.summary.isNotBlank()) {
                item {
                    DreamyCard(containerColor = MintMist.copy(alpha = 0.65f)) {
                        Text(
                            text = "สรุปองค์ความรู้ท้ายบทเรียน",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        RichMarkdownText(markdown = lesson.summary, baseStyle = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
