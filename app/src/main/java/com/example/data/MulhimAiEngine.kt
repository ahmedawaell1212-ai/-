package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "MulhimAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val MUSIC_TIMEOUT_MS = 120_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class MulhimAiEngine {

    private val systemDirectorInstruction = content {
        text(
            "أنت «ملهم»، خبير استراتيجي ومخرج إبداعي عربي متخصص في بناء العلامات التجارية وصناعة الإعلانات عالية التحويل (Performance & Brand Marketing). " +
                "إجاباتك عملية، مباشرة، ذكية، مبنية على علم نفس المستهلك والتسويق الحديث، ومصاغة بعربية جذابة واحترافية حسب اللهجة المطلوبة بدون حشو."
        )
    }

    private fun buildTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemDirectorInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemDirectorInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    // Lazy text models
    private val primaryTextModel by lazy { buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    // Fast lightweight model for prompt enhancement
    private val fastLiteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                maxOutputTokens = 1024
            }
        )
    }

    // Schemas (using Schema.obj, never Schema.object)
    private val campaignSchema = Schema.obj(
        properties = mapOf(
            "campaignName" to Schema.string("Creative Arabic campaign title"),
            "coreAngle" to Schema.string("Core creative psychological angle"),
            "objective" to Schema.string("Primary advertising objective"),
            "targetAudience" to Schema.string("Refined target audience segment"),
            "budgetSplit" to Schema.string("Suggested budget split across funnel stages"),
            "hooks" to Schema.array(Schema.string(), "3 scroll-stopping hooks"),
            "headlines" to Schema.array(Schema.string(), "3 punchy ad headlines"),
            "primaryAdCopy" to Schema.string("Full persuasive primary ad copy"),
            "cta" to Schema.string("Clear call to action"),
            "postingSchedule" to Schema.array(Schema.string(), "4 concise posting plan bullets"),
            "kpis" to Schema.array(Schema.string(), "3 measurable KPIs"),
        )
    )

    private val hooksSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string("Brief strategic summary of this A/B test batch"),
            "hooks" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "hookText" to Schema.string("Scroll-stopping Arabic hook"),
                        "angle" to Schema.string("Angle type e.g. عاطفي / فضولي / منطقي / إلحاح"),
                        "bestPlatform" to Schema.string("Best platform for this hook"),
                        "whyItWorks" to Schema.string("Short psychological reason"),
                    )
                ),
                "5 distinct ad hooks"
            ),
            "abTestTip" to Schema.string("Actionable A/B testing advice"),
        )
    )

    private val brandIdentitySchema = Schema.obj(
        properties = mapOf(
            "slogan" to Schema.string("Memorable Arabic slogan"),
            "mission" to Schema.string("Short brand mission statement"),
            "usp" to Schema.string("Sharp unique selling proposition"),
            "audience" to Schema.string("Ideal customer persona description"),
            "tone" to Schema.string("Recommended brand voice tone"),
            "colorPalette" to Schema.array(Schema.string(), "3 to 4 hex color strings like #0D1329"),
            "voicePillars" to Schema.array(Schema.string(), "3 to 4 one-or-two word Arabic pillars"),
            "launchIdea" to Schema.string("First creative launch campaign idea"),
        )
    )

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer("Overall ad score 0 to 100"),
            "visualScore" to Schema.integer("Visual hierarchy & design score 0 to 100"),
            "copyClarityScore" to Schema.integer("Message clarity & hook score 0 to 100"),
            "conversionScore" to Schema.integer("Conversion & CTA strength score 0 to 100"),
            "verdict" to Schema.string("Concise expert verdict in Arabic"),
            "targetAudienceFit" to Schema.string("Who this image/ad speaks to best"),
            "strengths" to Schema.array(Schema.string(), "3 specific strengths"),
            "weaknesses" to Schema.array(Schema.string(), "3 actionable weaknesses"),
            "quickWins" to Schema.array(Schema.string(), "3 immediate improvements"),
            "rewrittenCaption" to Schema.string("High-converting rewritten Arabic ad caption"),
        )
    )

    private val primaryCampaignModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, campaignSchema, 6144) }
    private val fallbackCampaignModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, campaignSchema, 6144) }

    private val primaryHooksModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, hooksSchema, 4096) }
    private val fallbackHooksModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, hooksSchema, 4096) }

    private val primaryBrandModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, brandIdentitySchema, 4096) }
    private val fallbackBrandModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, brandIdentitySchema, 4096) }

    private val primaryAuditModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, auditSchema, 4096) }
    private val fallbackAuditModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, auditSchema, 4096) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // 1. Streaming Ad Copy / Video Script / Brand Rewrite
    suspend fun streamText(
        prompt: String,
        onChunk: (String) -> Unit,
    ): String = runWithFallback { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                onChunk(sb.toString())
            }
        }
        sb.toString()
    }

    // 2. Structured JSON Campaign Architect
    suspend fun generateCampaignPlan(
        brand: BrandProfile?,
        productOrOffer: String,
        platform: String,
        objective: String,
        budgetLabel: String,
        dialect: String,
    ): CampaignPlan {
        val brandCtx = brand?.toPromptContext() ?: "براند عربي طموح (لم يتم تحديد ملف براند مفصل بعد)"
        val prompt = buildString {
            appendLine("صمّم خطة حملة إعلانية احترافية متكاملة بصيغة JSON حسب الـ schema.")
            appendLine("بيانات البراند:\n$brandCtx")
            appendLine("المنتج أو العرض: $productOrOffer")
            appendLine("المنصة الأساسية: $platform")
            appendLine("الهدف التسويقي: $objective")
            appendLine("نطاق الميزانية: $budgetLabel")
            appendLine("اللهجة المطلوبة: $dialect")
        }
        val jsonStr = runWithFallback(primaryCampaignModel, fallbackCampaignModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        return CampaignPlan(
            campaignName = json.getString("campaignName"),
            coreAngle = json.getString("coreAngle"),
            objective = json.getString("objective"),
            targetAudience = json.getString("targetAudience"),
            budgetSplit = json.getString("budgetSplit"),
            hooks = json.optJSONArray("hooks").toStringList(),
            headlines = json.optJSONArray("headlines").toStringList(),
            primaryAdCopy = json.getString("primaryAdCopy"),
            cta = json.getString("cta"),
            postingSchedule = json.optJSONArray("postingSchedule").toStringList(),
            kpis = json.optJSONArray("kpis").toStringList(),
        )
    }

    // 3. Structured JSON A/B Hooks Generator
    suspend fun generateHooksPack(
        brand: BrandProfile?,
        topic: String,
        platform: String,
        dialect: String,
    ): HooksPack {
        val brandCtx = brand?.toPromptContext() ?: "براند عربي حديث"
        val prompt = buildString {
            appendLine("أنشئ حزمة 5 هوكس إعلانية مختلفة لاختبار A/B تشد الانتباه في أول 3 ثوانٍ بصيغة JSON.")
            appendLine("بيانات البراند:\n$brandCtx")
            appendLine("المنتج/الفكرة: $topic")
            appendLine("المنصة: $platform")
            appendLine("اللهجة: $dialect")
        }
        val jsonStr = runWithFallback(primaryHooksModel, fallbackHooksModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        val hooksArray = json.optJSONArray("hooks") ?: JSONArray()
        val hooks = (0 until hooksArray.length()).mapNotNull { i ->
            val obj = hooksArray.optJSONObject(i) ?: return@mapNotNull null
            HookItem(
                hookText = obj.optString("hookText"),
                angle = obj.optString("angle"),
                bestPlatform = obj.optString("bestPlatform"),
                whyItWorks = obj.optString("whyItWorks"),
            )
        }
        return HooksPack(
            summary = json.optString("summary"),
            hooks = hooks,
            abTestTip = json.optString("abTestTip"),
        )
    }

    // 4. Structured JSON Brand Identity Builder
    suspend fun generateBrandIdentity(
        brandName: String,
        industry: String,
        ideaBrief: String,
        dialect: String,
    ): GeneratedBrandIdentity {
        val prompt = buildString {
            appendLine("أنت مستشار بناء علامات تجارية. أنشئ هوية إعلانية متكاملة للبراند التالي بصيغة JSON:")
            appendLine("اسم البراند: $brandName")
            appendLine("المجال: $industry")
            appendLine("وصف الفكرة: $ideaBrief")
            appendLine("اللهجة: $dialect")
            appendLine("اجعل colorPalette تحتوي 4 أكواد HEX جذابة مثل #0D1329 و #F2B84B.")
        }
        val jsonStr = runWithFallback(primaryBrandModel, fallbackBrandModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        return GeneratedBrandIdentity(
            slogan = json.optString("slogan"),
            mission = json.optString("mission"),
            usp = json.optString("usp"),
            audience = json.optString("audience"),
            tone = json.optString("tone"),
            colorPalette = json.optJSONArray("colorPalette").toStringList().take(6),
            voicePillars = json.optJSONArray("voicePillars").toStringList().take(6),
            launchIdea = json.optString("launchIdea"),
        )
    }

    // 5. Multimodal Vision Ad / Product Critique (JSON score 0-100)
    suspend fun analyzeAdImage(
        bitmap: Bitmap,
        contextNote: String,
        brand: BrandProfile?,
    ): AdAuditResult {
        val brandCtx = brand?.toPromptContext() ?: "عام"
        val promptContent = content {
            image(bitmap)
            text(
                buildString {
                    appendLine("حلل هذه الصورة الإعلانية أو صورة المنتج كخبير تصميم وإعلانات (Creative Director) بصيغة JSON.")
                    appendLine("سياق البراند: $brandCtx")
                    if (contextNote.isNotBlank()) appendLine("ملاحظة المستخدم/الهدف: $contextNote")
                    appendLine("قيّم الدرجات بدقة ومنطقية بين 0 و100، وقدّم نسخة إعلانية عربية محسنة جاهزة للنشر.")
                }
            )
        }
        val jsonStr = runWithFallback(primaryAuditModel, fallbackAuditModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(promptContent).collect { sb.append(it.text.orEmpty()) }
            sb.toString()
        }
        val json = JSONObject(jsonStr)
        return AdAuditResult(
            overallScore = json.optInt("overallScore", 70).coerceIn(0, 100),
            visualScore = json.optInt("visualScore", 70).coerceIn(0, 100),
            copyClarityScore = json.optInt("copyClarityScore", 70).coerceIn(0, 100),
            conversionScore = json.optInt("conversionScore", 70).coerceIn(0, 100),
            verdict = json.optString("verdict"),
            targetAudienceFit = json.optString("targetAudienceFit"),
            strengths = json.optJSONArray("strengths").toStringList(),
            weaknesses = json.optJSONArray("weaknesses").toStringList(),
            quickWins = json.optJSONArray("quickWins").toStringList(),
            rewrittenCaption = json.optString("rewrittenCaption"),
        )
    }

    // 6. Fast Prompt Enhancer for Image Generation
    suspend fun enhanceVisualPrompt(
        arabicIdea: String,
        styleLabel: String,
        brand: BrandProfile?,
    ): String {
        val brandColors = brand?.colorPalette?.joinToString(", ").orEmpty()
        val prompt = buildString {
            appendLine("Convert the following Arabic advertising visual idea into a single ultra-detailed, photorealistic English commercial photography prompt suitable for an ad image generator.")
            appendLine("Idea: $arabicIdea")
            appendLine("Visual style: $styleLabel")
            if (brand != null) appendLine("Brand industry: ${brand.industry}, tone: ${brand.tone}")
            if (brandColors.isNotBlank()) appendLine("Subtle accent palette: $brandColors")
            appendLine("Rules: no text or letters in the image, clean commercial lighting, studio composition, return ONLY the English prompt.")
        }
        return withTimeout(PRIMARY_TIMEOUT_MS) {
            fastLiteModel.generateContent(prompt).text?.trim().orEmpty()
        }
    }

    // 7. Runtime AI Image Generation & Editing ("Nano Banana 2.1")
    suspend fun generateAdVisual(
        prompt: String,
        aspectRatio: AspectRatio,
        referenceBitmap: Bitmap? = null,
    ): Bitmap? {
        val model = Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                model.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                model.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }

    private val chatModelCache = mutableMapOf<Pair<String, ChatRolePreset>, GenerativeModel>()

    private fun getOrCreateChatModel(
        modelId: String,
        thinkingLevel: ThinkingLevel,
        rolePreset: ChatRolePreset,
    ): GenerativeModel {
        val key = modelId to rolePreset
        return chatModelCache.getOrPut(key) {
            Firebase.ai.generativeModel(
                modelName = modelId,
                systemInstruction = content { text(rolePreset.systemInstruction) },
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { this.thinkingLevel = thinkingLevel }
                }
            )
        }
    }

    // 8. Multi-turn Streaming Strategist Chat (4 Gemini tiers + custom role systemInstruction + optional image!)
    suspend fun sendChatMessageStream(
        history: List<Content>,
        brand: BrandProfile?,
        userText: String,
        modelTier: ChatModelTier = ChatModelTier.HELIUM,
        rolePreset: ChatRolePreset = ChatRolePreset.CREATIVE_DIRECTOR,
        attachedBitmap: Bitmap? = null,
        onChunk: (String) -> Unit,
    ): Pair<String, String> {
        val brandPrefix = brand?.let {
            "[سياق البراند الحالي — التزم به في إجابتك]:\n${it.toPromptContext()}\n\n"
        }.orEmpty()
        val messageContent = content("user") {
            if (attachedBitmap != null) image(attachedBitmap)
            text(brandPrefix + userText)
        }
        val primary = getOrCreateChatModel(modelTier.modelId, modelTier.thinkingLevel, rolePreset)
        val fallback = getOrCreateChatModel(
            ChatModelTier.FLASH_LITE.modelId,
            ChatModelTier.FLASH_LITE.thinkingLevel,
            rolePreset,
        )

        var usedModelLabel = modelTier.shortLabel
        val text = if (modelTier == ChatModelTier.FLASH_LITE) {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = primary.startChat(history = history)
                val sb = StringBuilder()
                chat.sendMessageStream(messageContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onChunk(sb.toString())
                    }
                }
                sb.toString()
            }
        } else {
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val chat = primary.startChat(history = history)
                    val sb = StringBuilder()
                    chat.sendMessageStream(messageContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onChunk(sb.toString())
                        }
                    }
                    sb.toString()
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Chat model ${modelTier.modelId} timed out; falling back to Flash-Lite", e)
                usedModelLabel = "${ChatModelTier.FLASH_LITE.shortLabel} (بديل)"
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = history)
                    val sb = StringBuilder()
                    chat.sendMessageStream(messageContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onChunk(sb.toString())
                        }
                    }
                    sb.toString()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(TAG, "Chat model ${modelTier.modelId} hit transient error; falling back", e)
                usedModelLabel = "${ChatModelTier.FLASH_LITE.shortLabel} (بديل)"
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = history)
                    val sb = StringBuilder()
                    chat.sendMessageStream(messageContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onChunk(sb.toString())
                        }
                    }
                    sb.toString()
                }
            }
        }
        return text to usedModelLabel
    }

    // 9. AI Music Generation & Multi-Turn Song/Stem Editing (lyria-4, lyria-3.5, lyria-3-clip-preview)
    data class MusicGenerationOutput(
        val track: GeneratedMusicTrack,
        val userContent: Content,
        val modelContent: Content,
    )

    suspend fun generateMusic(
        modelOption: LyriaModelOption,
        prompt: String,
        preferWav: Boolean,
        brand: BrandProfile?,
        instrumentalOnly: Boolean,
        referenceAudioBytes: ByteArray? = null,
        referenceAudioMime: String? = null,
        referenceImage: Bitmap? = null,
        previousHistory: List<Content> = emptyList(),
        turnNumber: Int = 1,
    ): MusicGenerationOutput {
        val brandSuffix = brand?.let { " Brand context: ${it.name} (${it.industry}), tone: ${it.tone}." }.orEmpty()
        val formatNote = if (modelOption == LyriaModelOption.LYRIA_4 && preferWav) {
            " Output uncompressed 48kHz stereo WAV audio."
        } else if (modelOption == LyriaModelOption.LYRIA_3_CLIP) {
            " Create a crisp 30-second loopable ad music clip."
        } else {
            ""
        }
        val modeNote = if (instrumentalOnly) " Purely instrumental, no vocals or singing." else ""
        val fullPrompt = "$prompt$modeNote$formatNote$brandSuffix".trim()

        val model = Firebase.ai.generativeModel(
            modelName = modelOption.modelId,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO, ResponseModality.TEXT)
            }
        )

        val turnContent = content("user") {
            if (referenceImage != null && modelOption == LyriaModelOption.LYRIA_3_5) {
                image(referenceImage)
            }
            if (referenceAudioBytes != null && modelOption == LyriaModelOption.LYRIA_4) {
                inlineData(referenceAudioBytes, referenceAudioMime ?: "audio/mpeg")
            }
            text(fullPrompt)
        }

        val response = withTimeout(MUSIC_TIMEOUT_MS) {
            if (previousHistory.isNotEmpty() && modelOption == LyriaModelOption.LYRIA_4) {
                val chat = model.startChat(history = previousHistory)
                chat.sendMessage(turnContent)
            } else {
                model.generateContent(turnContent)
            }
        }

        val modelContent = response.candidates.firstOrNull()?.content
            ?: throw IllegalStateException("لم يُرجِع نموذج ${modelOption.modelId} أي محتوى صوتي.")

        val audioPart = modelContent.parts
            .filterIsInstance<InlineDataPart>()
            .firstOrNull { it.mimeType.startsWith("audio/") || it.inlineData.isNotEmpty() }
            ?: throw IllegalStateException("لم يتم العثور على ملف صوتي في رد ${modelOption.modelId}. جرّب صياغة وصف أوضح.")

        val lyricsOrPlan = modelContent.parts
            .filterIsInstance<TextPart>()
            .joinToString("\n") { it.text.trim() }
            .trim()

        val hasRiffHeader = audioPart.inlineData.size >= 4 &&
            audioPart.inlineData[0] == 'R'.code.toByte() &&
            audioPart.inlineData[1] == 'I'.code.toByte() &&
            audioPart.inlineData[2] == 'F'.code.toByte() &&
            audioPart.inlineData[3] == 'F'.code.toByte()
        val resolvedMime = audioPart.mimeType.ifBlank {
            if (hasRiffHeader) "audio/wav" else "audio/mpeg"
        }
        val isWav = hasRiffHeader || resolvedMime.contains("wav", ignoreCase = true)
        val ext = when {
            isWav -> "wav"
            resolvedMime.contains("ogg", ignoreCase = true) -> "ogg"
            resolvedMime.contains("mp4", ignoreCase = true) || resolvedMime.contains("m4a", ignoreCase = true) -> "m4a"
            else -> "mp3"
        }

        val track = GeneratedMusicTrack(
            id = "track_${System.currentTimeMillis()}",
            audioBytes = audioPart.inlineData,
            mimeType = resolvedMime,
            fileExt = ext,
            modelId = modelOption.modelId,
            prompt = prompt,
            lyricsOrPlan = lyricsOrPlan,
            turnNumber = turnNumber,
            isWav = isWav,
        )

        return MusicGenerationOutput(
            track = track,
            userContent = turnContent,
            modelContent = modelContent,
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i ->
            optString(i).takeIf { it.isNotBlank() }
        }
    }
}
