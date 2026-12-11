package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.ProviderStatus
import com.example.model.AnswerMode
import com.example.model.BiologyDomain
import com.example.model.ChatMessage
import com.example.model.ChatModule
import com.example.model.Conversation
import com.example.model.DepthLevel
import com.example.ui.components.AiIllustrationDialog
import com.example.ui.components.AnswerModeChipRow
import com.example.ui.components.DepthLevelChipRow
import com.example.ui.components.DreamyCard
import com.example.ui.components.InlineScientificIllustrationCard
import com.example.ui.components.PrivacyTempImageNotice
import com.example.ui.components.ProviderStatusBadge
import com.example.ui.components.ResearchCitationsCard
import com.example.ui.components.RichMarkdownText
import com.example.ui.components.VisualLearningEngineCard
import com.example.viewmodel.IllustrationUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatWorkspaceScreen(
    selectedModule: ChatModule,
    selectedBioDomain: BiologyDomain,
    selectedDepth: DepthLevel,
    selectedAnswerMode: AnswerMode,
    citeResearchEnabled: Boolean,
    providerStatus: ProviderStatus,
    conversations: List<Conversation>,
    activeConversationId: String?,
    messages: List<ChatMessage>,
    streamingReply: String?,
    streamingStatusText: String?,
    isSending: Boolean,
    generatingVisualForMsgId: String?,
    fetchingCitationsForMsgId: String?,
    inlineIllustrations: Map<String, Bitmap>,
    generatingIllustrationForMsgId: String?,
    illustrationErrorsByMsgId: Map<String, String>,
    sessionAttachedImages: Map<String, Uri>,
    illustrationState: IllustrationUiState,
    onSelectModule: (ChatModule) -> Unit,
    onSelectBioDomain: (BiologyDomain) -> Unit,
    onSelectDepth: (DepthLevel) -> Unit,
    onSelectAnswerMode: (AnswerMode) -> Unit,
    onToggleCiteResearch: (Boolean) -> Unit,
    onStartNewChat: () -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSendMessage: (String, Uri?) -> Unit,
    onGenerateVisual: (ChatMessage) -> Unit,
    onFetchCitations: (ChatMessage) -> Unit,
    onGenerateInlineIllustration: (ChatMessage) -> Unit,
    onExpandIllustration: (String, Bitmap) -> Unit,
    onDismissIllustration: () -> Unit
) {
    val listState = rememberLazyListState()
    var draftText by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var showControls by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = uri
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (streamingReply != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    AiIllustrationDialog(
        state = illustrationState,
        onDismiss = onDismissIllustration
    )

    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ประวัติการสนทนา", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        onStartNewChat()
                        showHistorySheet = false
                    }) {
                        Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("สนทนาใหม่")
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (conversations.isEmpty()) {
                    Text(
                        "ยังไม่มีประวัติการสนทนา",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.height(340.dp)
                    ) {
                        items(conversations, key = { it.id }) { conv ->
                            val isCurrent = conv.id == activeConversationId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onOpenConversation(conv)
                                        showHistorySheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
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
                                            text = "${conv.moduleEnum().titleTh} • ${conv.depthEnum().titleTh}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "ลบบทสนทนา",
                                            tint = MaterialTheme.colorScheme.error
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

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Module & Controls Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ChatModule.entries.forEach { mod ->
                        val active = mod == selectedModule
                        FilterChip(
                            selected = active,
                            onClick = { onSelectModule(mod) },
                            modifier = Modifier.testTag("chat_module_${mod.name.lowercase()}"),
                            label = {
                                Text(
                                    text = when (mod) {
                                        ChatModule.ASSISTANT -> "AI ทั่วไป"
                                        ChatModule.BIOLOGY -> "Biology AI"
                                        ChatModule.RESEARCH -> "วิจัย"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mod) {
                                        ChatModule.ASSISTANT -> Icons.Rounded.AutoAwesome
                                        ChatModule.BIOLOGY -> Icons.Rounded.Biotech
                                        ChatModule.RESEARCH -> Icons.Rounded.Science
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (mod == ChatModule.BIOLOGY)
                                    MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }

                    // Live Research Citation Toggle Chip
                    FilterChip(
                        selected = citeResearchEnabled,
                        onClick = { onToggleCiteResearch(!citeResearchEnabled) },
                        modifier = Modifier.testTag("chat_toggle_cite_research"),
                        label = {
                            Text("อ้างอิงวิจัย", style = MaterialTheme.typography.labelMedium)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer
                        )
                    )
                }
                Row {
                    IconButton(
                        onClick = { showControls = !showControls },
                        modifier = Modifier.testTag("chat_toggle_controls")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "ปรับระดับความลึกและโหมดการตอบ",
                            tint = if (showControls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("chat_open_history")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "ประวัติการสนทนา")
                    }
                }
            }

            // 14 Biology Domains selector when in Biology Intelligence mode
            if (selectedModule == ChatModule.BIOLOGY) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BiologyDomain.coreFourteen.forEach { domain ->
                        val active = domain == selectedBioDomain
                        FilterChip(
                            selected = active,
                            onClick = { onSelectBioDomain(domain) },
                            label = {
                                Text(
                                    text = domain.titleEn,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }

            if (showControls) {
                Spacer(modifier = Modifier.height(8.dp))
                DreamyCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ระดับความลึก & โหมดคำตอบ", style = MaterialTheme.typography.labelLarge)
                        ProviderStatusBadge(status = providerStatus)
                    }
                    Spacer(Modifier.height(6.dp))
                    DepthLevelChipRow(selected = selectedDepth, onSelect = onSelectDepth)
                    Spacer(Modifier.height(6.dp))
                    AnswerModeChipRow(selected = selectedAnswerMode, onSelect = onSelectAnswerMode)
                }
            }
        }

        // Messages Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && streamingReply == null) {
                item {
                    ChatStarterPanel(
                        module = selectedModule,
                        bioDomain = selectedBioDomain,
                        depth = selectedDepth,
                        onPickPrompt = { prompt ->
                            draftText = prompt
                        }
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubbleItem(
                    message = msg,
                    sessionPhotoUri = sessionAttachedImages[msg.id],
                    isGeneratingVisual = generatingVisualForMsgId == msg.id,
                    isFetchingCitations = fetchingCitationsForMsgId == msg.id,
                    inlineIllustration = inlineIllustrations[msg.id],
                    isGeneratingIllustration = generatingIllustrationForMsgId == msg.id,
                    illustrationError = illustrationErrorsByMsgId[msg.id],
                    onGenerateVisual = { onGenerateVisual(msg) },
                    onFetchCitations = { onFetchCitations(msg) },
                    onGenerateIllustration = { onGenerateInlineIllustration(msg) },
                    onExpandIllustration = { bmp -> onExpandIllustration(msg.text.take(120), bmp) }
                )
            }

            if (streamingReply != null) {
                item(key = "streaming_bubble") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = streamingStatusText ?: "AreWarin AI กำลังเรียบเรียงคำตอบ...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (streamingReply.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                RichMarkdownText(
                                    markdown = streamingReply,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pending transient image preview + Privacy Notice
        if (pendingImageUri != null) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                PrivacyTempImageNotice()
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = pendingImageUri,
                        contentDescription = "ภาพที่เลือกสำหรับวิเคราะห์ชั่วคราว",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "แนบภาพสำหรับวิเคราะห์ชั่วคราวแล้ว",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { pendingImageUri = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "ลบภาพที่แนบ")
                    }
                }
            }
        }

        // Composer Row
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "แนบภาพโจทย์หรือแผนภาพ",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = {
                        Text(
                            text = when (selectedModule) {
                                ChatModule.BIOLOGY -> "ถามกลไกชีววิทยา หรือสั่งวาดภาพประกอบ..."
                                ChatModule.RESEARCH -> "ถามคำถามวิจัยเพื่อดึงเปเปอร์อ้างอิงจริง..."
                                ChatModule.ASSISTANT -> "ถาม AreWarin AI หรือขอภาพประกอบ..."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    shape = RoundedCornerShape(18.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                FilledIconButton(
                    onClick = {
                        val txt = draftText
                        val img = pendingImageUri
                        draftText = ""
                        pendingImageUri = null
                        onSendMessage(txt, img)
                    },
                    enabled = !isSending && (draftText.isNotBlank() || pendingImageUri != null),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "ส่งข้อความ",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    sessionPhotoUri: Uri?,
    isGeneratingVisual: Boolean,
    isFetchingCitations: Boolean,
    inlineIllustration: Bitmap?,
    isGeneratingIllustration: Boolean,
    illustrationError: String?,
    onGenerateVisual: () -> Unit,
    onFetchCitations: () -> Unit,
    onGenerateIllustration: () -> Unit,
    onExpandIllustration: (Bitmap) -> Unit
) {
    val isUser = message.role.equals("USER", ignoreCase = true)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.98f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (isUser && sessionPhotoUri != null) {
                    AsyncImage(
                        model = sessionPhotoUri,
                        contentDescription = "ภาพที่แนบในรอบสนทนานี้",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                }

                if (message.attachedImageAnalyzed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "วิเคราะห์จากภาพชั่วคราวแล้ว (ไม่เก็บไฟล์ภาพ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    RichMarkdownText(
                        markdown = message.text,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!isUser) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = onGenerateIllustration,
                            enabled = !isGeneratingIllustration,
                            label = {
                                Text(
                                    if (isGeneratingIllustration) "กำลังวาดภาพ..."
                                    else if (inlineIllustration != null) "วาดภาพใหม่"
                                    else "สร้างภาพประกอบ AI",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                if (isGeneratingIllustration) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        )
                        AssistChip(
                            onClick = onGenerateVisual,
                            enabled = !isGeneratingVisual,
                            label = {
                                Text(
                                    if (isGeneratingVisual) "กำลังสร้างแผนภาพ..."
                                    else if (message.hasVisual()) "สร้างแผนภาพใหม่"
                                    else "แผนภาพอินเทอร์แอกทีฟ",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                if (isGeneratingVisual) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        )
                        AssistChip(
                            onClick = onFetchCitations,
                            enabled = !isFetchingCitations,
                            label = {
                                Text(
                                    if (isFetchingCitations) "กำลังค้นวิจัย..."
                                    else if (message.citations.isNotEmpty()) "อัปเดตงานวิจัยอ้างอิง"
                                    else "ดึงงานวิจัยอ้างอิง",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                if (isFetchingCitations) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        )
                    }
                }
            }
        }

        // Inline AI Scientific Illustration (stays visible right in the conversation!)
        if (!isUser && (isGeneratingIllustration || inlineIllustration != null || !illustrationError.isNullOrBlank())) {
            Spacer(Modifier.height(8.dp))
            InlineScientificIllustrationCard(
                bitmap = inlineIllustration,
                isLoading = isGeneratingIllustration,
                errorMessage = illustrationError,
                topicLabel = message.text.take(80),
                onRetry = onGenerateIllustration,
                onExpand = onExpandIllustration
            )
        }

        // Interactive Structured Diagram / Flowchart / Comparison / Chart
        if (!isUser && message.hasVisual()) {
            Spacer(Modifier.height(8.dp))
            VisualLearningEngineCard(message = message)
        }

        // Verified Peer-Reviewed Research Citations (OpenAlex & PubMed)
        if (!isUser && message.citations.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ResearchCitationsCard(citations = message.citations)
        }
    }
}

@Composable
private fun ChatStarterPanel(
    module: ChatModule,
    bioDomain: BiologyDomain,
    depth: DepthLevel,
    onPickPrompt: (String) -> Unit
) {
    val suggestions = when (module) {
        ChatModule.BIOLOGY -> listOf(
            "อธิบายกลไก DNA Replication พร้อมวาดภาพประกอบและดึงงานวิจัยอ้างอิง",
            "เปรียบเทียบกระบวนการ Photosynthesis (Light Reactions vs Calvin Cycle) ในพืช C3 และ C4",
            "อธิบายบทบาทของ CRISPR-Cas9 และข้อจำกัดในการประยุกต์ใช้ทางเทคโนโลยีชีวภาพ (${bioDomain.titleEn})"
        )
        ChatModule.RESEARCH -> listOf(
            "สรุปองค์ความรู้และดึงงานวิจัยอ้างอิงจริงเรื่องกลไก CRISPR-Cas9 ในการปรับปรุงพันธุ์พืช",
            "ดึงเปเปอร์อ้างอิงเรื่อง Epigenetic regulation ในสัตว์เลี้ยงลูกด้วยนม พร้อมแยกข้อเท็จจริงและข้อจำกัด",
            "ช่วยอธิบายความแตกต่างระหว่าง p-value, Effect Size และ Statistical Power ในงานวิจัยชีววิทยาพร้อมอ้างอิง"
        )
        ChatModule.ASSISTANT -> listOf(
            "ช่วยอธิบายกลไก Membrane Potential และ Action Potential พร้อมวาดภาพประกอบให้เข้าใจง่าย",
            "สรุปความแตกต่างระหว่าง Mitosis และ Meiosis พร้อมตัวอย่างจุดที่มักเข้าใจผิด",
            "ช่วยวางกรอบความคิดในการสรุปเลกเชอร์วิชามหาวิทยาลัยให้จำได้นานขึ้น"
        )
    }

    DreamyCard {
        Text(
            text = "${module.titleTh} • ${depth.titleTh}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (module) {
                ChatModule.BIOLOGY -> "ครอบคลุมชีววิทยา 14 สาขา สร้างภาพประกอบและแผนภาพอินเทอร์แอกทีฟได้จริง พร้อมดึงงานวิจัยอ้างอิงจาก OpenAlex & PubMed"
                ChatModule.RESEARCH -> "ดึงบทความวิจัยจริงพร้อมชื่อผู้แต่ง วารสาร ปี และ DOI จากฐานข้อมูล OpenAlex & PubMed โดยไม่แต่งอ้างอิง"
                ChatModule.ASSISTANT -> "ถามได้ทุกวิชา แสดงผลสวยงามไร้อักษร ** พร้อมสร้างภาพประกอบ AI และดึงงานวิจัยอ้างอิง"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPickPrompt(sample) }
                ) {
                    Text(
                        text = sample,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
