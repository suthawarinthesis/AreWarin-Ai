package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Conversation
import com.example.model.LearningMemory
import com.example.model.MemoryLayer
import com.example.ui.components.DreamyCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RichMarkdownText
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChampagneGoldMist
import com.example.ui.theme.DreamLavenderMist
import com.example.ui.theme.MintMist

@Composable
fun MemoryScreen(
    memories: List<LearningMemory>,
    conversations: List<Conversation>,
    memoryEnabled: Boolean,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemory: (MemoryLayer, String, String, String, Boolean) -> Unit,
    onUpdateMemory: (String, MemoryLayer, String, String, String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onOpenConversation: (Conversation) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedLayer by remember { mutableStateOf<MemoryLayer?>(null) }
    var onlyNeedsReview by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<LearningMemory?>(null) }

    val q = searchQuery.trim().lowercase()
    val filteredMemories = memories.filter { mem ->
        val layerOk = selectedLayer == null || mem.layerEnum() == selectedLayer
        val reviewOk = !onlyNeedsReview || mem.needsReview
        val queryOk = q.isEmpty() ||
            mem.title.lowercase().contains(q) ||
            mem.content.lowercase().contains(q) ||
            mem.category.lowercase().contains(q)
        layerOk && reviewOk && queryOk
    }

    val matchedConversations = if (q.isEmpty()) emptyList() else conversations.filter { conv ->
        conv.title.lowercase().contains(q) || conv.lastMessagePreview.lowercase().contains(q)
    }

    if (showEditor) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = {
                showEditor = false
                editingMemory = null
            },
            onSave = { layer, cat, title, content, needsReview ->
                val editing = editingMemory
                if (editing == null) {
                    onAddMemory(layer, cat, title, content, needsReview)
                } else {
                    onUpdateMemory(editing.id, layer, cat, title, content, needsReview)
                }
                showEditor = false
                editingMemory = null
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMemory = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("memory_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "เพิ่มความจำการเรียนรู้")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "My Learning Memory",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "AI คัดกรองเฉพาะข้อมูลที่มีประโยชน์ต่อการเรียนรู้ ครบ 4 ชั้นความจำ (แก้ไขหรือปิดได้ตลอดเวลา)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Global Memory Toggle + 4-Layer Overview
            item {
                DreamyCard(containerColor = DreamLavenderMist.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "เปิดใช้งานระบบความจำ AI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (memoryEnabled) "Short-term + 3 ชั้นความจำถาวรกำลังทำงาน"
                                else "ปิดอยู่ — AI จะไม่บันทึกหรือดึงความจำเก่ามาใช้",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = memoryEnabled,
                            onCheckedChange = onToggleMemoryEnabled,
                            modifier = Modifier.testTag("memory_global_toggle")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LayerCountBadge(
                            label = "Long-term",
                            count = memories.count { it.layerEnum() == MemoryLayer.LONG_TERM },
                            modifier = Modifier.weight(1f)
                        )
                        LayerCountBadge(
                            label = "Learning",
                            count = memories.count { it.layerEnum() == MemoryLayer.LEARNING },
                            modifier = Modifier.weight(1f)
                        )
                        LayerCountBadge(
                            label = "Knowledge",
                            count = memories.count { it.layerEnum() == MemoryLayer.KNOWLEDGE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Search bar (searches memories + past conversations)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ค้นหาความจำ หัวข้อ หรือบทสนทนาเก่า...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_search_input")
                )
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedLayer == null && !onlyNeedsReview,
                        onClick = {
                            selectedLayer = null
                            onlyNeedsReview = false
                        },
                        label = { Text("ทั้งหมด (${memories.size})") }
                    )
                    FilterChip(
                        selected = onlyNeedsReview,
                        onClick = { onlyNeedsReview = !onlyNeedsReview },
                        label = { Text("จุดที่ควรทบทวน") }
                    )
                    MemoryLayer.entries.forEach { layer ->
                        FilterChip(
                            selected = selectedLayer == layer,
                            onClick = { selectedLayer = if (selectedLayer == layer) null else layer },
                            label = { Text(layer.titleTh) }
                        )
                    }
                }
            }

            // Matched past conversations when searching
            if (matchedConversations.isNotEmpty()) {
                item {
                    SectionHeader(title = "บทสนทนาเก่าที่ตรงคำค้น (${matchedConversations.size})")
                }
                items(matchedConversations, key = { "conv_${it.id}" }) { conv ->
                    DreamyCard(
                        onClick = { onOpenConversation(conv) },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(conv.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    conv.lastMessagePreview.replace("**", "").replace("### ", ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (filteredMemories.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Psychology,
                        title = "ยังไม่มีรายการความจำในหมวดนี้",
                        subtitle = "เมื่อสนทนากับ AI ระบบจะคัดกรองสรุปความรู้และจุดที่ควรทบทวนให้โดยอัตโนมัติ หรือกด + เพื่อเพิ่มเอง"
                    )
                }
            } else {
                items(filteredMemories, key = { it.id }) { mem ->
                    val layerBg = when (mem.layerEnum()) {
                        MemoryLayer.LONG_TERM -> ChampagneGoldMist
                        MemoryLayer.LEARNING -> MintMist
                        MemoryLayer.KNOWLEDGE -> DreamLavenderMist
                    }
                    DreamyCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(50), color = layerBg) {
                                    Text(
                                        text = mem.layerEnum().titleTh,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = mem.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingMemory = mem
                                        showEditor = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "แก้ไขความจำ", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(mem.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "ลบความจำ",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = mem.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        RichMarkdownText(
                            markdown = mem.content,
                            baseStyle = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (mem.needsReview) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "จุดที่ยังไม่เข้าใจชัดเจน — AI จะช่วยเน้นทบทวนในครั้งถัดไป",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerCountBadge(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "$count", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: LearningMemory?,
    onDismiss: () -> Unit,
    onSave: (MemoryLayer, String, String, String, Boolean) -> Unit
) {
    var layer by remember { mutableStateOf(initial?.layerEnum() ?: MemoryLayer.LEARNING) }
    var category by remember { mutableStateOf(initial?.category ?: "Biology") }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var needsReview by remember { mutableStateOf(initial?.needsReview ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "เพิ่มความจำการเรียนรู้" else "แก้ไขความจำ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryLayer.entries.forEach { item ->
                        FilterChip(
                            selected = layer == item,
                            onClick = { layer = item },
                            label = { Text(item.titleTh, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("หมวดวิชา (เช่น Molecular Biology)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("หัวข้อความจำ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("รายละเอียดที่อยากให้ AI จดจำ") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ทำเครื่องหมายเป็นจุดที่ควรทบทวน", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = needsReview, onCheckedChange = { needsReview = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onSave(layer, category, title, content, needsReview)
                    }
                },
                enabled = title.isNotBlank() && content.isNotBlank()
            ) {
                Text("บันทึก")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ยกเลิก") }
        }
    )
}
