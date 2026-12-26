package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Shared contract implemented by both Firestore cloud storage (Google Sign-In)
 * and on-device SharedPreferences storage (Guest mode).
 */
interface MulhimStore {
    fun observeBrands(): Flow<List<BrandProfile>>
    fun observeAssets(): Flow<List<AdAsset>>

    suspend fun saveBrand(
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
        makeActive: Boolean = true,
        existingBrandId: String? = null,
    ): Result<String>

    suspend fun setActiveBrand(targetBrandId: String, allBrands: List<BrandProfile>): Result<Unit>
    suspend fun deleteBrand(brandId: String): Result<Unit>

    suspend fun saveAsset(
        brandId: String,
        brandName: String,
        assetType: AssetType,
        platform: String,
        title: String,
        content: String,
        score: Int? = null,
    ): Result<String>

    suspend fun togglePinAsset(assetId: String, pinned: Boolean): Result<Unit>
    suspend fun deleteAsset(assetId: String): Result<Unit>
}

/**
 * On-device vault for Guest users so they can build brands, save campaigns,
 * and use all Firebase AI Logic features immediately without mandatory login.
 */
class LocalGuestRepository(context: Context) : MulhimStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _brands = MutableStateFlow(loadBrands())
    private val _assets = MutableStateFlow(loadAssets())

    override fun observeBrands(): Flow<List<BrandProfile>> = _brands.asStateFlow()
    override fun observeAssets(): Flow<List<AdAsset>> = _assets.asStateFlow()

    override suspend fun saveBrand(
        name: String,
        industry: String,
        audience: String,
        tone: String,
        dialect: String,
        usp: String,
        slogan: String,
        mission: String,
        colorPalette: List<String>,
        voicePillars: List<String>,
        makeActive: Boolean,
        existingBrandId: String?,
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(80)
        val cleanIndustry = industry.trim().take(60)
        require(cleanName.isNotEmpty()) { "اسم البراند مطلوب." }
        require(cleanIndustry.isNotEmpty()) { "مجال البراند مطلوب." }

        val nowTs = Timestamp(Date())
        val id = existingBrandId?.takeIf { it.isNotBlank() } ?: "b_${UUID.randomUUID().toString().take(12)}"
        val existingList = _brands.value.toMutableList()
        val prev = existingList.firstOrNull { it.id == id }

        val updated = BrandProfile(
            id = id,
            name = cleanName,
            industry = cleanIndustry,
            audience = audience.trim().take(300),
            tone = tone.trim().ifEmpty { "فاخر وملهم" }.take(40),
            dialect = dialect.trim().ifEmpty { "مصري احترافي" }.take(40),
            usp = usp.trim().take(400),
            slogan = slogan.trim().take(200),
            mission = mission.trim().take(600),
            colorPalette = colorPalette.map { it.trim().take(30) }.filter { it.isNotEmpty() }.take(6),
            voicePillars = voicePillars.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(6),
            activeFlag = makeActive,
            createdAt = prev?.createdAt ?: nowTs,
            updatedAt = nowTs,
        )

        val next = existingList
            .filterNot { it.id == id }
            .map { if (makeActive) it.copy(activeFlag = false) else it }
            .plus(updated)
            .sortedWith(
                compareByDescending<BrandProfile> { it.activeFlag }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
        persistBrands(next)
        _brands.value = next
        id
    }

    override suspend fun setActiveBrand(targetBrandId: String, allBrands: List<BrandProfile>): Result<Unit> =
        runCatching {
            val nowTs = Timestamp(Date())
            val next = _brands.value.map { brand ->
                if (brand.id == targetBrandId) brand.copy(activeFlag = true, updatedAt = nowTs)
                else brand.copy(activeFlag = false)
            }.sortedWith(
                compareByDescending<BrandProfile> { it.activeFlag }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
            persistBrands(next)
            _brands.value = next
        }

    override suspend fun deleteBrand(brandId: String): Result<Unit> = runCatching {
        val next = _brands.value.filterNot { it.id == brandId }
        persistBrands(next)
        _brands.value = next
    }

    override suspend fun saveAsset(
        brandId: String,
        brandName: String,
        assetType: AssetType,
        platform: String,
        title: String,
        content: String,
        score: Int?,
    ): Result<String> = runCatching {
        val cleanContent = content.trim().take(20000)
        require(cleanContent.isNotEmpty()) { "لا يوجد محتوى للحفظ." }
        val nowTs = Timestamp(Date())
        val id = "a_${UUID.randomUUID().toString().take(12)}"
        val asset = AdAsset(
            id = id,
            brandId = brandId.take(128),
            brandName = brandName.take(80),
            assetType = assetType.name,
            platform = platform.take(40),
            title = title.trim().ifEmpty { assetType.labelAr }.take(140),
            content = cleanContent,
            score = score?.coerceIn(0, 100)?.toLong(),
            pinned = false,
            createdAt = nowTs,
            updatedAt = nowTs,
        )
        val next = (listOf(asset) + _assets.value).sortedWith(
            compareByDescending<AdAsset> { it.pinned }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        persistAssets(next)
        _assets.value = next
        id
    }

    override suspend fun togglePinAsset(assetId: String, pinned: Boolean): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        val next = _assets.value.map {
            if (it.id == assetId) it.copy(pinned = pinned, updatedAt = nowTs) else it
        }.sortedWith(
            compareByDescending<AdAsset> { it.pinned }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        persistAssets(next)
        _assets.value = next
    }

    override suspend fun deleteAsset(assetId: String): Result<Unit> = runCatching {
        val next = _assets.value.filterNot { it.id == assetId }
        persistAssets(next)
        _assets.value = next
    }

    private fun loadBrands(): List<BrandProfile> {
        val raw = prefs.getString(KEY_BRANDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                BrandProfile(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    industry = obj.optString("industry"),
                    audience = obj.optString("audience"),
                    tone = obj.optString("tone", "فاخر وملهم"),
                    dialect = obj.optString("dialect", "مصري احترافي"),
                    usp = obj.optString("usp"),
                    slogan = obj.optString("slogan"),
                    mission = obj.optString("mission"),
                    colorPalette = obj.optJSONArray("colorPalette").toStringList(),
                    voicePillars = obj.optJSONArray("voicePillars").toStringList(),
                    activeFlag = obj.optBoolean("activeFlag", false),
                    createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
                    updatedAt = Timestamp(obj.optLong("updatedAtSec", 0L), 0),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistBrands(list: List<BrandProfile>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("industry", b.industry)
                    put("audience", b.audience)
                    put("tone", b.tone)
                    put("dialect", b.dialect)
                    put("usp", b.usp)
                    put("slogan", b.slogan)
                    put("mission", b.mission)
                    put("colorPalette", JSONArray(b.colorPalette))
                    put("voicePillars", JSONArray(b.voicePillars))
                    put("activeFlag", b.activeFlag)
                    put("createdAtSec", b.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", b.updatedAt?.seconds ?: 0L)
                }
            )
        }
        prefs.edit().putString(KEY_BRANDS, arr.toString()).apply()
    }

    private fun loadAssets(): List<AdAsset> {
        val raw = prefs.getString(KEY_ASSETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                AdAsset(
                    id = obj.optString("id"),
                    brandId = obj.optString("brandId"),
                    brandName = obj.optString("brandName"),
                    assetType = obj.optString("assetType", AssetType.COPY.name),
                    platform = obj.optString("platform"),
                    title = obj.optString("title"),
                    content = obj.optString("content"),
                    score = if (obj.has("score") && !obj.isNull("score")) obj.optLong("score") else null,
                    pinned = obj.optBoolean("pinned", false),
                    createdAt = Timestamp(obj.optLong("createdAtSec", 0L), 0),
                    updatedAt = Timestamp(obj.optLong("updatedAtSec", 0L), 0),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistAssets(list: List<AdAsset>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("brandId", a.brandId)
                    put("brandName", a.brandName)
                    put("assetType", a.assetType)
                    put("platform", a.platform)
                    put("title", a.title)
                    put("content", a.content)
                    if (a.score != null) put("score", a.score)
                    put("pinned", a.pinned)
                    put("createdAtSec", a.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", a.updatedAt?.seconds ?: 0L)
                }
            )
        }
        prefs.edit().putString(KEY_ASSETS, arr.toString()).apply()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }

    companion object {
        private const val PREFS_NAME = "mulhim_guest_vault"
        private const val KEY_BRANDS = "brands_json"
        private const val KEY_ASSETS = "assets_json"
    }
}
