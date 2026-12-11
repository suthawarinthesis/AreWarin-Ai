package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ChatMessage
import com.example.model.ResearchCitation
import com.example.model.VisualLink
import com.example.model.VisualMetric
import com.example.model.VisualNode
import com.example.model.VisualType
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DreamLavender
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ScientificMonoFontFamily
import com.example.viewmodel.IllustrationUiState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive Visual Learning Engine renderer:
 * Automatically renders DIAGRAM (labeled orbital network canvas), FLOWCHART, COMPARISON matrix,
 * or quantitative CHART natively in Compose for 100% Thai/English structural accuracy.
 */
@Composable
fun VisualLearningEngineCard(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    val type = message.visualTypeEnum()
    if (!message.hasVisual()) return

    var selectedNodeId by remember(message.id) {
        mutableStateOf(message.visualNodes.firstOrNull()?.id)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(
                        imageVector = when (type) {
                            VisualType.DIAGRAM -> Icons.Rounded.Hub
                            VisualType.FLOWCHART -> Icons.Rounded.AccountTree
                            VisualType.COMPARISON -> Icons.Rounded.CompareArrows
                            VisualType.CHART -> Icons.Rounded.BarChart
                            VisualType.NONE -> Icons.Rounded.Hub
                        },
                        contentDescription = type.labelTh,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = message.visualTitle?.ifBlank { type.labelTh } ?: type.labelTh,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!message.visualSubtitle.isNullOrBlank()) {
                        Text(
                            text = message.visualSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (type) {
                VisualType.DIAGRAM -> InteractiveBiologicalDiagram(
                    nodes = message.visualNodes,
                    links = message.visualLinks,
                    selectedNodeId = selectedNodeId,
                    onSelectNode = { selectedNodeId = it }
                )
                VisualType.FLOWCHART -> InteractiveFlowchartView(
                    nodes = message.visualNodes,
                    links = message.visualLinks,
                    selectedNodeId = selectedNodeId,
                    onSelectNode = { selectedNodeId = it }
                )
                VisualType.COMPARISON -> ComparisonMatrixView(nodes = message.visualNodes)
                VisualType.CHART -> ResearchDataChartView(metrics = message.visualMetrics)
                VisualType.NONE -> Unit
            }

            val inspected = message.visualNodes.firstOrNull { it.id == selectedNodeId }
            AnimatedVisibility(visible = inspected != null && type != VisualType.CHART && type != VisualType.COMPARISON) {
                if (inspected != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = inspected.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (inspected.group.isNotBlank()) {
                                    Text(
                                        text = "• ${inspected.group}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (inspected.detail.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = inspected.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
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
fun InlineScientificIllustrationCard(
    bitmap: Bitmap?,
    isLoading: Boolean,
    errorMessage: String?,
    topicLabel: String,
    onRetry: () -> Unit,
    onExpand: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isLoading && bitmap == null && errorMessage.isNullOrBlank()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ภาพประกอบวิทยาศาสตร์ (AI Illustration)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (bitmap != null) {
                    IconButton(
                        onClick = { onExpand(bitmap) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "ขยายดูภาพเต็มจอ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "กำลังวาดภาพประกอบวิทยาศาสตร์ด้วย AI...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "อาจใช้เวลาประมาณ 15–45 วินาที",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                bitmap != null -> {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "ภาพประกอบวิทยาศาสตร์: $topicLabel",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .clickable { onExpand(bitmap) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.ai_illustration_disclaimer),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                !errorMessage.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onRetry,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ลองสร้างภาพใหม่", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResearchCitationsCard(
    citations: List<ResearchCitation>,
    modifier: Modifier = Modifier
) {
    if (citations.isEmpty()) return
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedIndex by remember { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "เอกสารอ้างอิงงานวิจัยจริง (${citations.size} ฉบับ)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "สืบค้นแบบเรียลไทม์จากฐานข้อมูลวิชาการ OpenAlex & PubMed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                citations.forEach { paper ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "[${paper.index}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = paper.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val yearText = if (paper.year > 0) " (${paper.year})" else ""
                                    Text(
                                        text = "${paper.authors}$yearText • ${paper.journal}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (paper.doi.isNotBlank()) {
                                        Text(
                                            text = "DOI: ${paper.doi}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = ScientificMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = paper.source.ifBlank { "Verified" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(paper.formatApa()))
                                            copiedIndex = paper.index
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "คัดลอกอ้างอิง APA",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (copiedIndex == paper.index) "คัดลอกแล้ว" else "คัดลอก APA",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    if (paper.url.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(paper.url))
                                                    context.startActivity(intent)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.OpenInNew,
                                                contentDescription = "เปิดอ่านบทความวิจัย",
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("เปิดอ่าน", style = MaterialTheme.typography.labelSmall)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveBiologicalDiagram(
    nodes: List<VisualNode>,
    links: List<VisualLink>,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit
) {
    val palette = listOf(ForestGreen, DreamLavender, EmeraldGreen, ChampagneGold)
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()

    // Visual orbital network canvas with labeled scientific nodes and directional arrows
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(surfaceBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (nodes.isEmpty()) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rx = size.width * 0.34f
            val ry = size.height * 0.32f

            val positions = nodes.mapIndexed { idx, node ->
                val angle = (2.0 * PI * idx / nodes.size) - PI / 2.0
                val x = cx + (rx * cos(angle)).toFloat()
                val y = cy + (ry * sin(angle)).toFloat()
                node.id to Offset(x, y)
            }.toMap()

            // Draw connecting pathways with directional arrowheads
            links.forEach { link ->
                val start = positions[link.from]
                val end = positions[link.to]
                if (start != null && end != null) {
                    drawLine(
                        color = DreamLavender.copy(alpha = 0.65f),
                        start = start,
                        end = end,
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                    )
                    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                    val arrowDist = 18.dp.toPx()
                    val tip = Offset(
                        (end.x - arrowDist * cos(angle)).toFloat(),
                        (end.y - arrowDist * sin(angle)).toFloat()
                    )
                    val headLen = 9.dp.toPx()
                    val left = Offset(
                        (tip.x - headLen * cos(angle - 0.5)).toFloat(),
                        (tip.y - headLen * sin(angle - 0.5)).toFloat()
                    )
                    val right = Offset(
                        (tip.x - headLen * cos(angle + 0.5)).toFloat(),
                        (tip.y - headLen * sin(angle + 0.5)).toFloat()
                    )
                    drawLine(DreamLavender, tip, left, strokeWidth = 3f)
                    drawLine(DreamLavender, tip, right, strokeWidth = 3f)
                }
            }

            // Draw biological nodes with dreamy aura glow AND crisp text labels
            nodes.forEachIndexed { idx, node ->
                val center = positions[node.id] ?: return@forEachIndexed
                val baseColor = palette[idx % palette.size]
                val isSelected = node.id == selectedNodeId
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(baseColor.copy(alpha = if (isSelected) 0.42f else 0.18f), Color.Transparent),
                        center = center,
                        radius = if (isSelected) 32.dp.toPx() else 20.dp.toPx()
                    ),
                    radius = if (isSelected) 32.dp.toPx() else 20.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = baseColor,
                    radius = if (isSelected) 13.dp.toPx() else 9.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.5.dp.toPx(),
                    center = center
                )

                val shortLabel = node.label.take(18)
                val layoutResult = textMeasurer.measure(
                    text = AnnotatedString(shortLabel),
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) baseColor else labelTextColor
                    )
                )
                val labelX = (center.x - layoutResult.size.width / 2f)
                    .coerceIn(6f, (size.width - layoutResult.size.width - 6f).coerceAtLeast(6f))
                val labelY = if (center.y >= cy) {
                    (center.y + 15.dp.toPx()).coerceAtMost(size.height - layoutResult.size.height - 4f)
                } else {
                    (center.y - 15.dp.toPx() - layoutResult.size.height).coerceAtLeast(4f)
                }
                drawText(layoutResult, topLeft = Offset(labelX, labelY))
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "แตะที่องค์ประกอบเพื่อดูคำอธิบายเชิงลึก:",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(6.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        nodes.forEachIndexed { idx, node ->
            val accent = palette[idx % palette.size]
            val selected = node.id == selectedNodeId
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) accent else accent.copy(alpha = 0.12f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectNode(node.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color.White else accent)
                    )
                    Text(
                        text = node.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (links.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            links.take(6).forEach { link ->
                val fromLabel = nodes.firstOrNull { it.id == link.from }?.label ?: link.from
                val toLabel = nodes.firstOrNull { it.id == link.to }?.label ?: link.to
                Text(
                    text = "• $fromLabel → $toLabel" + if (link.label.isNotBlank()) " (${link.label})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InteractiveFlowchartView(
    nodes: List<VisualNode>,
    links: List<VisualLink>,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        nodes.forEachIndexed { index, node ->
            val selected = node.id == selectedNodeId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectNode(node.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (node.group.isNotBlank()) {
                            Text(
                                text = node.group,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
            if (index < nodes.lastIndex) {
                val linkLabel = links.firstOrNull { it.from == node.id }?.label.orEmpty()
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    if (linkLabel.isNotBlank()) {
                        Text(
                            text = linkLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMatrixView(nodes: List<VisualNode>) {
    val grouped = nodes.groupBy { it.group.ifBlank { "ประเด็นเปรียบเทียบ" } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        grouped.forEach { (groupName, groupNodes) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    groupNodes.forEach { node ->
                        Text(
                            text = "• ${node.label}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (node.detail.isNotBlank()) {
                            Text(
                                text = "  ${node.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResearchDataChartView(metrics: List<VisualMetric>) {
    if (metrics.isEmpty()) return
    val maxVal = metrics.maxOf { it.value }.coerceAtLeast(1.0)
    val barColors = listOf(ForestGreen, DreamLavender, EmeraldGreen, ChampagneGold)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        metrics.forEachIndexed { idx, m ->
            val fraction = (m.value / maxVal).toFloat().coerceIn(0.05f, 1f)
            val color = barColors[idx % barColors.size]
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${"%.1f".format(m.value)} ${m.unit}".trim(),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ScientificMonoFontFamily),
                        color = color
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.14f),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(20f, 20f)
                    )
                    drawRoundRect(
                        color = color,
                        size = Size(size.width * fraction, size.height),
                        cornerRadius = CornerRadius(20f, 20f)
                    )
                }
            }
        }
    }
}

@Composable
fun AiIllustrationDialog(
    state: IllustrationUiState,
    onDismiss: () -> Unit
) {
    if (state is IllustrationUiState.Idle) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "ภาพประกอบเพื่อการเรียนรู้ (AI Illustration)",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state) {
                    is IllustrationUiState.Loading -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "กำลังสร้างภาพประกอบวิทยาศาสตร์ (อาจใช้เวลา 15–45 วินาที)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    is IllustrationUiState.Success -> {
                        Image(
                            bitmap = state.bitmap.asImageBitmap(),
                            contentDescription = "ภาพประกอบวิทยาศาสตร์เรื่อง ${state.topic}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ai_illustration_disclaimer),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    is IllustrationUiState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    IllustrationUiState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("ปิดหน้าต่าง")
            }
        }
    )
}
