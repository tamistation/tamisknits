package com.example.tamisknits.repository

import com.example.tamisknits.models.PromoCode
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.util.Date

internal fun DocumentSnapshot.toPromoCode(): PromoCode = PromoCode(
    code = id,
    percentage = (get("percentage") as? Number)?.toInt() ?: 0,
    active = getBoolean("active") ?: false,
    expiresAt = millis("expiresAt"),
    minOrderTotal = (get("minOrderTotal") as? Number)?.toDouble() ?: 0.0,
    maxUses = (get("maxUses") as? Number)?.toInt() ?: 0,
    usedCount = (get("usedCount") as? Number)?.toInt() ?: 0,
    onePerCustomer = getBoolean("onePerCustomer") ?: false,
    createdAt = millis("createdAt")
)

// Fields the admin edits. Unset optional limits are removed (FieldValue.delete) on update and
// left out on create. usedCount and createdAt are never part of this map, so editing a code
// can't reset its usage.
internal fun PromoCode.toEditableFields(forUpdate: Boolean): Map<String, Any> = buildMap {
    put("percentage", percentage)
    put("active", active)
    put("onePerCustomer", onePerCustomer)
    optional("expiresAt", hasExpiry, forUpdate) { Timestamp(Date(expiresAt)) }
    optional("minOrderTotal", hasMinOrder, forUpdate) { minOrderTotal }
    optional("maxUses", hasMaxUses, forUpdate) { maxUses }
}

private inline fun MutableMap<String, Any>.optional(
    key: String,
    isSet: Boolean,
    forUpdate: Boolean,
    value: () -> Any
) {
    when {
        isSet -> put(key, value())
        forUpdate -> put(key, FieldValue.delete())
    }
}
