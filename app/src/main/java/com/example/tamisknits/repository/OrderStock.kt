package com.example.tamisknits.repository

import com.example.tamisknits.models.OrderStatuses
import com.google.firebase.firestore.DocumentSnapshot

// Stock is taken when an admin confirms an order (pending -> confirmed) and given back when a
// confirmed order goes back to pending or is cancelled. Orders.stockDeducted records which side
// of that we're on, so stock is never taken or returned twice.
internal enum class StockAction { DEDUCT, RETURN, NONE }

internal fun stockActionFor(
    fromStatus: String,
    toStatus: String,
    isCustomOrder: Boolean,
    stockDeducted: Boolean
): StockAction = when {
    isCustomOrder || fromStatus == toStatus -> StockAction.NONE
    // Only on this exact transition, so orders confirmed before stock tracking existed (no
    // stockDeducted field) are never deducted retroactively.
    fromStatus == OrderStatuses.PENDING && toStatus == OrderStatuses.CONFIRMED && !stockDeducted ->
        StockAction.DEDUCT

    (toStatus == OrderStatuses.PENDING || toStatus == OrderStatuses.CANCELLED) && stockDeducted ->
        StockAction.RETURN

    else -> StockAction.NONE
}

// One product variant's total quantity in an order (items for the same variant are summed).
internal data class StockLine(
    val productId: String,
    val variantId: String,
    val quantity: Int,
    val label: String
)

internal fun DocumentSnapshot.stockLines(): List<StockLine> =
    (get("items") as? List<*>).orEmpty()
        .mapNotNull { it as? Map<*, *> }
        .mapNotNull { item ->
            val productId = item["productId"] as? String
            val quantity = (item["quantity"] as? Number)?.toInt() ?: 0
            if (productId.isNullOrBlank() || quantity <= 0) return@mapNotNull null
            val name = (item["name"] as? String).orEmpty().ifBlank { "A product" }
            val options = listOf(item["size"], item["color"])
                .mapNotNull { (it as? String)?.takeIf(String::isNotBlank) }
            StockLine(
                productId = productId,
                variantId = (item["variantId"] as? String).orEmpty(),
                quantity = quantity,
                label = if (options.isEmpty()) name else "$name (${options.joinToString(" · ")})"
            )
        }
        .groupBy { it.productId to it.variantId }
        .map { (_, lines) -> lines.first().copy(quantity = lines.sumOf { it.quantity }) }

// Thrown inside the transaction when the order can't be confirmed; aborts it with no writes.
class StockShortageException(message: String) : Exception(message)

// The raw variant maps of a product, with every field kept, so only "stock" changes on write.
@Suppress("UNCHECKED_CAST")
private fun DocumentSnapshot.rawVariants(): MutableList<MutableMap<String, Any?>> =
    (get("variants") as? List<*>).orEmpty()
        .map { (it as? Map<String, Any?>)?.toMutableMap() ?: mutableMapOf() }
        .toMutableList()

private fun MutableMap<String, Any?>.stock(): Int = (this["stock"] as? Number)?.toInt() ?: 0

// New variant lists per productId with the order's quantities taken out. Throws
// StockShortageException (listing every problem) if anything is missing or short.
internal fun deductedVariants(
    lines: List<StockLine>,
    products: Map<String, DocumentSnapshot>
): Map<String, List<Map<String, Any?>>> {
    val problems = mutableListOf<String>()
    val result = mutableMapOf<String, MutableList<MutableMap<String, Any?>>>()
    for (line in lines) {
        val product = products[line.productId]?.takeIf { it.exists() }
        if (product == null) {
            problems += "${line.label} is no longer in the shop."
            continue
        }
        val variants = result.getOrPut(line.productId) { product.rawVariants() }
        val variant = variants.firstOrNull { it["variantId"] == line.variantId }
        when {
            variant == null -> problems += "${line.label} is no longer available."
            variant.stock() < line.quantity -> problems +=
                "Not enough stock for ${line.label}: ${variant.stock()} left, ${line.quantity} ordered."

            else -> variant["stock"] = variant.stock() - line.quantity
        }
    }
    if (problems.isNotEmpty()) throw StockShortageException(problems.joinToString("\n"))
    return result
}

// New variant lists per productId with the order's quantities added back. Products or variants
// deleted since the order was confirmed are skipped.
internal fun returnedVariants(
    lines: List<StockLine>,
    products: Map<String, DocumentSnapshot>
): Map<String, List<Map<String, Any?>>> {
    val result = mutableMapOf<String, MutableList<MutableMap<String, Any?>>>()
    for (line in lines) {
        val product = products[line.productId]?.takeIf { it.exists() } ?: continue
        val variants = result.getOrPut(line.productId) { product.rawVariants() }
        val variant = variants.firstOrNull { it["variantId"] == line.variantId } ?: continue
        variant["stock"] = variant.stock() + line.quantity
    }
    return result
}
