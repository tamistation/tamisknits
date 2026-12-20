package com.example.tamisknits.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Splash : AppRoute

    @Serializable
    data object Onboarding : AppRoute

    // returnToProductId: a guest who signs in from a product page goes back to that product.
    @Serializable
    // accountBlocked: arrived here because the account was blocked while signed in.
    data class Login(
        val returnToProductId: String? = null,
        val accountBlocked: Boolean = false
    ) : AppRoute
    @Serializable
    data class Register(val returnToProductId: String? = null) : AppRoute
    @Serializable
    data object AdminHome : AppRoute

    // openProductId: product to open on top of Home (after a guest signs in from it).
    @Serializable
    data class ClientHome(val openProductId: String? = null) : AppRoute
    @Serializable
    data object DeliveryHome : AppRoute
}