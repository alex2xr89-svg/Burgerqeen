package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class KioskCategory(
    val id: String,
    val label: String,
    val emoji: String,
)

object KioskCategories {
    val sections: List<KioskCategory> = listOf(
        KioskCategory("Hamburguesas", "Hamburguesas", "🍔"),
        KioskCategory("Hotdogs", "Hotdogs", "🔥"),
        KioskCategory("Hotdogs Costco", "Hotdogs Costco", "🌭"),
        KioskCategory("Papas", "Papas", "🍟"),
        KioskCategory("Nachos", "Nachos", "🧀"),
        KioskCategory("Extras", "Extras", "➕"),
        KioskCategory("Mega combos", "Mega combos", "👑"),
        KioskCategory("Promociones", "Promociones", "🎉"),
    )

    fun findById(id: String?): KioskCategory? =
        sections.firstOrNull { it.id.equals(id, ignoreCase = true) }
}

@Keep
@IgnoreExtraProperties
data class KioskConfig(
    val tableCount: Int = 0,
    val dollarRate: Double = DEFAULT_DOLLAR_RATE,
) {
    companion object {
        const val DEFAULT_DOLLAR_RATE = 18.0
    }
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "🍽️",
    val price: Double = 0.0,
    val category: String = "",
    val stock: Int = 0,
    val comboIds: List<String> = emptyList(),
    val sortOrder: Int = 0,
) {
    val isCombo: Boolean get() = comboIds.isNotEmpty()

    fun effectiveStock(productsById: Map<String, Product>): Int {
        if (comboIds.isEmpty()) return stock.coerceAtLeast(0)
        val counts = comboIds.groupingBy { it }.eachCount()
        return counts.minOfOrNull { (ingredientId, needed) ->
            val ingredientStock = productsById[ingredientId]?.stock?.coerceAtLeast(0) ?: 0
            if (needed > 0) ingredientStock / needed else ingredientStock
        }?.coerceAtLeast(0) ?: 0
    }
}

data class CartItem(
    val product: Product,
    val quantity: Int,
    val maxAvailable: Int,
) {
    val subtotalMxn: Double get() = roundCurrency(product.price * quantity)
}

enum class ServiceType(val firestoreValue: String) {
    DINE_IN("DINE_IN"),
    TAKEOUT("TAKEOUT"),
}

enum class OrderStatus(val firestoreValue: String) {
    PENDING("PENDING"),
    PREPARING("PREPARING"),
    READY("READY"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromRaw(raw: String?): OrderStatus = when (raw?.trim()?.uppercase()) {
            "PENDING", "PENDIENTE" -> PENDING
            "PREPARING", "IN_KITCHEN", "IN_PROGRESS", "COOKING", "EN_COCINA" -> PREPARING
            "READY", "LISTO" -> READY
            "COMPLETED", "COMPLETE", "DELIVERED", "COMPLETADO" -> COMPLETED
            "CANCELLED", "CANCELED", "CANCELADO" -> CANCELLED
            else -> PENDING
        }
    }
}

@Keep
@IgnoreExtraProperties
data class KioskOrderItem(
    val productId: String = "",
    val productName: String = "",
    val emoji: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0,
)

@Keep
@IgnoreExtraProperties
data class KioskOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: Int = 0,
    val customerName: String = "Cliente",
    val serviceType: String = ServiceType.DINE_IN.firestoreValue,
    val tableName: String = "Mesa 1",
    val status: String = OrderStatus.PENDING.firestoreValue,
    val total: Double = 0.0,
    val notes: String = "",
    val items: List<KioskOrderItem> = emptyList(),
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedServiceType: ServiceType
        get() = if (serviceType.equals(ServiceType.TAKEOUT.firestoreValue, ignoreCase = true)) {
            ServiceType.TAKEOUT
        } else {
            ServiceType.DINE_IN
        }
}

data class CreatedOrderResult(
    val orderId: String,
    val orderNumber: Int,
    val snapshot: KioskOrder,
)

fun roundCurrency(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun convertMxnToUsd(mxn: Double, dollarRate: Double): Double {
    val safeRate = if (dollarRate > 0.0) dollarRate else KioskConfig.DEFAULT_DOLLAR_RATE
    return roundCurrency(mxn / safeRate)
}

fun DocumentSnapshot.toProductSafe(): Product? {
    val data = data ?: return null
    val rawName = (data["name"] as? String)?.trim().orEmpty()
    if (rawName.isEmpty()) return null
    val rawEmoji = (data["emoji"] as? String)?.trim().orEmpty().ifEmpty { "🍽️" }
    val rawPrice = (data["price"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
    val rawCategory = (data["category"] as? String)?.trim().orEmpty()
    val rawStock = (data["stock"] as? Number)?.toInt() ?: 0
    val rawComboIds = (data["comboIds"] as? List<*>)
        ?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotEmpty) }
        .orEmpty()
    val rawSortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0

    return Product(
        id = id,
        name = rawName,
        emoji = rawEmoji,
        price = rawPrice,
        category = rawCategory,
        stock = rawStock,
        comboIds = rawComboIds,
        sortOrder = rawSortOrder,
    )
}

fun DocumentSnapshot.toKioskOrderSafe(): KioskOrder? {
    val data = data ?: return null
    val rawItems = (data["items"] as? List<*>)?.mapNotNull { entry ->
        val map = entry as? Map<*, *> ?: return@mapNotNull null
        KioskOrderItem(
            productId = (map["productId"] as? String).orEmpty(),
            productName = (map["productName"] as? String).orEmpty(),
            emoji = (map["emoji"] as? String).orEmpty().ifEmpty { "🍽️" },
            quantity = (map["quantity"] as? Number)?.toInt() ?: 1,
            unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0,
        )
    }.orEmpty()

    return KioskOrder(
        id = id,
        userId = (data["userId"] as? String).orEmpty(),
        orderNumber = (data["orderNumber"] as? Number)?.toInt() ?: 0,
        customerName = (data["customerName"] as? String).orEmpty().ifBlank { "Cliente" },
        serviceType = (data["serviceType"] as? String).orEmpty().ifBlank { ServiceType.DINE_IN.firestoreValue },
        tableName = (data["tableName"] as? String).orEmpty().ifBlank { "Para llevar" },
        status = (data["status"] as? String).orEmpty().ifBlank { OrderStatus.PENDING.firestoreValue },
        total = (data["total"] as? Number)?.toDouble() ?: 0.0,
        notes = (data["notes"] as? String).orEmpty(),
        items = rawItems,
        createdAtMillis = (data["createdAtMillis"] as? Number)?.toLong() ?: 0L,
        createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
}
