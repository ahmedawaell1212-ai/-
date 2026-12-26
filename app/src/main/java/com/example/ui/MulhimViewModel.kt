package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdAsset
import com.example.data.AdAuditResult
import com.example.data.AiImageState
import com.example.data.AiMusicState
import com.example.data.AiStructuredState
import com.example.data.AiTextState
import com.example.data.AssetType
import com.example.data.BrandProfile
import com.example.data.CampaignPlan
import com.example.data.ChatMessage
import com.example.data.ChatModelTier
import com.example.data.ChatRolePreset
import com.example.data.DataUiState
import com.example.data.GeneratedBrandIdentity
import com.example.data.HooksPack
import com.example.data.LyriaModelOption
import com.example.data.MulhimAiEngine
import com.example.data.MulhimStore
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MulhimViewModel"

class MulhimViewModel(
    private val store: MulhimStore,
    val isGuest: Boolean = false,
    private val aiEngine: MulhimAiEngine = MulhimAiEngine(),
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    // --- Real-Time Streams (Cloud Firestore when signed in, Local Vault in Guest Mode) ---
    val brandsState: StateFlow<DataUiState<List<BrandProfile>>> =
        store.observeBrands()
            .map<List<BrandProfile>, DataUiState<List<BrandProfile>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(DataUiState.Error((fsErr ?: error).message ?: "تعذر تحميل ملفات البراند"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val assetsState: StateFlow<DataUiState<List<AdAsset>>> =
        store.observeAssets()
            .map<List<AdAsset>, DataUiState<List<AdAsset>>> { DataUiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(DataUiState.Error((fsErr ?: error).message ?: "تعذر تحميل مكتبة الإعلانات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val activeBrand: BrandProfile?
        get() = (brandsState.value as? DataUiState.Success)?.data?.let { list ->
            list.firstOrNull { it.activeFlag } ?: list.firstOrNull()
        }

    // --- Navigation / Deep-link helpers ---
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _labSubMode = MutableStateFlow(0)
    val labSubMode: StateFlow<Int> = _labSubMode.asStateFlow()

    private val _visualSubMode = MutableStateFlow(0)
    val visualSubMode: StateFlow<Int> = _visualSubMode.asStateFlow()

    fun openTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    fun openLabMode(subMode: Int) {
        _labSubMode.value = subMode
        _selectedTab.value = 1
    }

    fun openVisualMode(subMode: Int) {
        _visualSubMode.value = subMode
        _selectedTab.value = 2
    }

    // --- AI Lab States ---
    private val _campaignState = MutableStateFlow<AiStructuredState<CampaignPlan>>(AiStructuredState.Idle)
    val campaignState: StateFlow<AiStructuredState<CampaignPlan>> = _campaignState.asStateFlow()

    private val _copyState = MutableStateFlow<AiTextState>(AiTextState.Idle)
    val copyState: StateFlow<AiTextState> = _copyState.asStateFlow()

    private val _hooksState = MutableStateFlow<AiStructuredState<HooksPack>>(AiStructuredState.Idle)
    val hooksState: StateFlow<AiStructuredState<HooksPack>> = _hooksState.asStateFlow()

    private val _scriptState = MutableStateFlow<AiTextState>(AiTextState.Idle)
    val scriptState: StateFlow<AiTextState> = _scriptState.asStateFlow()

    private val _brandGenState = MutableStateFlow<AiStructuredState<GeneratedBrandIdentity>>(AiStructuredState.Idle)
    val brandGenState: StateFlow<AiStructuredState<GeneratedBrandIdentity>> = _brandGenState.asStateFlow()

    // --- Visual Studio States ---
    private val _imageGenState = MutableStateFlow<AiImageState>(AiImageState.Idle)
    val imageGenState: StateFlow<AiImageState> = _imageGenState.asStateFlow()

    private val _enhancedPrompt = MutableStateFlow("")
    val enhancedPrompt: StateFlow<String> = _enhancedPrompt.asStateFlow()

    private val _isEnhancingPrompt = MutableStateFlow(false)
    val isEnhancingPrompt: StateFlow<Boolean> = _isEnhancingPrompt.asStateFlow()

    private val _auditState = MutableStateFlow<AiStructuredState<AdAuditResult>>(AiStructuredState.Idle)
    val auditState: StateFlow<AiStructuredState<AdAuditResult>> = _auditState.asStateFlow()

    // --- Music Studio State (Lyria 4 / 3.5 / 3 Clip) ---
    private val _selectedMusicModel = MutableStateFlow(LyriaModelOption.LYRIA_4)
    val selectedMusicModel: StateFlow<LyriaModelOption> = _selectedMusicModel.asStateFlow()

    private val _musicState = MutableStateFlow<AiMusicState>(AiMusicState.Idle)
    val musicState: StateFlow<AiMusicState> = _musicState.asStateFlow()

    private val musicHistory = mutableListOf<Content>()
    private var musicTurnCount = 0

    // --- Chat State (4 Gemini Tiers + Role System Instructions) ---
    private val _selectedChatModel = MutableStateFlow(ChatModelTier.HELIUM)
    val selectedChatModel: StateFlow<ChatModelTier> = _selectedChatModel.asStateFlow()

    private val _selectedChatRole = MutableStateFlow(ChatRolePreset.CREATIVE_DIRECTOR)
    val selectedChatRole: StateFlow<ChatRolePreset> = _selectedChatRole.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "أهلاً بك في «ملهم» ✨\nأنا مستشارك الإبداعي لبناء البراند وصناعة الإعلانات. اختر دوري ونموذج الذكاء الاصطناعي بالأسفل (Carbon للتفكير العميق، Neon للمهام المعقدة، Helium للعام، أو Flash-Lite للسرعة)، وأرفق صوراً إن أردت.",
                modelBadge = ChatModelTier.HELIUM.shortLabel,
                roleLabel = ChatRolePreset.CREATIVE_DIRECTOR.labelAr,
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatBusy = MutableStateFlow(false)
    val isChatBusy: StateFlow<Boolean> = _isChatBusy.asStateFlow()

    // --- 1. Campaign Plan (Structured JSON) ---
    fun generateCampaign(
        productOrOffer: String,
        platform: String,
        objective: String,
        budgetLabel: String,
        dialect: String,
    ) {
        if (productOrOffer.isBlank()) {
            _toastMessage.tryEmit("اكتب وصف المنتج أو العرض أولاً")
            return
        }
        viewModelScope.launch {
            _campaignState.value = AiStructuredState.Loading
            try {
                val plan = aiEngine.generateCampaignPlan(
                    brand = activeBrand,
                    productOrOffer = productOrOffer,
                    platform = platform,
                    objective = objective,
                    budgetLabel = budgetLabel,
                    dialect = dialect,
                )
                _campaignState.value = AiStructuredState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                _campaignState.value = AiStructuredState.Error("انتهت مهلة التوليد. حاول مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Campaign generation failed", e)
                _campaignState.value = AiStructuredState.Error(e.localizedMessage ?: "تعذر إنشاء الحملة.")
            }
        }
    }

    // 2. Streaming Ad Copywriter
    fun generateAdCopy(
        offer: String,
        platform: String,
        formula: String,
        dialect: String,
        ctaGoal: String,
    ) {
        if (offer.isBlank()) {
            _toastMessage.tryEmit("اكتب تفاصيل المنتج أو العرض أولاً")
            return
        }
        val brandCtx = activeBrand?.toPromptContext() ?: "براند عربي حديث"
        val prompt = buildString {
            appendLine("اكتب إعلاناً عالي التحويل لمنصة $platform باستخدام أسلوب $formula باللهجة $dialect.")
            appendLine("بيانات البراند:\n$brandCtx")
            appendLine("المنتج أو العرض: $offer")
            appendLine("الهدف / CTA: $ctaGoal")
            appendLine("قدّم: (1) عنوان جذاب، (2) النص الإعلاني المقنع جاهز للنشر، (3) دعوة واضحة لاتخاذ إجراء، (4) 5 هاشتاجات مناسبة.")
        }
        viewModelScope.launch {
            _copyState.value = AiTextState.Loading
            try {
                val result = aiEngine.streamText(prompt) { partial ->
                    _copyState.value = AiTextState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _copyState.value = AiTextState.Success(result, "إعلان $platform - ${offer.take(30)}")
                } else {
                    _copyState.value = AiTextState.Error("لم يُرجِع النموذج نصاً. حاول مرة أخرى.")
                }
            } catch (e: TimeoutCancellationException) {
                _copyState.value = AiTextState.Error("انتهت المهلة أثناء كتابة الإعلان. حاول مجدداً.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ad copy failed", e)
                _copyState.value = AiTextState.Error(e.localizedMessage ?: "فشل توليد النص الإعلاني.")
            }
        }
    }

    // 3. Structured JSON Hooks & A/B Lab
    fun generateHooks(topic: String, platform: String, dialect: String) {
        if (topic.isBlank()) {
            _toastMessage.tryEmit("اكتب موضوع الإعلان أولاً")
            return
        }
        viewModelScope.launch {
            _hooksState.value = AiStructuredState.Loading
            try {
                val pack = aiEngine.generateHooksPack(activeBrand, topic, platform, dialect)
                _hooksState.value = AiStructuredState.Success(pack)
            } catch (e: TimeoutCancellationException) {
                _hooksState.value = AiStructuredState.Error("انتهت المهلة أثناء توليد الهوكس.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Hooks generation failed", e)
                _hooksState.value = AiStructuredState.Error(e.localizedMessage ?: "تعذر إنشاء الهوكس.")
            }
        }
    }

    // 4. Video Script & Voiceover OR Brand Voice Rewrite (Streaming)
    fun generateVideoScript(
        topic: String,
        durationSeconds: Int,
        platform: String,
        dialect: String,
    ) {
        if (topic.isBlank()) {
            _toastMessage.tryEmit("اكتب فكرة الفيديو أولاً")
            return
        }
        val brandCtx = activeBrand?.toPromptContext() ?: "براند عربي طموح"
        val prompt = buildString {
            appendLine("اكتب سكربت فيديو إعلاني احترافي جاهز للتصوير والتعليق الصوتي مدته $durationSeconds ثانية لمنصة $platform باللهجة $dialect.")
            appendLine("بيانات البراند:\n$brandCtx")
            appendLine("الفكرة/العرض: $topic")
            appendLine("قسّم السكربت زمنياً إلى: الهوك (0-3 ث)، المشكلة/القيمة، عرض الحل/المنتج، والدعوة لاتخاذ إجراء (CTA) مع توضيح اللقطة البصرية والنص المنطوق.")
        }
        viewModelScope.launch {
            _scriptState.value = AiTextState.Loading
            try {
                val result = aiEngine.streamText(prompt) { partial ->
                    _scriptState.value = AiTextState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _scriptState.value = AiTextState.Success(result, "سكربت ${durationSeconds}ث - ${topic.take(28)}")
                } else {
                    _scriptState.value = AiTextState.Error("لم يتم توليد سكربت. حاول مرة أخرى.")
                }
            } catch (e: TimeoutCancellationException) {
                _scriptState.value = AiTextState.Error("انتهت مهلة توليد السكربت.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script generation failed", e)
                _scriptState.value = AiTextState.Error(e.localizedMessage ?: "تعذر إنشاء السكربت.")
            }
        }
    }

    fun rewriteCopy(draft: String, targetTone: String, dialect: String) {
        if (draft.isBlank()) {
            _toastMessage.tryEmit("ألصق المسودة أولاً لإعادة صياغتها")
            return
        }
        val brandCtx = activeBrand?.toPromptContext() ?: "براند عربي احترافي"
        val prompt = buildString {
            appendLine("أعد صياغة النص الإعلاني التالي بنبرة «$targetTone» وباللهجة «$dialect» ليصبح أقوى وأكثر إقناعاً وجاذبية.")
            appendLine("بيانات البراند:\n$brandCtx")
            appendLine("النص الأصلي:\n$draft")
            appendLine("قدّم نسختين محسّنتين فقط مع شرح سريع في سطر واحد لماذا كل نسخة أفضل.")
        }
        viewModelScope.launch {
            _scriptState.value = AiTextState.Loading
            try {
                val result = aiEngine.streamText(prompt) { partial ->
                    _scriptState.value = AiTextState.Streaming(partial)
                }
                if (result.isNotBlank()) {
                    _scriptState.value = AiTextState.Success(result, "إعادة صياغة: $targetTone")
                } else {
                    _scriptState.value = AiTextState.Error("لم يُرجِع النموذج صياغة جديدة.")
                }
            } catch (e: TimeoutCancellationException) {
                _scriptState.value = AiTextState.Error("انتهت مهلة إعادة الصياغة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Rewrite failed", e)
                _scriptState.value = AiTextState.Error(e.localizedMessage ?: "فشلت إعادة الصياغة.")
            }
        }
    }

    // 5. Visual Studio — Prompt Enhancer & Nano Banana 2.1 Generation / Editing
    fun enhancePrompt(arabicIdea: String, styleLabel: String) {
        if (arabicIdea.isBlank()) {
            _toastMessage.tryEmit("اكتب وصف الصورة أولاً")
            return
        }
        viewModelScope.launch {
            _isEnhancingPrompt.value = true
            try {
                val enhanced = aiEngine.enhanceVisualPrompt(arabicIdea, styleLabel, activeBrand)
                if (enhanced.isNotBlank()) {
                    _enhancedPrompt.value = enhanced
                    _toastMessage.tryEmit("تم تحسين البرومبت بالذكاء الاصطناعي")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt enhance failed", e)
                _toastMessage.tryEmit(e.localizedMessage ?: "تعذر تحسين البرومبت")
            } finally {
                _isEnhancingPrompt.value = false
            }
        }
    }

    fun generateVisual(
        userPrompt: String,
        styleLabel: String,
        aspectRatio: AspectRatio,
        referenceBitmap: Bitmap? = null,
    ) {
        if (userPrompt.isBlank()) {
            _toastMessage.tryEmit("أدخل وصف التصميم المطلوب أولاً")
            return
        }
        viewModelScope.launch {
            _imageGenState.value = AiImageState.Loading
            try {
                val finalPrompt = buildString {
                    if (referenceBitmap != null) {
                        append("Edit and transform this product photo into a luxury commercial advertisement. ")
                    } else {
                        append("Create a luxury high-converting commercial advertisement visual. ")
                    }
                    append("Direction: $userPrompt. Style: $styleLabel. No text or letters on the image.")
                }
                val bitmap = aiEngine.generateAdVisual(finalPrompt, aspectRatio, referenceBitmap)
                if (bitmap != null) {
                    _imageGenState.value = AiImageState.Success(bitmap, finalPrompt)
                } else {
                    _imageGenState.value = AiImageState.Error("لم يتم إرجاع صورة من النموذج. حاول مرة أخرى.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = AiImageState.Error("استغرق توليد الصورة أكثر من 60 ثانية. حاول بوصف أقصر.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = AiImageState.Error(
                    e.localizedMessage ?: "تعذر توليد الصورة. تحقق من تفعيل خطة Blaze لميزة توليد الصور."
                )
            }
        }
    }

    // 6. Multimodal Vision Ad & Product Analyzer
    fun analyzeImage(bitmap: Bitmap, contextNote: String) {
        viewModelScope.launch {
            _auditState.value = AiStructuredState.Loading
            try {
                val result = aiEngine.analyzeAdImage(bitmap, contextNote, activeBrand)
                _auditState.value = AiStructuredState.Success(result)
            } catch (e: TimeoutCancellationException) {
                _auditState.value = AiStructuredState.Error("انتهت مهلة تحليل الصورة.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image audit failed", e)
                _auditState.value = AiStructuredState.Error(e.localizedMessage ?: "فشل تحليل الصورة.")
            }
        }
    }

    // --- Music Generation & Multi-Turn Song/Stem Editing (Lyria) ---
    fun selectMusicModel(option: LyriaModelOption) {
        if (_selectedMusicModel.value != option) {
            _selectedMusicModel.value = option
            if (option != LyriaModelOption.LYRIA_4) {
                musicHistory.clear()
                musicTurnCount = 0
            }
        }
    }

    fun generateMusic(
        prompt: String,
        preferWav: Boolean,
        instrumentalOnly: Boolean,
        referenceAudioBytes: ByteArray? = null,
        referenceAudioMime: String? = null,
        referenceImage: Bitmap? = null,
        isMultiTurnEdit: Boolean = false,
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _toastMessage.tryEmit("اكتب وصف الموسيقى أو الجنجل الإعلاني أولاً")
            return
        }
        val option = _selectedMusicModel.value
        val useHistory = isMultiTurnEdit && option == LyriaModelOption.LYRIA_4 && musicHistory.isNotEmpty()
        val nextTurn = if (useHistory) musicTurnCount + 1 else 1
        val loadingMsg = when {
            useHistory -> "جارٍ تعديل المقطع الموسيقي (جولة $nextTurn)..."
            option == LyriaModelOption.LYRIA_4 -> "جارٍ تأليف وإنتاج الأغنية الكاملة عبر Lyria 4..."
            option == LyriaModelOption.LYRIA_3_5 -> "جارٍ تحويل الصورة والأجواء إلى أغنية عبر Lyria 3.5..."
            else -> "جارٍ توليد مقطع إعلاني سريع (30 ثانية)..."
        }
        viewModelScope.launch {
            _musicState.value = AiMusicState.Loading(loadingMsg)
            try {
                val output = aiEngine.generateMusic(
                    modelOption = option,
                    prompt = clean,
                    preferWav = preferWav,
                    brand = activeBrand,
                    instrumentalOnly = instrumentalOnly,
                    referenceAudioBytes = if (!useHistory) referenceAudioBytes else null,
                    referenceAudioMime = if (!useHistory) referenceAudioMime else null,
                    referenceImage = referenceImage,
                    previousHistory = if (useHistory) musicHistory.toList() else emptyList(),
                    turnNumber = nextTurn,
                )
                if (option == LyriaModelOption.LYRIA_4) {
                    if (!useHistory) musicHistory.clear()
                    musicHistory.add(output.userContent)
                    musicHistory.add(output.modelContent)
                    musicTurnCount = nextTurn
                } else {
                    musicHistory.clear()
                    musicTurnCount = 0
                }
                _musicState.value = AiMusicState.Success(
                    track = output.track,
                    supportsMultiTurnEdit = option == LyriaModelOption.LYRIA_4,
                    historyCount = musicTurnCount,
                )
            } catch (e: TimeoutCancellationException) {
                _musicState.value = AiMusicState.Error("استغرق إنتاج الموسيقى وقتاً أطول من المتوقع. جرّب وصفاً أقصر أو Lyria 3 Clip.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music generation failed", e)
                _musicState.value = AiMusicState.Error(
                    e.localizedMessage ?: "تعذر توليد الموسيقى من ${option.modelId}. تأكد من توفر النموذج في مشروع Firebase."
                )
            }
        }
    }

    fun startNewMusicSession() {
        musicHistory.clear()
        musicTurnCount = 0
        _musicState.value = AiMusicState.Idle
    }

    // 7. Multi-turn Streaming Brand Chat (4 Models + Role Presets)
    fun selectChatModel(tier: ChatModelTier) {
        _selectedChatModel.value = tier
    }

    fun selectChatRole(role: ChatRolePreset) {
        if (_selectedChatRole.value != role) {
            _selectedChatRole.value = role
            _selectedChatModel.value = role.recommendedModel
            _toastMessage.tryEmit("تم تفعيل دور «${role.labelAr}» مع نموذج ${role.recommendedModel.shortLabel}")
        }
    }

    fun sendChatMessage(text: String, attachmentBitmap: Bitmap? = null) {
        val clean = text.trim()
        if (clean.isEmpty() && attachmentBitmap == null) return
        if (_isChatBusy.value) return

        val modelTier = _selectedChatModel.value
        val rolePreset = _selectedChatRole.value
        val promptText = clean.ifEmpty { "حلل هذه الصورة من منظور التسويق وبناء البراند." }
        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "m_${System.currentTimeMillis() + 1}"

        _chatMessages.update {
            it + ChatMessage(id = userMsgId, isUser = true, text = promptText, attachmentBitmap = attachmentBitmap) +
                ChatMessage(
                    id = botMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = true,
                    modelBadge = modelTier.shortLabel,
                    roleLabel = rolePreset.labelAr,
                )
        }
        _isChatBusy.value = true

        viewModelScope.launch {
            try {
                val (reply, usedModelLabel) = aiEngine.sendChatMessageStream(
                    history = chatHistory.toList(),
                    brand = activeBrand,
                    userText = promptText,
                    modelTier = modelTier,
                    rolePreset = rolePreset,
                    attachedBitmap = attachmentBitmap,
                ) { partial ->
                    _chatMessages.update { list ->
                        list.map { if (it.id == botMsgId) it.copy(text = partial, isStreaming = true) else it }
                    }
                }
                if (reply.isNotBlank()) {
                    chatHistory.add(content("user") { text(promptText) })
                    chatHistory.add(content("model") { text(reply) })
                    _chatMessages.update { list ->
                        list.map {
                            if (it.id == botMsgId) {
                                it.copy(text = reply, isStreaming = false, modelBadge = usedModelLabel, roleLabel = rolePreset.labelAr)
                            } else it
                        }
                    }
                } else {
                    _chatMessages.update { list ->
                        list.map {
                            if (it.id == botMsgId) it.copy(text = "لم أستطع تكوين رد، يرجى المحاولة مرة أخرى.", isStreaming = false)
                            else it
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatMessages.update { list ->
                    list.map {
                        if (it.id == botMsgId) it.copy(text = "انتهت مهلة الاتصال، حاول مرة أخرى أو اختر Flash-Lite للسرعة.", isStreaming = false)
                        else it
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatMessages.update { list ->
                    list.map {
                        if (it.id == botMsgId) it.copy(
                            text = "حدث خطأ: ${e.localizedMessage ?: "تعذر الاتصال بالمساعد"}",
                            isStreaming = false
                        )
                        else it
                    }
                }
            } finally {
                _isChatBusy.value = false
            }
        }
    }

    fun clearChat() {
        chatHistory.clear()
        val role = _selectedChatRole.value
        val model = _selectedChatModel.value
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                isUser = false,
                text = "تم بدء جلسة جديدة بدور «${role.labelAr}» ونموذج ${model.labelAr} ✨\nما التحدي الإعلاني الذي نعمل عليه الآن؟",
                modelBadge = model.shortLabel,
                roleLabel = role.labelAr,
            )
        )
    }

    // 8. AI Brand Identity Generator
    fun generateBrandIdentity(
        brandName: String,
        industry: String,
        ideaBrief: String,
        dialect: String,
    ) {
        if (brandName.isBlank() || industry.isBlank()) {
            _toastMessage.tryEmit("أدخل اسم البراند والمجال أولاً")
            return
        }
        viewModelScope.launch {
            _brandGenState.value = AiStructuredState.Loading
            try {
                val idResult = aiEngine.generateBrandIdentity(brandName, industry, ideaBrief, dialect)
                _brandGenState.value = AiStructuredState.Success(idResult)
            } catch (e: TimeoutCancellationException) {
                _brandGenState.value = AiStructuredState.Error("انتهت مهلة بناء الهوية.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Brand identity generation failed", e)
                _brandGenState.value = AiStructuredState.Error(e.localizedMessage ?: "تعذر توليد الهوية.")
            }
        }
    }

    fun resetBrandGenState() {
        _brandGenState.value = AiStructuredState.Idle
    }

    // --- Firestore Persistence Actions ---
    fun saveBrand(
        name: String,
        industry: String,
        audience: String,
        tone: String,
        dialect: String,
        usp: String,
        slogan: String = "",
        mission: String = "",
        colorPalette: List<String> = emptyList(),
        voicePillars: List<String> = emptyList(),
        existingBrandId: String? = null,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = store.saveBrand(
                name = name,
                industry = industry,
                audience = audience,
                tone = tone,
                dialect = dialect,
                usp = usp,
                slogan = slogan,
                mission = mission,
                colorPalette = colorPalette,
                voicePillars = voicePillars,
                makeActive = true,
                existingBrandId = existingBrandId,
            )
            result.onSuccess {
                _toastMessage.tryEmit(
                    if (isGuest) "تم حفظ البراند على جهازك ✅" else "تم حفظ هوية البراند في السحابة ✅"
                )
                onSaved()
            }.onFailure { e ->
                _toastMessage.tryEmit(e.localizedMessage ?: "تعذر حفظ البراند")
            }
        }
    }

    fun activateBrand(brandId: String) {
        val currentList = (brandsState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            store.setActiveBrand(brandId, currentList)
                .onSuccess { _toastMessage.tryEmit("تم تفعيل البراند في الاستوديو") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر تبديل البراند") }
        }
    }

    fun deleteBrand(brandId: String) {
        viewModelScope.launch {
            store.deleteBrand(brandId)
                .onSuccess { _toastMessage.tryEmit("تم حذف البراند") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر حذف البراند") }
        }
    }

    fun saveAsset(
        assetType: AssetType,
        platform: String,
        title: String,
        content: String,
        score: Int? = null,
    ) {
        val brand = activeBrand
        viewModelScope.launch {
            store.saveAsset(
                brandId = brand?.id.orEmpty(),
                brandName = brand?.name.orEmpty(),
                assetType = assetType,
                platform = platform,
                title = title,
                content = content,
                score = score,
            ).onSuccess {
                _toastMessage.tryEmit(
                    if (isGuest) "تم الحفظ محلياً في جهازك ⭐" else "تم الحفظ في مكتبة ملهم السحابية ⭐"
                )
            }.onFailure { e ->
                _toastMessage.tryEmit(e.localizedMessage ?: "تعذر الحفظ")
            }
        }
    }

    fun togglePinAsset(asset: AdAsset) {
        viewModelScope.launch {
            store.togglePinAsset(asset.id, !asset.pinned)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر التحديث") }
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            store.deleteAsset(assetId)
                .onSuccess { _toastMessage.tryEmit("تم الحذف من المكتبة") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "تعذر الحذف") }
        }
    }
}
