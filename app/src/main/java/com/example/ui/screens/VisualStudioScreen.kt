package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdAuditResult
import com.example.data.AiImageState
import com.example.data.AiStructuredState
import com.example.data.AssetType
import com.example.data.MusicTrackPlayer
import com.example.data.ShareAndBitmapHelper
import com.example.ui.MulhimViewModel
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiShimmerLoadingCard
import com.example.ui.components.ResultActionBar
import com.example.ui.components.ScoreRingGauge
import com.google.firebase.ai.type.AspectRatio

private val VISUAL_STYLES = listOf(
    "Luxury editorial studio lighting",
    "Minimalist modern product photography",
    "Warm lifestyle sunlit scene",
    "Neon futuristic commercial ad",
    "Dramatic dark obsidian luxury pedestal",
)
private val VISUAL_STYLE_LABELS = mapOf(
    "Luxury editorial studio lighting" to "استوديو فاخر",
    "Minimalist modern product photography" to "مينيمال عصري",
    "Warm lifestyle sunlit scene" to "لايف ستايل دافئ",
    "Neon futuristic commercial ad" to "نيون مستقبلي",
    "Dramatic dark obsidian luxury pedestal" to "فخامة داكنة",
)

private val ASPECT_OPTIONS = listOf(
    AspectRatio.SQUARE_1x1 to "1:1 بوست",
    AspectRatio.PORTRAIT_9x16 to "9:16 ريلز",
    AspectRatio.LANDSCAPE_16x9 to "16:9 بنر",
    AspectRatio.PORTRAIT_3x4 to "3:4 إعلان",
    AspectRatio.LANDSCAPE_4x3 to "4:3 عرض",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualStudioScreen(
    viewModel: MulhimViewModel,
    musicPlayer: MusicTrackPlayer,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val subMode by viewModel.visualSubMode.collectAsStateWithLifecycle()
    val imageGenState by viewModel.imageGenState.collectAsStateWithLifecycle()
    val enhancedPrompt by viewModel.enhancedPrompt.collectAsStateWithLifecycle()
    val isEnhancing by viewModel.isEnhancingPrompt.collectAsStateWithLifecycle()
    val auditState by viewModel.auditState.collectAsStateWithLifecycle()

    var visualPrompt by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(VISUAL_STYLES.first()) }
    var selectedAspect by remember { mutableStateOf(AspectRatio.SQUARE_1x1) }
    var auditNote by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(enhancedPrompt) {
        if (enhancedPrompt.isNotBlank()) {
            visualPrompt = enhancedPrompt
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedBitmap = ShareAndBitmapHelper.decodeScaledBitmap(context, uri)
        }
    }

    val modes = listOf(
        Triple(0, "توليد إعلان AI", Icons.Filled.Brush),
        Triple(1, "تعديل منتج", Icons.Filled.Tune),
        Triple(2, "تحليل إعلان", Icons.Filled.ImageSearch),
        Triple(3, "موسيقى AI", Icons.Filled.MusicNote),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "استوديو الوسائط والموسيقى",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                Text(
                    text = "ولّد تصاميم إعلانية، عدّل صور منتجاتك، حلّل إعلاناتك، أو ألّف موسيقى إعلانية بـ Lyria 4",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                modes.forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = subMode == idx,
                        onClick = { viewModel.openVisualMode(idx) },
                        leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("visual_mode_chip_$idx"),
                    )
                }
            }
        }

        // Photo Picker Card for Edit Product (1) & Analyze Ad (2)
        if (subMode == 1 || subMode == 2) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val bmp = pickedBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "الصورة المختارة",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pick_image_button"),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (bmp == null) {
                                    if (subMode == 1) "اختر صورة المنتج من المعرض" else "اختر صورة الإعلان أو المنتج للتحليل"
                                } else "تغيير الصورة"
                            )
                        }
                    }
                }
            }
        }

        if (subMode == 3) {
            item {
                MusicStudioSection(
                    viewModel = viewModel,
                    musicPlayer = musicPlayer,
                )
            }
        } else {
        // Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (subMode == 2) {
                        OutlinedTextField(
                            value = auditNote,
                            onValueChange = { auditNote = it },
                            label = { Text("ملاحظة أو هدف الإعلان (اختياري)") },
                            placeholder = { Text("مثال: إعلان إنستغرام لبيع عطر رجالي فاخر") },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val bmp = pickedBitmap
                                if (bmp != null) {
                                    viewModel.analyzeImage(bmp, auditNote)
                                }
                            },
                            enabled = pickedBitmap != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("analyze_ad_button"),
                        ) {
                            Icon(Icons.Filled.ImageSearch, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("حلّل الإعلان واعطني التقييم", style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        OutlinedTextField(
                            value = visualPrompt,
                            onValueChange = { visualPrompt = it },
                            label = {
                                Text(
                                    if (subMode == 1) "كيف تريد تعديل خلفية وإضاءة المنتج؟"
                                    else "صف التصميم الإعلاني الذي تتخيله"
                                )
                            },
                            placeholder = {
                                Text("مثال: زجاجة عطر ذهبية على رخام أسود مع إضاءة دافئة وقطرات ماء")
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("visual_prompt_input"),
                        )

                        OutlinedButton(
                            onClick = { viewModel.enhancePrompt(visualPrompt, selectedStyle) },
                            enabled = !isEnhancing && visualPrompt.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enhance_prompt_button"),
                        ) {
                            if (isEnhancing) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("جارٍ تحسين البرومبت...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("حسّن الوصف باحترافية (Prompt Enhancer)")
                            }
                        }

                        Text("النمط البصري", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VISUAL_STYLES.forEach { style ->
                                FilterChip(
                                    selected = selectedStyle == style,
                                    onClick = { selectedStyle = style },
                                    label = { Text(VISUAL_STYLE_LABELS[style] ?: style) },
                                )
                            }
                        }

                        Text("المقاس", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ASPECT_OPTIONS.forEach { (ratio, label) ->
                                FilterChip(
                                    selected = selectedAspect == ratio,
                                    onClick = { selectedAspect = ratio },
                                    label = { Text(label) },
                                )
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.generateVisual(
                                    userPrompt = visualPrompt,
                                    styleLabel = selectedStyle,
                                    aspectRatio = selectedAspect,
                                    referenceBitmap = if (subMode == 1) pickedBitmap else null,
                                )
                            },
                            enabled = visualPrompt.isNotBlank() && (subMode == 0 || pickedBitmap != null),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_image_button"),
                        ) {
                            Icon(Icons.Filled.Brush, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (subMode == 1) "حوّل صورة المنتج لإعلان" else "توليد التصميم الآن",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }

        // Result Display
        item {
            if (subMode == 2) {
                when (val s = auditState) {
                    is AiStructuredState.Idle -> Unit
                    is AiStructuredState.Loading -> AiShimmerLoadingCard(
                        title = "جارٍ فحص الإعلان بصرياً وتسويقياً...",
                        subtitle = "نقيّم الجاذبية البصرية، وضوح الرسالة، وقوة التحويل",
                    )
                    is AiStructuredState.Error -> AiErrorBanner(s.message)
                    is AiStructuredState.Success -> AuditResultCard(
                        audit = s.data,
                        onCopy = {
                            ShareAndBitmapHelper.copyText(context, "تقييم إعلان ملهم", s.data.toFormattedText())
                        },
                        onShare = {
                            ShareAndBitmapHelper.shareText(context, "تقييم إعلان ملهم", s.data.toFormattedText())
                        },
                        onSave = {
                            viewModel.saveAsset(
                                assetType = AssetType.AUDIT,
                                platform = "Vision Audit",
                                title = "تقييم إعلان (${s.data.overallScore}/100)",
                                content = s.data.toFormattedText(),
                                score = s.data.overallScore,
                            )
                        },
                    )
                }
            } else {
                when (val s = imageGenState) {
                    is AiImageState.Idle -> Unit
                    is AiImageState.Loading -> AiShimmerLoadingCard(
                        title = "جارٍ تصميم الصورة الإعلانية...",
                        subtitle = "تستغرق عادةً 30–60 ثانية للحصول على جودة استوديو عالية",
                    )
                    is AiImageState.Error -> AiErrorBanner(s.message)
                    is AiImageState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainer,
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Image(
                                    bitmap = s.bitmap.asImageBitmap(),
                                    contentDescription = "التصميم الإعلاني المولد",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = {
                                            ShareAndBitmapHelper.shareBitmap(context, s.bitmap, "تصميم من استوديو ملهم")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("مشاركة الصورة")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.saveAsset(
                                                assetType = AssetType.IMAGE_PROMPT,
                                                platform = "Nano Banana",
                                                title = "برومبت تصميم: ${visualPrompt.take(28)}",
                                                content = s.usedPrompt,
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Text("حفظ البرومبت")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AuditResultCard(
    audit: AdAuditResult,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "تقرير تحليل الإعلان",
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScoreRingGauge(audit.overallScore, "التقييم الكلي", sizeDp = 96)
                ScoreRingGauge(audit.visualScore, "البصريات", sizeDp = 76)
                ScoreRingGauge(audit.copyClarityScore, "الوضوح", sizeDp = 76)
                ScoreRingGauge(audit.conversionScore, "التحويل", sizeDp = 76)
            }
            Surface(
                color = cs.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(audit.verdict, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                    Text(
                        "الجمهور الأنسب: ${audit.targetAudienceFit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.secondary,
                    )
                }
            }
            BulletBlock("✅ نقاط القوة", audit.strengths, cs.secondary)
            BulletBlock("⚠️ نقاط التحسين", audit.weaknesses, cs.error)
            BulletBlock("🚀 مكاسب سريعة", audit.quickWins, cs.primary)
            Surface(
                color = cs.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("نسخة إعلانية مقترحة", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                    Text(audit.rewrittenCaption, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                }
            }
            HorizontalDivider(color = cs.outlineVariant)
            ResultActionBar(onCopy = onCopy, onShare = onShare, onSave = onSave)
        }
    }
}

@Composable
private fun BulletBlock(title: String, items: List<String>, accent: androidx.compose.ui.graphics.Color) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
        items.forEach { line ->
            Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
