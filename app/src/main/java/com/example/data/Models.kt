package com.example.data

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AssetType(val labelAr: String) {
    CAMPAIGN("حملة كاملة"),
    COPY("نص إعلاني"),
    HOOKS("هوكس و A/B"),
    SCRIPT("سكربت فيديو"),
    AUDIT("تحليل إعلان"),
    IMAGE_PROMPT("برومبت تصميم"),
    MUSIC("موسيقى إعلان"),
    CHAT_NOTE("استشارة"),
    REWRITE("إعادة صياغة");

    companion object {
        fun fromRaw(raw: String): AssetType =
            entries.firstOrNull { it.name == raw } ?: COPY
    }
}

@Keep
@IgnoreExtraProperties
data class BrandProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val industry: String = "",
    val audience: String = "",
    val tone: String = "فاخر وملهم",
    val dialect: String = "مصري احترافي",
    val usp: String = "",
    val slogan: String = "",
    val mission: String = "",
    val colorPalette: List<String> = emptyList(),
    val voicePillars: List<String> = emptyList(),
    val activeFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toPromptContext(): String = buildString {
        appendLine("اسم البراند: $name")
        appendLine("المجال: $industry")
        if (audience.isNotBlank()) appendLine("الجمهور المستهدف: $audience")
        appendLine("نبرة الصوت: $tone")
        appendLine("اللهجة المفضلة: $dialect")
        if (usp.isNotBlank()) appendLine("الميزة التنافسية (USP): $usp")
        if (slogan.isNotBlank()) appendLine("الشعار اللفظي: $slogan")
        if (voicePillars.isNotEmpty()) appendLine("ركائز الصوت: ${voicePillars.joinToString("، ")}")
    }.trim()
}

@Keep
@IgnoreExtraProperties
data class AdAsset(
    @DocumentId val id: String = "",
    val brandId: String = "",
    val brandName: String = "",
    val assetType: String = AssetType.COPY.name,
    val platform: String = "",
    val title: String = "",
    val content: String = "",
    val score: Long? = null,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: AssetType get() = AssetType.fromRaw(assetType)
}

// --- Structured AI Output Models ---

data class CampaignPlan(
    val campaignName: String,
    val coreAngle: String,
    val objective: String,
    val targetAudience: String,
    val budgetSplit: String,
    val hooks: List<String>,
    val headlines: List<String>,
    val primaryAdCopy: String,
    val cta: String,
    val postingSchedule: List<String>,
    val kpis: List<String>,
) {
    fun toFormattedText(): String = buildString {
        appendLine("🎯 الحملة: $campaignName")
        appendLine("💡 الزاوية الإبداعية: $coreAngle")
        appendLine("🚀 الهدف: $objective")
        appendLine("👥 الجمهور المستهدف: $targetAudience")
        appendLine("💰 توزيع الميزانية المقترح: $budgetSplit")
        appendLine()
        appendLine("🔥 أقوى الهوكس (Hooks):")
        hooks.forEachIndexed { i, h -> appendLine("${i + 1}. $h") }
        appendLine()
        appendLine("✨ العناوين المقترحة:")
        headlines.forEach { appendLine("• $it") }
        appendLine()
        appendLine("📝 النص الإعلاني الأساسي:")
        appendLine(primaryAdCopy)
        appendLine()
        appendLine("👉 الدعوة لاتخاذ إجراء (CTA): $cta")
        appendLine()
        appendLine("📅 خطة النشر:")
        postingSchedule.forEach { appendLine("• $it") }
        appendLine()
        appendLine("📊 مؤشرات الأداء (KPIs):")
        kpis.forEach { appendLine("• $it") }
    }.trim()
}

data class HookItem(
    val hookText: String,
    val angle: String,
    val bestPlatform: String,
    val whyItWorks: String,
)

data class HooksPack(
    val summary: String,
    val hooks: List<HookItem>,
    val abTestTip: String,
) {
    fun toFormattedText(): String = buildString {
        appendLine("⚡ $summary")
        appendLine()
        hooks.forEachIndexed { index, item ->
            appendLine("${index + 1}. [${item.angle} | ${item.bestPlatform}]")
            appendLine("\"${item.hookText}\"")
            appendLine("السبب: ${item.whyItWorks}")
            appendLine()
        }
        appendLine("🧪 نصيحة اختبار A/B: $abTestTip")
    }.trim()
}

data class GeneratedBrandIdentity(
    val slogan: String,
    val mission: String,
    val usp: String,
    val audience: String,
    val tone: String,
    val colorPalette: List<String>,
    val voicePillars: List<String>,
    val launchIdea: String,
)

data class AdAuditResult(
    val overallScore: Int,
    val visualScore: Int,
    val copyClarityScore: Int,
    val conversionScore: Int,
    val verdict: String,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val quickWins: List<String>,
    val rewrittenCaption: String,
    val targetAudienceFit: String,
) {
    fun toFormattedText(): String = buildString {
        appendLine("📊 التقييم الكلي: $overallScore/100")
        appendLine("الجاذبية البصرية: $visualScore | وضوح الرسالة: $copyClarityScore | قوة التحويل: $conversionScore")
        appendLine("الخلاصة: $verdict")
        appendLine("الجمهور الأنسب: $targetAudienceFit")
        appendLine()
        appendLine("✅ نقاط القوة:")
        strengths.forEach { appendLine("• $it") }
        appendLine()
        appendLine("⚠️ نقاط تحتاج تطوير:")
        weaknesses.forEach { appendLine("• $it") }
        appendLine()
        appendLine("🚀 تحسينات سريعة:")
        quickWins.forEach { appendLine("• $it") }
        appendLine()
        appendLine("✍️ نسخة إعلانية محسنة:")
        appendLine(rewrittenCaption)
    }.trim()
}

enum class ChatModelTier(
    val modelId: String,
    val labelAr: String,
    val shortLabel: String,
    val subtitleAr: String,
    val thinkingLevel: ThinkingLevel,
) {
    CARBON(
        modelId = "gemini-4-carbon",
        labelAr = "Carbon • تفكير عميق",
        shortLabel = "Carbon عميق",
        subtitleAr = "للتحليل الاستراتيجي المعقد والخطط الكبرى",
        thinkingLevel = ThinkingLevel.MEDIUM,
    ),
    NEON(
        modelId = "gemini-4-neon",
        labelAr = "Neon • تفاعلي متقدم",
        shortLabel = "Neon متقدم",
        subtitleAr = "للمهام التفاعلية المعقدة وصناعة الحملات",
        thinkingLevel = ThinkingLevel.LOW,
    ),
    HELIUM(
        modelId = "gemini-helium",
        labelAr = "Helium • متوازن",
        shortLabel = "Helium عام",
        subtitleAr = "الخيار المتوازن للمهام العامة وبناء الهوية",
        thinkingLevel = ThinkingLevel.LOW,
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        labelAr = "Flash-Lite • فائق السرعة",
        shortLabel = "Flash سريع",
        subtitleAr = "للأفكار السريعة والردود الفورية",
        thinkingLevel = ThinkingLevel.MINIMAL,
    ),
}

enum class ChatRolePreset(
    val labelAr: String,
    val subtitleAr: String,
    val systemInstruction: String,
    val recommendedModel: ChatModelTier,
    val starterPrompts: List<String>,
) {
    CREATIVE_DIRECTOR(
        labelAr = "المدير الإبداعي",
        subtitleAr = "قيادة الهوية وأفكار الحملات المتكاملة",
        systemInstruction = "أنت «ملهم»، مخرج إبداعي (Creative Director) عربي بخبرة 15 عاماً في بناء العلامات التجارية والإعلانات المؤثرة. " +
            "قدّم أفكاراً أصلية قابلة للتنفيذ، توجيهات بصرية واضحة، وأفكار حملات ترفع قيمة البراند بدون حشو.",
        recommendedModel = ChatModelTier.HELIUM,
        starterPrompts = listOf(
            "خطة إطلاق لمدة أسبوعين",
            "كيف أميز براندي عن المنافسين؟",
            "فكرة ريلز فيرال بدون ظهور",
            "اقترح شعار وهوية صوتية لبراند جديد",
        ),
    ),
    MARKET_STRATEGIST(
        labelAr = "محلل استراتيجي",
        subtitleAr = "تفكير عميق في السوق والتسعير والمنافسين",
        systemInstruction = "أنت كبير استراتيجيي السوق والتسويق (Senior Brand & Growth Strategist). " +
            "حلّل التحديات بعمق منطقي خطوة بخطوة: سيكولوجية الجمهور، التموضع التنافسي، اقتصاديات الوحدة، قمع المبيعات (Funnel)، ومؤشرات الأداء القابلة للقياس.",
        recommendedModel = ChatModelTier.CARBON,
        starterPrompts = listOf(
            "حلّل تموضع براندي ضد المنافسين",
            "استراتيجية تسعير ترفع هامش الربح",
            "قسّم ميزانية إعلانات 1000$ بذكاء",
            "لماذا تنخفض نسبة التحويل في متجري؟",
        ),
    ),
    COPYWRITER(
        labelAr = "كاتب إعلانات",
        subtitleAr = "نصوص بيعية وهوكس ومعالجة اعتراضات",
        systemInstruction = "أنت كاتب إعلانات تحويلي محترف (Direct-Response Copywriter) متخصص في السوق العربي. " +
            "اكتب نصوصاً قوية باستخدام أُطر AIDA و PAS و BAB، ركّز على الهوك في أول 3 ثوانٍ، اعترض الشكوك بذكاء، واختم بدعوة واضحة لاتخاذ إجراء.",
        recommendedModel = ChatModelTier.NEON,
        starterPrompts = listOf(
            "عالج اعتراض: السعر غالي",
            "اكتب 3 إعلانات إنستغرام بأسلوب PAS",
            "صِغ صفحة هبوط قصيرة تبيع عرضي",
            "حسّن هذا النص ليصبح أكثر إقناعاً",
        ),
    ),
    QUICK_ASSISTANT(
        labelAr = "مساعد سريع",
        subtitleAr = "كابشن، هاشتاجات، وردود فورية",
        systemInstruction = "أنت مساعد تسويقي فائق السرعة لبراند عربي. " +
            "أعطِ إجابات مركزة ومختصرة جداً وجاهزة للنسخ والنشر الفوري في أقل عدد من الأسطر بدون مقدمات طويلة.",
        recommendedModel = ChatModelTier.FLASH_LITE,
        starterPrompts = listOf(
            "5 كابشن قصيرة لبوست اليوم",
            "10 هاشتاجات عربية مناسبة لمجالي",
            "رد لبق على تعليق: بكم السعر؟",
            "3 عناوين إعلانية سريعة لخصم 20%",
        ),
    ),
}

enum class LyriaModelOption(
    val modelId: String,
    val labelAr: String,
    val badgeAr: String,
    val descriptionAr: String,
) {
    LYRIA_4(
        modelId = "lyria-4",
        labelAr = "Lyria 4 • استوديو كامل",
        badgeAr = "افتراضي • WAV",
        descriptionAr = "أغنية أو جنجل إعلاني كامل مع دعم المرجع الصوتي والتعديل متعدد الجولات",
    ),
    LYRIA_3_5(
        modelId = "lyria-3.5",
        labelAr = "Lyria 3.5 • صورة إلى أغنية",
        badgeAr = "Image-to-Music",
        descriptionAr = "ارفع صورة منتجك أو إعلانك ليولّد أغنية كاملة تلائم أجواءها",
    ),
    LYRIA_3_CLIP(
        modelId = "lyria-3-clip-preview",
        labelAr = "Lyria 3 Clip • 30 ثانية",
        badgeAr = "لوب سريع",
        descriptionAr = "مقطع 30 ثانية أو لوب موسيقي جاهز لريلز وتيك توك وستوريز",
    ),
}

data class GeneratedMusicTrack(
    val id: String,
    val audioBytes: ByteArray,
    val mimeType: String,
    val fileExt: String,
    val modelId: String,
    val prompt: String,
    val lyricsOrPlan: String,
    val turnNumber: Int,
    val isWav: Boolean,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GeneratedMusicTrack) return false
        return id == other.id && turnNumber == other.turnNumber
    }

    override fun hashCode(): Int = id.hashCode() * 31 + turnNumber
}

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val attachmentBitmap: Bitmap? = null,
    val isStreaming: Boolean = false,
    val modelBadge: String = "",
    val roleLabel: String = "",
)

// Unified AI States
sealed interface AiTextState {
    data object Idle : AiTextState
    data object Loading : AiTextState
    data class Streaming(val text: String) : AiTextState
    data class Success(val text: String, val title: String) : AiTextState
    data class Error(val message: String) : AiTextState
}

sealed interface AiStructuredState<out T> {
    data object Idle : AiStructuredState<Nothing>
    data object Loading : AiStructuredState<Nothing>
    data class Success<T>(val data: T) : AiStructuredState<T>
    data class Error(val message: String) : AiStructuredState<Nothing>
}

sealed interface AiImageState {
    data object Idle : AiImageState
    data object Loading : AiImageState
    data class Success(val bitmap: Bitmap, val usedPrompt: String) : AiImageState
    data class Error(val message: String) : AiImageState
}

sealed interface AiMusicState {
    data object Idle : AiMusicState
    data class Loading(val statusLabel: String) : AiMusicState
    data class Success(
        val track: GeneratedMusicTrack,
        val supportsMultiTurnEdit: Boolean,
        val historyCount: Int,
    ) : AiMusicState
    data class Error(val message: String) : AiMusicState
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}
