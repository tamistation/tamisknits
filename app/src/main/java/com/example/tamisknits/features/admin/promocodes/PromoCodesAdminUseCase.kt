package com.example.tamisknits.features.admin.promocodes

import com.example.tamisknits.models.PromoCode
import com.example.tamisknits.models.PromoCodeRules
import com.example.tamisknits.repository.PromoCodeRepository
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject

enum class PromoField { CODE, PERCENTAGE, EXPIRY, MIN_ORDER, MAX_USES }

// Raw text the admin typed; turned into a PromoCode once it validates.
data class PromoCodeForm(
    val code: String = "",
    val percentage: String = "",
    val expiresAt: Long? = null,
    val minOrderTotal: String = "",
    val maxUses: String = "",
    val onePerCustomer: Boolean = false,
    val active: Boolean = true
)

class PromoCodesAdminUseCase @Inject constructor(
    private val repository: PromoCodeRepository
) {
    fun getPromoCodes(): Flow<Result<List<PromoCode>>> = repository.getPromoCodes()

    fun getPromoCode(code: String, onSuccess: (PromoCode?) -> Unit, onFailure: (String) -> Unit) =
        repository.getPromoCode(code, onSuccess, onFailure)

    fun toForm(promo: PromoCode) = PromoCodeForm(
        code = promo.code,
        percentage = promo.percentage.toString(),
        expiresAt = promo.expiresAt.takeIf { promo.hasExpiry },
        minOrderTotal = if (promo.hasMinOrder) formatAmount(promo.minOrderTotal) else "",
        maxUses = if (promo.hasMaxUses) promo.maxUses.toString() else "",
        onePerCustomer = promo.onePerCustomer,
        active = promo.active
    )

    // Returns an error per invalid field; empty map = valid. When editing, usedCount is the
    // code's current usage (max uses can't go below it) and an unchanged expiry isn't re-checked,
    // so an already-expired code can still be edited or switched off.
    fun validate(
        form: PromoCodeForm,
        usedCount: Int,
        originalExpiresAt: Long? = null,
        now: Long = System.currentTimeMillis()
    ): Map<PromoField, String> = buildMap {
        val code = form.code.trim()
        when {
            code.isBlank() -> put(PromoField.CODE, "Enter a code")
            code.length !in PromoCodeRules.MIN_CODE_LENGTH..PromoCodeRules.MAX_CODE_LENGTH ->
                put(
                    PromoField.CODE,
                    "Use ${PromoCodeRules.MIN_CODE_LENGTH}–${PromoCodeRules.MAX_CODE_LENGTH} characters"
                )

            code != PromoCodeRules.normalize(code) ->
                put(PromoField.CODE, "Use letters and numbers only")
        }

        val percentage = form.percentage.trim().toIntOrNull()
        if (percentage == null ||
            percentage !in PromoCodeRules.MIN_PERCENTAGE..PromoCodeRules.MAX_PERCENTAGE
        ) {
            put(
                PromoField.PERCENTAGE,
                "Enter a whole number from ${PromoCodeRules.MIN_PERCENTAGE} to ${PromoCodeRules.MAX_PERCENTAGE}"
            )
        }

        if (form.expiresAt != null && form.expiresAt != originalExpiresAt && form.expiresAt < now) {
            put(PromoField.EXPIRY, "Pick today or a later date")
        }

        if (form.minOrderTotal.isNotBlank()) {
            val min = form.minOrderTotal.trim().toDoubleOrNull()
            if (min == null || min <= 0.0 || min > MAX_MIN_ORDER) {
                put(PromoField.MIN_ORDER, "Enter an amount between 0 and $MAX_MIN_ORDER")
            }
        }

        if (form.maxUses.isNotBlank()) {
            val max = form.maxUses.trim().toIntOrNull()
            when {
                max == null || max < 1 || max > MAX_USES ->
                    put(PromoField.MAX_USES, "Enter a whole number from 1 to $MAX_USES")

                max < usedCount ->
                    put(
                        PromoField.MAX_USES,
                        "Already used $usedCount times. Enter $usedCount or more"
                    )
            }
        }
    }

    // Call only after validate() returned no errors.
    fun toPromoCode(form: PromoCodeForm): PromoCode = PromoCode(
        code = form.code.trim(),
        percentage = form.percentage.trim().toInt(),
        active = form.active,
        expiresAt = form.expiresAt ?: 0L,
        minOrderTotal = form.minOrderTotal.trim().toDoubleOrNull() ?: 0.0,
        maxUses = form.maxUses.trim().toIntOrNull() ?: 0,
        onePerCustomer = form.onePerCustomer
    )

    fun create(promo: PromoCode, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        repository.createPromoCode(promo, onSuccess, onFailure)

    fun isDuplicateCodeError(error: String): Boolean = error == PromoCodeRepository.CODE_EXISTS

    fun update(promo: PromoCode, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        repository.updatePromoCode(promo, onSuccess, onFailure)

    fun delete(code: String, onSuccess: () -> Unit, onFailure: (String) -> Unit) =
        repository.deletePromoCode(code, onSuccess, onFailure)

    // The DatePicker works in UTC midnights. A code stays valid through the whole chosen day,
    // so the picked date is stored as 23:59:59.999 local time.
    fun endOfDayFromPicker(utcMillis: Long): Long {
        val utc =
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
        return Calendar.getInstance().apply {
            clear()
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH),
                23,
                59,
                59
            )
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    // Inverse of endOfDayFromPicker, to pre-select a stored date in the picker.
    fun pickerMillisFrom(localMillis: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    // UTC midnight of today, for blocking past dates in the picker.
    fun todayPickerMillis(): Long = pickerMillisFrom(System.currentTimeMillis())

    private fun formatAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    companion object {
        const val MAX_MIN_ORDER = 100_000
        const val MAX_USES = 1_000_000
    }
}
