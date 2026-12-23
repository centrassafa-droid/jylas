package com.example.data

import com.google.firebase.Firebase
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
import java.util.UUID

class MashinaRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Алгач Google аркылуу киришиңиз керек.")

    // --- Real-time Observation Streams ---

    fun observeActiveCars(): Flow<List<CarListing>> = flow {
        val uid = requireUserId()
        val path = "cars"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CarListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyCars(userId: String): Flow<List<CarListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Колдонуучу дал келген жок." }
        val path = "cars"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CarListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteCar>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Колдонуучу дал келген жок." }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FavoriteCar::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePayments(userId: String): Flow<List<PaymentOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Колдонуучу дал келген жок." }
        val path = "users/$userId/payments"
        emitAll(
            db.collection("users").document(userId).collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Колдонуучу дал келген жок." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        uid: String,
        error: Throwable,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- User Profile Mutations ---

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        photoUrl: String?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Колдонуучу" }.take(80),
                    "email" to email?.take(120),
                    "photoUrl" to photoUrl?.take(500),
                    "city" to "Бишкек",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        city: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val path = "users/$uid"
        return try {
            require(displayName.trim().isNotEmpty()) { "Аты-жөнүңүздү жазыңыз." }
            val payload = mapOf(
                "displayName" to displayName.trim().take(80),
                "phone" to phone.trim().take(30),
                "city" to city.trim().take(50),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Car Listing Mutations ---

    suspend fun createCarListing(car: CarListing): Result<String> {
        var path = "cars"
        return try {
            val uid = requireUserId()
            validateCarFields(car)
            val docRef = db.collection("cars").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "brand" to car.brand.trim().take(50),
                "model" to car.model.trim().take(60),
                "year" to car.year,
                "priceUsd" to car.priceUsd,
                "mileageKm" to car.mileageKm,
                "engineVolume" to car.engineVolume.coerceIn(0.0, 12.0),
                "fuelType" to car.fuelType,
                "transmission" to car.transmission,
                "bodyType" to car.bodyType,
                "driveType" to car.driveType,
                "steeringWheel" to car.steeringWheel,
                "color" to car.color.trim().take(40),
                "city" to car.city.trim().take(50),
                "description" to car.description.trim().take(1500),
                "sellerName" to car.sellerName.trim().ifBlank { "Сатуучу" }.take(80),
                "contactPhone" to car.contactPhone.trim().take(30),
                "photoUrls" to car.photoUrls.take(6),
                "cloudinaryPublicIds" to car.cloudinaryPublicIds.take(6),
                "status" to "ACTIVE",
                "promotionTier" to "FREE",
                "customsCleared" to car.customsCleared,
                "negotiable" to car.negotiable,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCarListing(carId: String, car: CarListing): Result<Unit> {
        val path = "cars/$carId"
        return try {
            requireUserId()
            require(carId.isNotBlank()) { "Жарыя ID табылган жок." }
            validateCarFields(car)
            val payload = mapOf(
                "brand" to car.brand.trim().take(50),
                "model" to car.model.trim().take(60),
                "year" to car.year,
                "priceUsd" to car.priceUsd,
                "mileageKm" to car.mileageKm,
                "engineVolume" to car.engineVolume.coerceIn(0.0, 12.0),
                "fuelType" to car.fuelType,
                "transmission" to car.transmission,
                "bodyType" to car.bodyType,
                "driveType" to car.driveType,
                "steeringWheel" to car.steeringWheel,
                "color" to car.color.trim().take(40),
                "city" to car.city.trim().take(50),
                "description" to car.description.trim().take(1500),
                "sellerName" to car.sellerName.trim().ifBlank { "Сатуучу" }.take(80),
                "contactPhone" to car.contactPhone.trim().take(30),
                "photoUrls" to car.photoUrls.take(6),
                "cloudinaryPublicIds" to car.cloudinaryPublicIds.take(6),
                "customsCleared" to car.customsCleared,
                "negotiable" to car.negotiable,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("cars").document(carId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCarStatus(carId: String, newStatus: String): Result<Unit> {
        val path = "cars/$carId"
        return try {
            requireUserId()
            require(newStatus in listOf("ACTIVE", "SOLD")) { "Жараксыз статус." }
            db.collection("cars").document(carId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCarListing(carId: String): Result<Unit> {
        val path = "cars/$carId"
        return try {
            requireUserId()
            db.collection("cars").document(carId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun validateCarFields(car: CarListing) {
        require(car.brand.trim().isNotEmpty()) { "Унаанын маркасын тандаңыз." }
        require(car.model.trim().isNotEmpty()) { "Унаанын моделин жазыңыз." }
        require(car.year in 1950..2027) { "Чыккан жылы 1950–2027 аралыгында болушу керек." }
        require(car.priceUsd in 1..10_000_000) { "Баасын туура көрсөтүңүз (USD)." }
        require(car.mileageKm in 0..5_000_000) { "Пробег туура эмес." }
        require(car.city.trim().isNotEmpty()) { "Шаарды тандаңыз." }
        require(car.photoUrls.size <= 6) { "Эң көп дегенде 6 сүрөт кошууга болот." }
    }

    // --- Favorites ---

    suspend fun toggleFavorite(car: CarListing, isCurrentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val path = "users/$uid/favorites/${car.id}"
        return try {
            require(car.id.isNotBlank()) { "Жарыя ID жок." }
            val ref = db.collection("users").document(uid).collection("favorites").document(car.id)
            if (isCurrentlyFavorite) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "carId" to car.id,
                    "brand" to car.brand.take(50),
                    "model" to car.model.take(60),
                    "year" to car.year,
                    "priceUsd" to car.priceUsd,
                    "city" to car.city.take(50),
                    "thumbnailUrl" to car.photoUrls.firstOrNull()?.take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFavorite(carId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val path = "users/$uid/favorites/$carId"
        return try {
            db.collection("users").document(uid).collection("favorites").document(carId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Finik Payment Orders & Listing Promotion Activation ---

    suspend fun createPaymentOrder(
        car: CarListing,
        plan: PromotionPlan,
        cardType: String,
        checkout: FinikCheckoutResponse,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val paymentId = checkout.paymentId.ifBlank { UUID.randomUUID().toString() }
        val path = "users/$uid/payments/$paymentId"
        return try {
            val docRef = db.collection("users").document(uid).collection("payments").document(paymentId)
            val payload = mapOf(
                "userId" to uid,
                "paymentId" to paymentId,
                "carId" to car.id,
                "carTitle" to car.fullTitle.take(120),
                "planId" to plan.id,
                "amountKgs" to plan.amountKgs,
                "cardType" to cardType,
                "status" to "PENDING",
                "mode" to checkout.mode,
                "checkoutUrl" to checkout.checkoutUrl?.take(500),
                "note" to checkout.message.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(paymentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmSandboxPaymentAndBoost(order: PaymentOrder): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val paymentPath = "users/$uid/payments/${order.paymentId}"
        return try {
            require(order.mode == "SANDBOX_PREVIEW") { "Реалдуу төлөмдү Finik webhook гана ырастай алат." }
            // Step 1: Mark payment SUCCEEDED in Firestore
            db.collection("users").document(uid).collection("payments").document(order.paymentId)
                .update(
                    mapOf(
                        "status" to "SUCCEEDED",
                        "note" to "Finik Sandbox тесттик төлөм ырасталды",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            // Step 2: Activate promotion tier on car listing (verified by rules via get())
            db.collection("cars").document(order.carId)
                .update(
                    mapOf(
                        "promotionTier" to order.planId,
                        "promotionPaymentId" to order.paymentId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, paymentPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPaymentOrder(paymentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Авторизация жок."))
        val paymentPath = "users/$uid/payments/$paymentId"
        return try {
            db.collection("users").document(uid).collection("payments").document(paymentId)
                .update(
                    mapOf(
                        "status" to "CANCELED",
                        "note" to "Колдонуучу тарабынан жокко чыгарылды",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, paymentPath)
            Result.failure(e)
        }
    }
}
