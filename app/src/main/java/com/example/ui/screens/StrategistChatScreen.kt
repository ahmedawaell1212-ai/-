package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ArabicVoicePlayer
import com.example.data.AssetType
import com.example.data.ChatMessage
import com.example.data.ChatModelTier
import com.example.data.ChatRolePreset
import com.example.data.ShareAndBitmapHelper
import com.example.ui.MulhimViewModel
import com.example.ui.components.MulhimLogoMark

@Composable
fun StrategistChatScreen(
    viewModel: MulhimViewModel,
    voicePlayer: ArabicVoicePlayer,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isBusy by viewModel.isChatBusy.collectAsStateWithLifecycle()
    val isSpeaking by voicePlayer.isSpeaking.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedChatModel.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedChatRole.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedBitmap = ShareAndBitmapHelper.decodeScaledBitmap(context, uri)
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
    ) {
        // Header bar + role & model selectors
        Surface(
            color = cs.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        MulhimLogoMark(sizeDp = 38)
                        Column {
                            Text(
                                text = "مستشار ملهم • ${selectedRole.labelAr}",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = viewModel.activeBrand?.let {
                                    "${selectedModel.labelAr} • براند: ${it.name}"
                                } ?: "${selectedModel.labelAr} • ${selectedModel.subtitleAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.secondary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.clearChat() },
                        modifier = Modifier.testTag("clear_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "بدء محادثة جديدة",
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }

                // Role system-instruction selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    ChatRolePreset.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { viewModel.selectChatRole(role) },
                            label = { Text(role.labelAr, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primaryContainer,
                                selectedLabelColor = cs.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("chat_role_${role.name.lowercase()}"),
                        )
                    }
                }

                // 4 Gemini model selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = cs.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    ChatModelTier.entries.forEach { tier ->
                        FilterChip(
                            selected = selectedModel == tier,
                            onClick = { viewModel.selectChatModel(tier) },
                            label = { Text(tier.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.secondaryContainer,
                                selectedLabelColor = cs.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("chat_model_${tier.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    isSpeaking = isSpeaking,
                    onCopy = { ShareAndBitmapHelper.copyText(context, "رد ملهم", msg.text) },
                    onSave = {
                        viewModel.saveAsset(
                            assetType = AssetType.CHAT_NOTE,
                            platform = "${msg.roleLabel.ifBlank { "مستشار ملهم" }} • ${msg.modelBadge}",
                            title = msg.text.lineSequence().firstOrNull()?.take(48) ?: "استشارة براند",
                            content = msg.text,
                        )
                    },
                    onSpeak = {
                        if (isSpeaking) voicePlayer.stop() else voicePlayer.speak(msg.text)
                    },
                )
            }
        }

        // Starter prompt chips tailored to selected role
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selectedRole.starterPrompts.forEach { chip ->
                SuggestionChip(
                    onClick = {
                        if (!isBusy) viewModel.sendChatMessage(chip)
                    },
                    label = { Text(chip, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }

        // Attachment preview
        val previewBmp = attachedBitmap
        if (previewBmp != null) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = "صورة مرفقة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Text("تم إرفاق صورة للتحليل", style = MaterialTheme.typography.labelMedium, color = cs.secondary)
                IconButton(onClick = { attachedBitmap = null }) {
                    Icon(Icons.Filled.Close, contentDescription = "إزالة الصورة", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Composer Bar
        Surface(
            color = cs.surfaceContainer,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("chat_attach_image_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "إرفاق صورة",
                        tint = cs.secondary,
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("اسأل ${selectedRole.labelAr}...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input"),
                )
                Surface(
                    onClick = {
                        if (!isBusy && (input.isNotBlank() || attachedBitmap != null)) {
                            viewModel.sendChatMessage(input, attachedBitmap)
                            input = ""
                            attachedBitmap = null
                        }
                    },
                    shape = CircleShape,
                    color = if (!isBusy && (input.isNotBlank() || attachedBitmap != null)) cs.primary else cs.surfaceContainerHighest,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = cs.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال",
                                tint = if (input.isNotBlank() || attachedBitmap != null) cs.onPrimary else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onSpeak: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp,
            ),
            color = if (message.isUser) cs.primaryContainer else cs.surfaceContainer,
            border = if (message.isUser) null else BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!message.isUser && (message.roleLabel.isNotBlank() || message.modelBadge.isNotBlank())) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (message.roleLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.primaryContainer.copy(alpha = 0.55f),
                            ) {
                                Text(
                                    text = message.roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (message.modelBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = cs.secondaryContainer.copy(alpha = 0.55f),
                            ) {
                                Text(
                                    text = message.modelBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                if (message.attachmentBitmap != null) {
                    Image(
                        bitmap = message.attachmentBitmap.asImageBitmap(),
                        contentDescription = "صورة مرسلة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                }
                if (message.isStreaming && message.text.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            color = cs.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            "يفكر عبر ${message.modelBadge.ifBlank { "Gemini" }}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isUser) cs.onPrimaryContainer else cs.onSurface,
                    )
                }

                if (!message.isUser && !message.isStreaming && message.text.isNotBlank() && !message.id.startsWith("welcome")) {
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = onSpeak) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                contentDescription = "قراءة صوتية",
                                tint = cs.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "نسخ",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onSave) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = "حفظ بالمكتبة",
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
