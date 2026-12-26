package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MulhimRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) : MulhimStore {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    override fun observeBrands(): Flow<List<BrandProfile>> = flow {
        val path = "users/$userId/brands"
        emitAll(
            db.collection("users").document(userId).collection("brands")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BrandProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<BrandProfile> { it.activeFlag }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAssets(): Flow<List<AdAsset>> = flow {
        val path = "users/$userId/assets"
        emitAll(
            db.collection("users").document(userId).collection("assets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdAsset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<AdAsset> { it.pinned }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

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
    ): Result<String> {
        var docPath = "users/$userId/brands"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }

            val cleanName = name.trim().take(80)
            val cleanIndustry = industry.trim().take(60)
            require(cleanName.isNotEmpty()) { "اسم البراند مطلوب." }
            require(cleanIndustry.isNotEmpty()) { "مجال البراند مطلوب." }

            val collection = db.collection("users").document(uid).collection("brands")
            val docRef = if (!existingBrandId.isNullOrBlank()) {
                collection.document(existingBrandId)
            } else {
                collection.document()
            }
            docPath = docRef.path

            val cleanPalette = colorPalette.map { it.trim().take(30) }.filter { it.isNotEmpty() }.take(6)
            val cleanPillars = voicePillars.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(6)

            if (existingBrandId.isNullOrBlank()) {
                val payload = mapOf(
                    "name" to cleanName,
                    "industry" to cleanIndustry,
                    "audience" to audience.trim().take(300),
                    "tone" to tone.trim().ifEmpty { "فاخر وملهم" }.take(40),
                    "dialect" to dialect.trim().ifEmpty { "مصري احترافي" }.take(40),
                    "usp" to usp.trim().take(400),
                    "slogan" to slogan.trim().take(200),
                    "mission" to mission.trim().take(600),
                    "colorPalette" to cleanPalette,
                    "voicePillars" to cleanPillars,
                    "activeFlag" to makeActive,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "name" to cleanName,
                    "industry" to cleanIndustry,
                    "audience" to audience.trim().take(300),
                    "tone" to tone.trim().ifEmpty { "فاخر وملهم" }.take(40),
                    "dialect" to dialect.trim().ifEmpty { "مصري احترافي" }.take(40),
                    "usp" to usp.trim().take(400),
                    "slogan" to slogan.trim().take(200),
                    "mission" to mission.trim().take(600),
                    "colorPalette" to cleanPalette,
                    "voicePillars" to cleanPillars,
                    "activeFlag" to makeActive,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }

            if (makeActive) {
                val others = collection.get().await()
                for (doc in others.documents) {
                    if (doc.id != docRef.id && doc.getBoolean("activeFlag") == true) {
                        doc.reference.update(
                            mapOf(
                                "activeFlag" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingBrandId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun setActiveBrand(targetBrandId: String, allBrands: List<BrandProfile>): Result<Unit> {
        val basePath = "users/$userId/brands/$targetBrandId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("brands")
            allBrands.forEach { brand ->
                val shouldBeActive = brand.id == targetBrandId
                if (brand.id.isNotBlank() && brand.activeFlag != shouldBeActive) {
                    batch.update(
                        col.document(brand.id),
                        mapOf(
                            "activeFlag" to shouldBeActive,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, basePath)
            Result.failure(e)
        }
    }

    override suspend fun deleteBrand(brandId: String): Result<Unit> {
        val docPath = "users/$userId/brands/$brandId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }
            require(brandId.isNotBlank()) { "معرّف البراند غير صالح." }
            db.collection("users").document(uid).collection("brands").document(brandId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveAsset(
        brandId: String,
        brandName: String,
        assetType: AssetType,
        platform: String,
        title: String,
        content: String,
        score: Int?,
    ): Result<String> {
        var docPath = "users/$userId/assets"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }
            val cleanTitle = title.trim().ifEmpty { assetType.labelAr }.take(140)
            val cleanContent = content.trim().take(20000)
            require(cleanContent.isNotEmpty()) { "لا يوجد محتوى للحفظ." }

            val docRef = db.collection("users").document(uid).collection("assets").document()
            docPath = docRef.path

            val rawMap = mutableMapOf<String, Any>(
                "brandId" to brandId.take(128),
                "brandName" to brandName.take(80),
                "assetType" to assetType.name,
                "platform" to platform.take(40),
                "title" to cleanTitle,
                "content" to cleanContent,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (score != null) {
                rawMap["score"] = score.coerceIn(0, 100)
            }
            docRef.set(rawMap).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun togglePinAsset(assetId: String, pinned: Boolean): Result<Unit> {
        val docPath = "users/$userId/assets/$assetId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }
            db.collection("users").document(uid).collection("assets").document(assetId)
                .update(
                    mapOf(
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAsset(assetId: String): Result<Unit> {
        val docPath = "users/$userId/assets/$assetId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "تغيّر الحساب النشط، يرجى إعادة المحاولة." }
            db.collection("users").document(uid).collection("assets").document(assetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
