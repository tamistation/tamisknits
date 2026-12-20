package com.example.tamisknits.features.client.checkout

import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.features.pricing.PricingUseCase
import com.example.tamisknits.models.CartLine
import com.example.tamisknits.models.ClientResult
import com.example.tamisknits.models.PromoCode
import com.example.tamisknits.models.PromoCodeRules
import com.example.tamisknits.models.SavedAddress
import com.example.tamisknits.repository.ClientAddressRepository
import com.example.tamisknits.repository.ClientOrderRepository
import com.example.tamisknits.repository.ClientProductRepository
import com.example.tamisknits.repository.PromoCodeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CheckoutUseCase @Inject constructor(
    private val addressRepository: ClientAddressRepository,
    private val orderRepository: ClientOrderRepository,
    private val productRepository: ClientProductRepository,
    private val promoCodeRepository: PromoCodeRepository,
    private val pricingUseCase: PricingUseCase
) {
    fun getAddresses(clientId: String): Flow<ClientResult<List<SavedAddress>>> =
        addressRepository.getAddresses(clientId)

    fun saveAddress(clientId: String, address: SavedAddress) {
        addressRepository.saveAddress(clientId, address, onSuccess = {}, onFailure = {})
    }

    fun validate(address: SavedAddress, phone: String): Map<CheckoutField, String> = buildMap {
        if (address.fullName.isBlank()) put(
            CheckoutField.FULL_NAME,
            "Please enter the recipient's name"
        )
        if (!isValidPhone(phone)) put(CheckoutField.PHONE, "Please enter a valid phone number")
        if (address.street.isBlank()) put(CheckoutField.STREET, "Please enter your street address")
        if (address.city.isBlank()) put(CheckoutField.CITY, "Please enter your city")
    }

    // Message shown under an applied code when the cart no longer meets its minimum, else null.
    fun minimumShortfallMessage(promo: PromoCode, subtotal: Double): String? =
        if (promo.hasMinOrder && subtotal < promo.minOrderTotal) {
            "Add ${ClientFormat.price(promo.minOrderTotal - subtotal)} more to use this code"
        } else null

    // Looks the code up fresh from Firestore and checks every limit for this customer.
    // onInvalid: the code can't be used; onError: the lookup itself failed (e.g. network).
    fun validatePromoCode(
        rawCode: String,
        clientId: String,
        subtotal: Double,
        onValid: (PromoCode) -> Unit,
        onInvalid: (String) -> Unit,
        onError: (String) -> Unit = onInvalid
    ) {
        val code = PromoCodeRules.normalize(rawCode)
        if (code.isBlank()) {
            onInvalid("Enter a promo code"); return
        }
        promoCodeRepository.getPromoCode(
            code = code,
            onSuccess = { promo ->
                val error = when {
                    promo == null -> "This code doesn't exist"
                    !promo.active -> "This code is no longer available"
                    promo.isExpired() -> "This code has expired"
                    promo.isUsedUp -> "This code is no longer available"
                    promo.percentage !in PromoCodeRules.MIN_PERCENTAGE..PromoCodeRules.MAX_PERCENTAGE ->
                        "This code is no longer available"

                    else -> minimumShortfallMessage(promo, subtotal)
                }
                when {
                    error != null -> onInvalid(error)
                    promo == null -> onInvalid("This code doesn't exist")
                    !promo.onePerCustomer -> onValid(promo)
                    else -> promoCodeRepository.hasRedeemed(
                        code = code,
                        uid = clientId,
                        onSuccess = { used ->
                            if (used) onInvalid("You've already used this code") else onValid(promo)
                        },
                        onFailure = onError
                    )
                }
            },
            onFailure = onError
        )
    }

    // Re-reads the cart's products from the server and checks each variant still has enough
    // stock (it may have changed while the client was checking out). onProblem gets one line
    // per item that can't be bought as is.
    fun checkStock(
        lines: List<CartLine>,
        onOk: () -> Unit,
        onProblem: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        productRepository.getProductsOnce(
            productIds = lines.map { it.item.productId },
            onSuccess = { products ->
                val problems = lines
                    .groupBy { it.item.productId to (it.variant?.variantId ?: it.variantId) }
                    .mapNotNull { (key, group) ->
                        val (productId, variantId) = key
                        val wanted = group.sumOf { it.item.quantity }
                        val line = group.first()
                        val options = listOfNotNull(
                            line.variant?.size?.takeIf { it.isNotBlank() },
                            line.variant?.color?.takeIf { it.isNotBlank() }
                        )
                        val label = if (options.isEmpty()) line.name
                        else "${line.name} (${options.joinToString(" · ")})"
                        val stock = products[productId]?.findVariant(variantId)?.stock
                        when {
                            stock == null -> "$label is no longer available."
                            stock <= 0 -> "$label is sold out."
                            stock < wanted -> "$label: only $stock left, you have $wanted in your cart."
                            else -> null
                        }
                    }
                if (problems.isEmpty()) onOk() else onProblem(problems.joinToString("\n"))
            },
            onFailure = onError
        )
    }

    // Stock is checked first, then a promo code (if any) is validated again (it may have
    // expired or run out while the client was filling the form). onStockProblem / onPromoChanged
    // get a message (onPromoChanged also the fresh code, null if it can no longer be used) and
    // the order is not placed in those cases.
    fun placeOrder(
        clientId: String,
        lines: List<CartLine>,
        address: SavedAddress,
        phone: String,
        paymentMethod: String,
        orderNotes: String,
        promo: PromoCode?,
        onSuccess: (String) -> Unit,
        onPromoChanged: (PromoCode?, String) -> Unit,
        onStockProblem: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        checkStock(
            lines = lines,
            onOk = {
                placeCheckedOrder(
                    clientId, lines, address, phone, paymentMethod, orderNotes, promo,
                    onSuccess, onPromoChanged, onFailure
                )
            },
            onProblem = onStockProblem,
            onError = onFailure
        )
    }

    private fun placeCheckedOrder(
        clientId: String,
        lines: List<CartLine>,
        address: SavedAddress,
        phone: String,
        paymentMethod: String,
        orderNotes: String,
        promo: PromoCode?,
        onSuccess: (String) -> Unit,
        onPromoChanged: (PromoCode?, String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val items = lines.map { it.toOrderItem() }

        fun submit(validPromo: PromoCode?) {
            val percentage = validPromo?.percentage?.toDouble() ?: 0.0
            val pricing = pricingUseCase.calculatePricing(items, percentage)
            orderRepository.placeOrder(
                clientId = clientId,
                items = items,
                totalPrice = pricing.total,
                shippingAddress = address.copy(phone = phone.trim()).toShippingAddress(),
                paymentMethod = paymentMethod,
                orderNotes = orderNotes.trim(),
                cartIds = lines.map { it.item.cartId },
                promoCode = validPromo?.code.orEmpty(),
                discountPercentage = percentage,
                recordRedemption = validPromo?.onePerCustomer == true,
                onSuccess = onSuccess,
                onFailure = onFailure
            )
        }

        if (promo == null) {
            submit(null); return
        }
        val subtotal = items.sumOf { it.price * it.quantity }
        validatePromoCode(
            rawCode = promo.code,
            clientId = clientId,
            subtotal = subtotal,
            onValid = { fresh ->
                if (fresh.percentage != promo.percentage) {
                    onPromoChanged(
                        fresh,
                        "The discount for ${fresh.code} changed to ${fresh.percentage}%. Please check your total."
                    )
                } else {
                    submit(fresh)
                }
            },
            onInvalid = { message -> onPromoChanged(null, message) },
            onError = onFailure
        )
    }

    private fun isValidPhone(phone: String): Boolean {
        val digits = phone.count { it.isDigit() }
        return digits in 7..15 && phone.all { it.isDigit() || it in "+-() " }
    }
}
