package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiMusicState
import com.example.data.AssetType
import com.example.data.GeneratedMusicTrack
import com.example.data.LyriaModelOption
import com.example.data.MusicTrackPlayer
import com.example.data.ShareAndBitmapHelper
import com.example.ui.MulhimViewModel
import com.example.ui.components.AiErrorBanner

private val MUSIC_MOODS = listOf(
    "إعلان حماسي عصري" to "Upbeat energetic modern commercial pop jingle",
    "فاخر وهادئ" to "Luxury minimal cinematic ambient piano & strings",
    "إيقاع عربي حديث" to "Modern Arabic fusion with warm oud and crisp trap beat",
    "لو-فاي ناعم" to "Warm chill lo-fi hip-hop beat for coffee & lifestyle reels",
    "سينمائي ملهم" to "Epic inspiring orchestral trailer swell for brand launch",
    "إلكتروني تيك توك" to "Catchy electronic synth groove for fast TikTok ads",
)

private val QUICK_STEM_EDITS = listOf(
    "ارفع الحماس والإيقاع في الكورس" to "Increase energy and punchy rhythm during the chorus",
    "أضف عود شرقي دافئ" to "Add a warm modern Arabic oud melody layer",
    "خفف الطبول واجعلها أنعم" to "Remove heavy drums and soften the groove",
    "خاتمة هادئة مع صعود فاخر" to "Make the ending smooth and atmospheric with a luxury fade",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicStudioSection(
    viewModel: MulhimViewModel,
    musicPlayer: MusicTrackPlayer,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val selectedModel by viewModel.selectedMusicModel.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()

    var promptText by remember { mutableStateOf("") }
    var editInstruction by remember { mutableStateOf("") }
    var selectedMoodHint by remember { mutableStateOf<String?>(null) }
    var preferWav by remember { mutableStateOf(true) }
    var instrumentalOnly by remember { mutableStateOf(true) }
    var refAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var refAudioMime by remember { mutableStateOf<String?>(null) }
    var refAudioLabel by remember { mutableStateOf<String?>(null) }
    var refImageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = ShareAndBitmapHelper.readAudioReference(context, uri)
            if (result != null) {
                refAudioBytes = result.first
                refAudioMime = result.second
                refAudioLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "مرجع صوتي"
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            refImageBitmap = ShareAndBitmapHelper.decodeScaledBitmap(context, uri)
        }
    }

    // Auto-load newly generated track into MediaPlayer
    LaunchedEffect((musicState as? AiMusicState.Success)?.track?.id) {
        val track = (musicState as? AiMusicState.Success)?.track ?: return@LaunchedEffect
        musicPlayer.loadAndPlay(
            trackId = track.id,
            bytes = track.audioBytes,
            fileExt = track.fileExt,
            autoPlay = false,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Model Picker Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = cs.primary)
                    Text(
                        text = "اختر محرك الموسيقى (Lyria)",
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.onSurface,
                    )
                }

                LyriaModelOption.entries.forEach { option ->
                    val active = selectedModel == option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) cs.primaryContainer.copy(alpha = 0.65f) else cs.surface,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) cs.primary else cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectMusicModel(option) }
                            .testTag("music_model_${option.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = option.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) cs.onPrimaryContainer else cs.onSurface,
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) cs.primary else cs.secondaryContainer,
                                ) {
                                    Text(
                                        text = option.badgeAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) cs.onPrimary else cs.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = option.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Prompt & Options Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainer,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("اوصف الموسيقى أو الجنجل الإعلاني") },
                    placeholder = { Text("مثال: موسيقى إعلان قهوة مختصة صباحية، إيقاع دافئ مع عود عصري وبيانو...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_prompt_input"),
                )

                Text(
                    text = "أجواء جاهزة سريعة",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MUSIC_MOODS.forEach { (labelAr, promptEn) ->
                        FilterChip(
                            selected = selectedMoodHint == labelAr,
                            onClick = {
                                selectedMoodHint = labelAr
                                promptText = if (promptText.isBlank()) promptEn else "$promptText, $promptEn"
                            },
                            label = { Text(labelAr, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                // Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("موسيقى بدون غناء (Instrumental)", style = MaterialTheme.typography.labelLarge)
                        Text("أنسب لخلفيات الإعلانات والتعليق الصوتي", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                    Switch(
                        checked = instrumentalOnly,
                        onCheckedChange = { instrumentalOnly = it },
                    )
                }

                if (selectedModel == LyriaModelOption.LYRIA_4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("جودة استوديو WAV (48 kHz)", style = MaterialTheme.typography.labelLarge)
                            Text("ملف غير مضغوط مثالي للمونتاج وتعديل الطبقات", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferWav,
                            onCheckedChange = { preferWav = it },
                        )
                    }

                    // Audio reference picker (lyria-4)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.testTag("music_ref_audio_button"),
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(refAudioLabel ?: "إرفاق مرجع صوتي (اختياري)")
                        }
                        if (refAudioBytes != null) {
                            IconButton(
                                onClick = {
                                    refAudioBytes = null
                                    refAudioMime = null
                                    refAudioLabel = null
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "إزالة المرجع الصوتي")
                            }
                        }
                    }
                }

                if (selectedModel == LyriaModelOption.LYRIA_3_5) {
                    val bmp = refImageBitmap
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("music_ref_image_button"),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (bmp != null) "تغيير الصورة" else "اختر صورة لتحويلها لأغنية")
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "صورة مرجعية للموسيقى",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            IconButton(onClick = { refImageBitmap = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "إزالة الصورة")
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.generateMusic(
                            prompt = promptText,
                            preferWav = preferWav,
                            instrumentalOnly = instrumentalOnly,
                            referenceAudioBytes = refAudioBytes,
                            referenceAudioMime = refAudioMime,
                            referenceImage = refImageBitmap,
                            isMultiTurnEdit = false,
                        )
                    },
                    enabled = musicState !is AiMusicState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_music_button"),
                ) {
                    if (musicState is AiMusicState.Loading) {
                        CircularProgressIndicator(
                            color = cs.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("جارٍ الإنتاج الصوتي...")
                    } else {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (selectedModel) {
                                LyriaModelOption.LYRIA_4 -> "تأليف أغنية إعلانية (Lyria 4)"
                                LyriaModelOption.LYRIA_3_5 -> "توليد أغنية من الصورة (Lyria 3.5)"
                                LyriaModelOption.LYRIA_3_CLIP -> "توليد مقطع 30 ثانية (Clip)"
                            }
                        )
                    }
                }
            }
        }

        // State Rendering
        when (val state = musicState) {
            AiMusicState.Idle -> Unit
            is AiMusicState.Loading -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = cs.secondary, modifier = Modifier.size(24.dp))
                        Column {
                            Text(state.statusLabel, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text("قد يستغرق إنتاج الصوت حتى دقيقة حسب طول المقطع", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            is AiMusicState.Error -> {
                AiErrorBanner(
                    message = state.message,
                    onRetry = {
                        viewModel.generateMusic(
                            prompt = promptText,
                            preferWav = preferWav,
                            instrumentalOnly = instrumentalOnly,
                            referenceAudioBytes = refAudioBytes,
                            referenceAudioMime = refAudioMime,
                            referenceImage = refImageBitmap,
                        )
                    },
                )
            }
            is AiMusicState.Success -> {
                MusicResultPlayerCard(
                    track = state.track,
                    musicPlayer = musicPlayer,
                    onShare = {
                        ShareAndBitmapHelper.shareAudioBytes(
                            context = context,
                            bytes = state.track.audioBytes,
                            mimeType = state.track.mimeType,
                            fileExt = state.track.fileExt,
                            caption = "موسيقى إعلانية من استوديو مُلهِم (${state.track.modelId})",
                        )
                    },
                    onSavePlan = {
                        viewModel.saveAsset(
                            assetType = AssetType.MUSIC,
                            platform = state.track.modelId,
                            title = "موسيقى: ${state.track.prompt.take(36)}",
                            content = buildString {
                                appendLine("النموذج: ${state.track.modelId} (${state.track.mimeType})")
                                appendLine("الوصف: ${state.track.prompt}")
                                if (state.track.lyricsOrPlan.isNotBlank()) {
                                    appendLine()
                                    appendLine("خطة الأغنية / الكلمات:")
                                    appendLine(state.track.lyricsOrPlan)
                                }
                            }.trim(),
                        )
                    },
                    onNewSession = {
                        musicPlayer.stop()
                        viewModel.startNewMusicSession()
                    },
                )

                // Multi-turn song / stem editing panel (Lyria 4)
                if (state.supportsMultiTurnEdit) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "تعديل متعدد الجولات والطبقات (Stem Edit • جولة ${state.historyCount})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.primary,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QUICK_STEM_EDITS.forEach { (label, instr) ->
                                    SuggestionChip(
                                        onClick = { editInstruction = instr },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = editInstruction,
                                onValueChange = { editInstruction = it },
                                placeholder = { Text("مثال: أضف إيقاع طبول إلكتروني في الثانية 20 أو أطل الخاتمة...") },
                                minLines = 1,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_edit_input"),
                            )

                            OutlinedButton(
                                onClick = {
                                    viewModel.generateMusic(
                                        prompt = editInstruction,
                                        preferWav = preferWav,
                                        instrumentalOnly = instrumentalOnly,
                                        isMultiTurnEdit = true,
                                    )
                                    editInstruction = ""
                                },
                                enabled = editInstruction.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_music_edit_button"),
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تطبيق التعديل على المقطع الحالي")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicResultPlayerCard(
    track: GeneratedMusicTrack,
    musicPlayer: MusicTrackPlayer,
    onShare: () -> Unit,
    onSavePlan: () -> Unit,
    onNewSession: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isPlaying by musicPlayer.isPlaying.collectAsStateWithLifecycle()
    val positionMs by musicPlayer.positionMs.collectAsStateWithLifecycle()
    val durationMs by musicPlayer.durationMs.collectAsStateWithLifecycle()
    val isLooping by musicPlayer.isLooping.collectAsStateWithLifecycle()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "المقطع جاهز للاستماع 🎧",
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurface,
                    )
                    Text(
                        text = "${track.modelId} • ${track.fileExt.uppercase()} • ${(track.audioBytes.size / 1024)} KB • نسخة ${track.turnNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.secondary,
                    )
                }
                IconButton(onClick = onNewSession) {
                    Icon(Icons.Filled.Refresh, contentDescription = "مقطع جديد", tint = cs.onSurfaceVariant)
                }
            }

            // Playback row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = {
                        musicPlayer.loadAndPlay(track.id, track.audioBytes, track.fileExt, autoPlay = true)
                    },
                    shape = CircleShape,
                    color = cs.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("music_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = cs.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    val safeDuration = durationMs.coerceAtLeast(1)
                    Slider(
                        value = positionMs.coerceIn(0, safeDuration).toFloat(),
                        onValueChange = { musicPlayer.seekTo(it.toInt()) },
                        valueRange = 0f..safeDuration.toFloat(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatMillis(positionMs), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(formatMillis(durationMs), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }

                IconButton(
                    onClick = { musicPlayer.toggleLoop() },
                    modifier = Modifier.testTag("music_loop_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "تكرار المقطع",
                        tint = if (isLooping) cs.primary else cs.onSurfaceVariant,
                    )
                }
            }

            if (track.lyricsOrPlan.isNotBlank()) {
                HorizontalDivider(color = cs.outlineVariant)
                Text("خطة اللحن / الكلمات:", style = MaterialTheme.typography.labelLarge, color = cs.primary)
                Text(track.lyricsOrPlan, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_share_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة ${track.fileExt.uppercase()}")
                }
                Button(
                    onClick = onSavePlan,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.secondary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("music_save_button"),
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حفظ الوصف")
                }
            }
        }
    }
}

private fun formatMillis(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
