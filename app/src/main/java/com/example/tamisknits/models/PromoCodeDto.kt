package com.example.tamisknits.models

// PromoCodes/{code}: the document id is the code itself, in uppercase.
// Optional limits use 0 for "not set" (expiresAt / minOrderTotal / maxUses are absent in Firestore).
data class PromoCode(
    val code: String = "",
    val percentage: Int = 0,
    val active: Boolean = true,
    val expiresAt: Long = 0L,
    val minOrderTotal: Double = 0.0,
    val maxUses: Int = 0,
    val usedCount: Int = 0,
    val onePerCustomer: Boolean = false,
    val createdAt: Long = 0L
) {
    val hasExpiry: Boolean get() = expiresAt > 0L
    val hasMinOrder: Boolean get() = minOrderTotal > 0.0
    val hasMaxUses: Boolean get() = maxUses > 0

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = hasExpiry && now > expiresAt
    val isUsedUp: Boolean get() = hasMaxUses && usedCount >= maxUses

    fun status(now: Long = System.currentTimeMillis()): PromoCodeStatus = when {
        !active -> PromoCodeStatus.INACTIVE
        isExpired(now) -> PromoCodeStatus.EXPIRED
        isUsedUp -> PromoCodeStatus.USED_UP
        else -> PromoCodeStatus.ACTIVE
    }

    val usesLabel: String
        get() = if (hasMaxUses) "$usedCount / $maxUses" else "$usedCount used"
}

enum class PromoCodeStatus(val label: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    EXPIRED("Expired"),
    USED_UP("Used up")
}

object PromoCodeRules {
    const val MIN_CODE_LENGTH = 3
    const val MAX_CODE_LENGTH = 20
    const val MIN_PERCENTAGE = 1
    const val MAX_PERCENTAGE = 90

    // Codes are letters and digits only, always uppercase.
    fun normalize(input: String): String =
        input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(MAX_CODE_LENGTH)
}
