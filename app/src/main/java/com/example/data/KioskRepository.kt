package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class KioskRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.queenpos_firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: error("Debes iniciar sesión con Google antes de acceder a Firestore.")
        check(uid == expectedUserId) {
            "La sesión activa cambió; operación cancelada por seguridad."
        }
        return uid
    }

    fun observeConfig(userId: String): Flow<KioskConfig> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                val data = snapshot.data
                if (!snapshot.exists() || data == null) {
                    KioskConfig(tableCount = 0, dollarRate = KioskConfig.DEFAULT_DOLLAR_RATE)
                } else {
                    val tableCount = (data["tableCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    val dollarRate = (data["dollarRate"] as? Number)?.toDouble()
                        ?.takeIf { it > 0.0 } ?: KioskConfig.DEFAULT_DOLLAR_RATE
                    KioskConfig(tableCount = tableCount, dollarRate = dollarRate)
                }
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.GET, path, userId)
                throw error
            }
    }

    fun observeProducts(userId: String): Flow<List<Product>> {
        val path = "users/$userId/products"
        return db.collection("users").document(userId).collection("products")
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents
                    .mapNotNull { it.toProductSafe() }
                    .sortedWith(compareBy<Product> { it.sortOrder }.thenBy { it.name.lowercase() })
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.LIST, path, userId)
                throw error
            }
    }

    fun observeOrder(userId: String, orderId: String): Flow<KioskOrder?> {
        val path = "users/$userId/kiosk_orders/$orderId"
        return db.collection("users").document(userId)
            .collection("kiosk_orders").document(orderId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null else snapshot.toKioskOrderSafe()
            }
            .catch { error ->
                logIfStillSignedIn(error, OperationType.GET, path, userId)
                throw error
            }
    }

    suspend fun createKioskOrder(
        userId: String,
        rawCustomerName: String,
        serviceType: ServiceType,
        selectedTableNumber: Int,
        rawNotes: String,
        cartItems: List<CartItem>,
    ): Result<CreatedOrderResult> {
        val orderId = "k_" + UUID.randomUUID().toString().replace("-", "").take(20)
        val path = "users/$userId/kiosk_orders/$orderId"

        return try {
            val uid = requireUserId(userId)
            require(cartItems.isNotEmpty()) { "Tu carrito está vacío." }

            val customerName = rawCustomerName.trim().take(MAX_CUSTOMER_NAME_LENGTH)
                .ifBlank { DEFAULT_CUSTOMER_NAME }

            val tableName = when (serviceType) {
                ServiceType.DINE_IN -> "Mesa ${selectedTableNumber.coerceAtLeast(1)}".take(MAX_TABLE_NAME_LENGTH)
                ServiceType.TAKEOUT -> TAKEOUT_LABEL
            }

            val notes = rawNotes.trim().take(MAX_NOTES_LENGTH)
            val totalMxn = roundCurrency(cartItems.sumOf { it.subtotalMxn })
            val orderNumber = generateOrderNumber()
            val createdAtMillis = System.currentTimeMillis()

            val itemsPayload = cartItems.map { item ->
                mapOf(
                    "productId" to item.product.id,
                    "productName" to item.product.name,
                    "emoji" to item.product.emoji,
                    "quantity" to item.quantity,
                    "unitPrice" to roundCurrency(item.product.price),
                )
            }

            // Strictly EXACT schema required by Queen POS Firestore security rules (NO "id" or extra fields)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "customerName" to customerName,
                "serviceType" to serviceType.firestoreValue,
                "tableName" to tableName,
                "status" to OrderStatus.PENDING.firestoreValue,
                "total" to totalMxn,
                "notes" to notes,
                "items" to itemsPayload,
                "createdAtMillis" to createdAtMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            db.collection("users").document(uid)
                .collection("kiosk_orders").document(orderId)
                .set(payload)
                .await()

            val initialSnapshot = KioskOrder(
                id = orderId,
                userId = uid,
                orderNumber = orderNumber,
                customerName = customerName,
                serviceType = serviceType.firestoreValue,
                tableName = tableName,
                status = OrderStatus.PENDING.firestoreValue,
                total = totalMxn,
                notes = notes,
                items = cartItems.map {
                    KioskOrderItem(
                        productId = it.product.id,
                        productName = it.product.name,
                        emoji = it.product.emoji,
                        quantity = it.quantity,
                        unitPrice = roundCurrency(it.product.price),
                    )
                },
                createdAtMillis = createdAtMillis,
            )

            Result.success(
                CreatedOrderResult(
                    orderId = orderId,
                    orderNumber = orderNumber,
                    snapshot = initialSnapshot,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logIfStillSignedIn(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUserId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUserId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun generateOrderNumber(): Int {
        // Readable 4-to-5 digit order number guaranteed strictly between 1 and 999999
        val timePart = (System.currentTimeMillis() % 89000L).toInt()
        return (timePart + 1000).coerceIn(1, 999999)
    }

    companion object {
        const val MAX_CUSTOMER_NAME_LENGTH = 60
        const val MAX_TABLE_NAME_LENGTH = 40
        const val MAX_NOTES_LENGTH = 240
        const val DEFAULT_CUSTOMER_NAME = "Cliente"
        const val TAKEOUT_LABEL = "Para llevar"
    }
}
