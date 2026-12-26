package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AdAsset
import com.example.data.BrandProfile
import com.example.data.DataUiState
import com.example.ui.MulhimViewModel
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.MulhimLogoMark
import com.example.ui.components.SectionHeaderRow

private data class AiToolCardSpec(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
fun StudioHomeScreen(
    viewModel: MulhimViewModel,
    brandsState: DataUiState<List<BrandProfile>>,
    assetsState: DataUiState<List<AdAsset>>,
    userName: String?,
) {
    val cs = MaterialTheme.colorScheme
    val activeBrand = (brandsState as? DataUiState.Success)?.data?.let { list ->
        list.firstOrNull { it.activeFlag } ?: list.firstOrNull()
    }
    val recentAssets = (assetsState as? DataUiState.Success)?.data?.take(3).orEmpty()
    val totalSaved = (assetsState as? DataUiState.Success)?.data?.size ?: 0

    val tools = listOf(
        AiToolCardSpec(
            title = "مهندس الحملات",
            subtitle = "خطة إعلانية كاملة (هوكس، ميزانية، جدول نشر)",
            badge = "JSON",
            icon = Icons.Filled.Campaign,
            accentColor = cs.primary,
            testTag = "tool_campaign_card",
            onClick = { viewModel.openLabMode(0) },
        ),
        AiToolCardSpec(
            title = "كاتب الإعلانات",
            subtitle = "نسخ إعلانية فورية بأسلوب AIDA و PAS",
            badge = "مباشر",
            icon = Icons.Filled.EditNote,
            accentColor = cs.secondary,
            testTag = "tool_copy_card",
            onClick = { viewModel.openLabMode(1) },
        ),
        AiToolCardSpec(
            title = "توليد صور إعلانية",
            subtitle = "صمّم إعلانك أو طوّر صورة منتجك بالـ AI",
            badge = "Nano Banana",
            icon = Icons.Filled.Brush,
            accentColor = cs.tertiary,
            testTag = "tool_visual_card",
            onClick = { viewModel.openVisualMode(0) },
        ),
        AiToolCardSpec(
            title = "محلل الإعلانات",
            subtitle = "ارفع صورة منتج أو إعلان لتحليل وتقييم /100",
            badge = "رؤية AI",
            icon = Icons.Filled.ImageSearch,
            accentColor = Color(0xFF60A5FA),
            testTag = "tool_audit_card",
            onClick = { viewModel.openVisualMode(2) },
        ),
        AiToolCardSpec(
            title = "هوكس و A/B",
            subtitle = "5 افتتاحيات توقف التمرير لكل منصة",
            badge = "اختبار",
            icon = Icons.Filled.Bolt,
            accentColor = Color(0xFFF59E0B),
            testTag = "tool_hooks_card",
            onClick = { viewModel.openLabMode(2) },
        ),
        AiToolCardSpec(
            title = "سكربت وصوت",
            subtitle = "فيديو ريلز/تيك توك مع تعليق صوتي عربي",
            badge = "TTS",
            icon = Icons.Filled.RecordVoiceOver,
            accentColor = Color(0xFFA78BFA),
            testTag = "tool_script_card",
            onClick = { viewModel.openLabMode(3) },
        ),
        AiToolCardSpec(
            title = "موسيقى الإعلانات",
            subtitle = "أغاني كاملة، صورة لأغنية، ولوب 30 ثانية",
            badge = "Lyria 4",
            icon = Icons.Filled.MusicNote,
            accentColor = Color(0xFFEC4899),
            testTag = "tool_music_card",
            onClick = { viewModel.openVisualMode(3) },
        ),
        AiToolCardSpec(
            title = "مستشار ملهم الذكي",
            subtitle = "4 نماذج Gemini (Carbon/Neon/Helium/Flash)",
            badge = "أدوار AI",
            icon = Icons.Filled.ChatBubble,
            accentColor = Color(0xFF10B981),
            testTag = "tool_chat_card",
            onClick = { viewModel.openTab(3) },
        ),
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mulhim_hero)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Header with Mulhim Logo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MulhimLogoMark(sizeDp = 44)
                    Column {
                        Text(
                            text = "مُلهِم",
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.primary,
                        )
                        Text(
                            text = if (!userName.isNullOrBlank()) "أهلاً ${userName.substringBefore(" ")} ✨" else "مساعدك الإبداعي جاهز",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    onClick = { viewModel.openTab(3) },
                    shape = RoundedCornerShape(50),
                    color = cs.primaryContainer,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("home_open_chat_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubble,
                            contentDescription = "فتح المستشار",
                            tint = cs.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "اسأل ملهم",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary,
                        )
                    }
                }
            }
        }

        // Cinematic Hero Banner with Brand Identity Overlay
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_mulhim_hero,
                        contentDescription = "استوديو ملهم للذكاء الاصطناعي",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 8.5f),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE080C18),
                                        Color(0xAA0D1329),
                                        Color(0x33080C18),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = cs.primary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = activeBrand?.let { "البراند النشط: ${it.name}" } ?: "ابدأ ببناء هوية براندك",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = activeBrand?.slogan?.ifBlank { activeBrand.industry }
                                ?: "كل قوى الذكاء الاصطناعي لإعلاناتك",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "$totalSaved أصل محفوظ",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD5DDF0),
                            )
                            Text(
                                text = "• 8 أدوات AI متكاملة",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.secondary,
                            )
                        }
                    }
                }
            }
        }

        // Active Brand CTA Strip if user hasn't created a brand yet
        if (activeBrand == null) {
            item {
                Surface(
                    onClick = { viewModel.openTab(4) },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_brand_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "أنشئ هوية براندك بالذكاء الاصطناعي",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = "سيستخدم ملهم صوت براندك ولهجتك تلقائياً في كل إعلان",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "فتح",
                            tint = cs.primary,
                        )
                    }
                }
            }
        }

        // AI Superpowers Grid (2 columns)
        item {
            SectionHeaderRow(title = "أدوات ملهم بالذكاء الاصطناعي")
        }

        items(tools.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { spec ->
                    ToolLaunchCard(
                        spec = spec,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Quick Strategist Prompt Chips
        item {
            SectionHeaderRow(
                title = "اختصارات سريعة للمستشار",
                trailing = {
                    TextButton(onClick = { viewModel.openTab(3) }) {
                        Text("المحادثة")
                    }
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickIdeas = listOf(
                    "اعطني خطة محتوى 7 أيام لزيادة المبيعات",
                    "كيف أكتب عرض لا يُقاوم يضاعف التحويل؟",
                    "اقترح 3 أفكار ريلز ترند تناسب براندي",
                )
                quickIdeas.forEach { idea ->
                    Surface(
                        onClick = {
                            viewModel.openTab(3)
                            viewModel.sendChatMessage(idea)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainer,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = idea,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "تشغيل",
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Recent Saved Assets
        item {
            SectionHeaderRow(
                title = "أحدث إبداعاتك المحفوظة",
                trailing = {
                    TextButton(onClick = { viewModel.openTab(4) }) {
                        Text("عرض الكل")
                    }
                },
            )
        }

        if (recentAssets.isEmpty()) {
            item {
                EmptyStudioCard(
                    title = "مكتبتك بانتظار أول حملة",
                    subtitle = "جرّب مهندس الحملات أو كاتب الإعلانات واحفظ أفضل النتائج هنا للرجوع إليها في أي وقت.",
                )
            }
        } else {
            items(recentAssets, key = { it.id }) { asset ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openTab(4) },
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (asset.pinned) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "مثبّت",
                                        tint = cs.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = asset.typeEnum.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.secondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (asset.platform.isNotBlank()) {
                                Text(
                                    text = asset.platform,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = asset.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = asset.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ToolLaunchCard(
    spec: AiToolCardSpec,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = spec.onClick,
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.28f)),
        modifier = modifier
            .height(152.dp)
            .testTag(spec.testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(spec.accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = spec.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = spec.accentColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = spec.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = spec.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
