package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiStructuredState
import com.example.data.AiTextState
import com.example.data.ArabicVoicePlayer
import com.example.data.AssetType
import com.example.data.CampaignPlan
import com.example.data.HooksPack
import com.example.data.ShareAndBitmapHelper
import com.example.ui.MulhimViewModel
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiShimmerLoadingCard
import com.example.ui.components.ResultActionBar

private val PLATFORMS = listOf("Instagram", "TikTok", "Facebook", "Snapchat", "Google Ads", "LinkedIn")
private val DIALECTS = listOf("مصري احترافي", "خليجي راقي", "فصحى عصرية", "شامي لطيف")
private val OBJECTIVES = listOf("مبيعات مباشرة", "رسائل واتساب", "زيادة الوعي", "إطلاق منتج")
private val BUDGETS = listOf("مبتدئة (صغيرة)", "متوسطة", "عالية / توسع")
private val FORMULAS = listOf("AIDA", "PAS", "Hook-Story-Offer", "قبل / بعد")
private val REWRITE_TONES = listOf("فاخر ومقنع", "شبابي ومرح", "حاسم وإلحاح", "بسيط وودود")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampaignLabScreen(
    viewModel: MulhimViewModel,
    voicePlayer: ArabicVoicePlayer,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val activeSubMode by viewModel.labSubMode.collectAsStateWithLifecycle()
    val campaignState by viewModel.campaignState.collectAsStateWithLifecycle()
    val copyState by viewModel.copyState.collectAsStateWithLifecycle()
    val hooksState by viewModel.hooksState.collectAsStateWithLifecycle()
    val scriptState by viewModel.scriptState.collectAsStateWithLifecycle()
    val isSpeaking by voicePlayer.isSpeaking.collectAsStateWithLifecycle()

    var selectedPlatform by remember { mutableStateOf(PLATFORMS.first()) }
    var selectedDialect by remember {
        mutableStateOf(viewModel.activeBrand?.dialect?.ifBlank { DIALECTS.first() } ?: DIALECTS.first())
    }
    var selectedObjective by remember { mutableStateOf(OBJECTIVES.first()) }
    var selectedBudget by remember { mutableStateOf(BUDGETS[1]) }
    var selectedFormula by remember { mutableStateOf(FORMULAS.first()) }
    var selectedTone by remember { mutableStateOf(REWRITE_TONES.first()) }
    var scriptDuration by remember { mutableIntStateOf(30) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }

    var inputOffer by remember { mutableStateOf("") }
    var inputCtaGoal by remember { mutableStateOf("اطلب الآن واستفد بالخصم") }
    var rewriteMode by remember { mutableStateOf(false) }

    val modes = listOf(
        Triple(0, "حملة كاملة", Icons.Filled.Campaign),
        Triple(1, "كاتب إعلان", Icons.Filled.EditNote),
        Triple(2, "هوكس و A/B", Icons.Filled.Bolt),
        Triple(3, "سكربت وصوت", Icons.Filled.RecordVoiceOver),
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
                    text = "مصنع الإعلانات والحملات",
                    style = MaterialTheme.typography.headlineMedium,
                    color = cs.onBackground,
                )
                Text(
                    text = viewModel.activeBrand?.let { "مخصص تلقائياً لبراند: ${it.name}" }
                        ?: "أضف براندك في تبويب «براندي» لتخصيص النتائج بشكل أعمق",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.primary,
                )
            }
        }

        // Mode switcher pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                modes.forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = activeSubMode == idx,
                        onClick = { viewModel.openLabMode(idx) },
                        leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("lab_mode_chip_$idx"),
                    )
                }
            }
        }

        // Shared Input Card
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
                    if (activeSubMode == 3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !rewriteMode,
                                onClick = { rewriteMode = false },
                                label = { Text("سكربت فيديو + صوت") },
                            )
                            FilterChip(
                                selected = rewriteMode,
                                onClick = { rewriteMode = true },
                                label = { Text("إعادة صياغة مسودة") },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputOffer,
                        onValueChange = { inputOffer = it },
                        label = {
                            Text(
                                when {
                                    activeSubMode == 3 && rewriteMode -> "ألصق مسودة إعلانك لتحسينها"
                                    activeSubMode == 0 -> "ما المنتج أو العرض الذي تريد له حملة؟"
                                    activeSubMode == 2 -> "ما موضوع الإعلان الذي تحتاج له هوكس؟"
                                    else -> "اشرح منتجك أو عرضك في سطر أو سطرين"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                if (activeSubMode == 3 && rewriteMode) "مثال: عندنا خصم 20% على كل العطور النهاردة..."
                                else "مثال: قهوة مختصة محمصة يومياً مع توصيل خلال ساعة وخصم 25% لأول طلب"
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lab_prompt_input"),
                    )

                    // Platform chips (not needed in pure rewrite mode)
                    if (!(activeSubMode == 3 && rewriteMode)) {
                        Text("المنصة", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PLATFORMS.forEach { p ->
                                FilterChip(
                                    selected = selectedPlatform == p,
                                    onClick = { selectedPlatform = p },
                                    label = { Text(p, style = MaterialTheme.typography.labelMedium) },
                                )
                            }
                        }
                    }

                    // Dialect chips
                    Text("اللهجة", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DIALECTS.forEach { d ->
                            FilterChip(
                                selected = selectedDialect == d,
                                onClick = { selectedDialect = d },
                                label = { Text(d, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }

                    // Mode-specific controls
                    when (activeSubMode) {
                        0 -> {
                            Text("هدف الحملة", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OBJECTIVES.forEach { o ->
                                    FilterChip(
                                        selected = selectedObjective == o,
                                        onClick = { selectedObjective = o },
                                        label = { Text(o, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                            Text("الميزانية", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BUDGETS.forEach { b ->
                                    FilterChip(
                                        selected = selectedBudget == b,
                                        onClick = { selectedBudget = b },
                                        label = { Text(b, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                        }

                        1 -> {
                            Text("الأسلوب الإقناعي", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FORMULAS.forEach { f ->
                                    FilterChip(
                                        selected = selectedFormula == f,
                                        onClick = { selectedFormula = f },
                                        label = { Text(f, style = MaterialTheme.typography.labelMedium) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = inputCtaGoal,
                                onValueChange = { inputCtaGoal = it },
                                label = { Text("الدعوة لاتخاذ إجراء (CTA)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        3 -> {
                            if (rewriteMode) {
                                Text("النبرة المطلوبة", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    REWRITE_TONES.forEach { t ->
                                        FilterChip(
                                            selected = selectedTone == t,
                                            onClick = { selectedTone = t },
                                            label = { Text(t, style = MaterialTheme.typography.labelMedium) },
                                        )
                                    }
                                }
                            } else {
                                Text("مدة الفيديو", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(15, 30, 45, 60).forEach { sec ->
                                        FilterChip(
                                            selected = scriptDuration == sec,
                                            onClick = { scriptDuration = sec },
                                            label = { Text("$sec ثانية") },
                                        )
                                    }
                                }
                                Text(
                                    text = "سرعة التعليق الصوتي: ${String.format("%.1f", speechRate)}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                )
                                Slider(
                                    value = speechRate,
                                    onValueChange = { speechRate = it },
                                    valueRange = 0.7f..1.4f,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            when (activeSubMode) {
                                0 -> viewModel.generateCampaign(
                                    productOrOffer = inputOffer,
                                    platform = selectedPlatform,
                                    objective = selectedObjective,
                                    budgetLabel = selectedBudget,
                                    dialect = selectedDialect,
                                )
                                1 -> viewModel.generateAdCopy(
                                    offer = inputOffer,
                                    platform = selectedPlatform,
                                    formula = selectedFormula,
                                    dialect = selectedDialect,
                                    ctaGoal = inputCtaGoal,
                                )
                                2 -> viewModel.generateHooks(
                                    topic = inputOffer,
                                    platform = selectedPlatform,
                                    dialect = selectedDialect,
                                )
                                3 -> if (rewriteMode) {
                                    viewModel.rewriteCopy(inputOffer, selectedTone, selectedDialect)
                                } else {
                                    viewModel.generateVideoScript(
                                        topic = inputOffer,
                                        durationSeconds = scriptDuration,
                                        platform = selectedPlatform,
                                        dialect = selectedDialect,
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lab_generate_button"),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (activeSubMode) {
                                0 -> "توليد خطة الحملة الكاملة"
                                1 -> "اكتب الإعلان الآن"
                                2 -> "ولّد 5 هوكس قوية"
                                3 -> if (rewriteMode) "أعد الصياغة بذكاء" else "توليد السكربت الإعلاني"
                                else -> "توليد"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }

        // Dynamic Result Area
        item {
            when (activeSubMode) {
                0 -> when (val s = campaignState) {
                    is AiStructuredState.Idle -> Unit
                    is AiStructuredState.Loading -> AiShimmerLoadingCard("جارٍ تصميم خطة الحملة الكاملة...")
                    is AiStructuredState.Error -> AiErrorBanner(s.message)
                    is AiStructuredState.Success -> CampaignResultCard(
                        plan = s.data,
                        platform = selectedPlatform,
                        isSpeaking = isSpeaking,
                        onSpeak = {
                            if (isSpeaking) voicePlayer.stop()
                            else voicePlayer.speak(s.data.primaryAdCopy, speechRate)
                        },
                        onCopy = { ShareAndBitmapHelper.copyText(context, s.data.campaignName, s.data.toFormattedText()) },
                        onShare = { ShareAndBitmapHelper.shareText(context, s.data.campaignName, s.data.toFormattedText()) },
                        onSave = {
                            viewModel.saveAsset(
                                assetType = AssetType.CAMPAIGN,
                                platform = selectedPlatform,
                                title = s.data.campaignName,
                                content = s.data.toFormattedText(),
                            )
                        },
                    )
                }

                1 -> StreamingResultBlock(
                    state = copyState,
                    loadingTitle = "جارٍ كتابة الإعلان مباشرة...",
                    assetType = AssetType.COPY,
                    platform = selectedPlatform,
                    isSpeaking = isSpeaking,
                    onSpeak = { text ->
                        if (isSpeaking) voicePlayer.stop() else voicePlayer.speak(text, speechRate)
                    },
                    onSave = { title, text ->
                        viewModel.saveAsset(AssetType.COPY, selectedPlatform, title, text)
                    },
                )

                2 -> when (val s = hooksState) {
                    is AiStructuredState.Idle -> Unit
                    is AiStructuredState.Loading -> AiShimmerLoadingCard("جارٍ ابتكار 5 هوكس توقف التمرير...")
                    is AiStructuredState.Error -> AiErrorBanner(s.message)
                    is AiStructuredState.Success -> HooksResultCard(
                        pack = s.data,
                        onCopy = { ShareAndBitmapHelper.copyText(context, "هوكس إعلانية", s.data.toFormattedText()) },
                        onShare = { ShareAndBitmapHelper.shareText(context, "هوكس إعلانية", s.data.toFormattedText()) },
                        onSave = {
                            viewModel.saveAsset(
                                assetType = AssetType.HOOKS,
                                platform = selectedPlatform,
                                title = "هوكس A/B - ${inputOffer.take(28).ifBlank { selectedPlatform }}",
                                content = s.data.toFormattedText(),
                            )
                        },
                    )
                }

                3 -> StreamingResultBlock(
                    state = scriptState,
                    loadingTitle = if (rewriteMode) "جارٍ صقل النص الإعلاني..." else "جارٍ كتابة سكربت الفيديو...",
                    assetType = if (rewriteMode) AssetType.REWRITE else AssetType.SCRIPT,
                    platform = selectedPlatform,
                    isSpeaking = isSpeaking,
                    onSpeak = { text ->
                        if (isSpeaking) voicePlayer.stop() else voicePlayer.speak(text, speechRate)
                    },
                    onSave = { title, text ->
                        viewModel.saveAsset(
                            assetType = if (rewriteMode) AssetType.REWRITE else AssetType.SCRIPT,
                            platform = selectedPlatform,
                            title = title,
                            content = text,
                        )
                    },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CampaignResultCard(
    plan: CampaignPlan,
    platform: String,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "خطة الحملة • $platform",
                style = MaterialTheme.typography.labelMedium,
                color = cs.primary,
            )
            Text(
                text = plan.campaignName,
                style = MaterialTheme.typography.headlineSmall,
                color = cs.onSurface,
            )
            Text(
                text = "الزاوية الإبداعية: ${plan.coreAngle}",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.secondary,
            )
            HorizontalDivider(color = cs.outlineVariant)
            LabeledSection("الهدف والجمهور", "${plan.objective}\n${plan.targetAudience}")
            LabeledSection("توزيع الميزانية", plan.budgetSplit)
            LabeledSection("أقوى الهوكس", plan.hooks.mapIndexed { i, h -> "${i + 1}. $h" }.joinToString("\n"))
            LabeledSection("العناوين المقترحة", plan.headlines.joinToString("\n") { "• $it" })
            LabeledSection("النص الإعلاني الأساسي", plan.primaryAdCopy)
            LabeledSection("الدعوة لاتخاذ إجراء (CTA)", plan.cta)
            LabeledSection("خطة النشر", plan.postingSchedule.joinToString("\n") { "• $it" })
            LabeledSection("مؤشرات الأداء (KPIs)", plan.kpis.joinToString("\n") { "• $it" })
            HorizontalDivider(color = cs.outlineVariant)
            ResultActionBar(
                onCopy = onCopy,
                onShare = onShare,
                onSave = onSave,
                onSpeak = onSpeak,
                isSpeaking = isSpeaking,
            )
        }
    }
}

@Composable
private fun HooksResultCard(
    pack: HooksPack,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "حزمة هوكس A/B",
                style = MaterialTheme.typography.titleLarge,
                color = cs.primary,
            )
            Text(
                text = pack.summary,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            pack.hooks.forEachIndexed { idx, h ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "#${idx + 1} • ${h.angle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = h.bestPlatform,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.secondary,
                            )
                        }
                        Text(
                            text = "«${h.hookText}»",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = h.whyItWorks,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "💡 نصيحة الاختبار: ${pack.abTestTip}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            ResultActionBar(onCopy = onCopy, onShare = onShare, onSave = onSave)
        }
    }
}

@Composable
private fun StreamingResultBlock(
    state: AiTextState,
    loadingTitle: String,
    assetType: AssetType,
    platform: String,
    isSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onSave: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    when (state) {
        is AiTextState.Idle -> Unit
        is AiTextState.Loading -> AiShimmerLoadingCard(loadingTitle)
        is AiTextState.Error -> AiErrorBanner(state.message)
        is AiTextState.Streaming -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "جارٍ الكتابة الآن...",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.secondary,
                    )
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                    )
                }
            }
        }
        is AiTextState.Success -> {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${assetType.labelAr} • $platform",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                    )
                    Text(
                        text = state.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                    )
                    HorizontalDivider(color = cs.outlineVariant)
                    ResultActionBar(
                        onCopy = { ShareAndBitmapHelper.copyText(context, state.title, state.text) },
                        onShare = { ShareAndBitmapHelper.shareText(context, state.title, state.text) },
                        onSave = { onSave(state.title, state.text) },
                        onSpeak = { onSpeak(state.text) },
                        isSpeaking = isSpeaking,
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledSection(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
