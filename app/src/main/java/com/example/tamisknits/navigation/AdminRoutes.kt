package com.example.tamisknits.navigation

import android.annotation.SuppressLint
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

sealed interface AdminRoute {
    //closed list
    @Serializable
    data object Dashboard : AdminRoute

    @Serializable
    data object Orders : AdminRoute
    @Serializable
    data object Support : AdminRoute
    @Serializable
    data object Settings : AdminRoute

    @Serializable
    data object Products : AdminRoute
    @Serializable
    data class TicketChat(val ticketId: String) : AdminRoute
    @Serializable
    data class OrderSummary(val orderId: String) : AdminRoute

    @Serializable
    data object AddProduct : AdminRoute

    @Serializable
    data class EditProduct(val productId: String) : AdminRoute

    @Serializable
    data object UserManagement : AdminRoute

    @Serializable
    data class UserDetails(val uid: String) : AdminRoute

    @Serializable
    data class EditUser(val uid: String) : AdminRoute

    @Serializable
    data object AddDelivery : AdminRoute

    @Serializable
    data object HomeCarousel : AdminRoute

    @Serializable
    data object CustomRequests : AdminRoute

    @Serializable
    data class CustomRequestDetails(val requestId: String) : AdminRoute

    @Serializable
    data object PromoCodes : AdminRoute

    // code = null creates a new discount code.
    @Serializable
    data class PromoCodeEdit(val code: String? = null) : AdminRoute
}

val NavBackStackEntry.currentAdminRoute: AdminRoute?
    @SuppressLint("RestrictedApi")
    get() = when {
        destination.hasRoute<AdminRoute.Dashboard>() -> toRoute<AdminRoute.Dashboard>()
        destination.hasRoute<AdminRoute.Orders>() -> toRoute<AdminRoute.Orders>()
        destination.hasRoute<AdminRoute.Products>() -> toRoute<AdminRoute.Products>()
        destination.hasRoute<AdminRoute.AddProduct>() -> toRoute<AdminRoute.AddProduct>()
        destination.hasRoute<AdminRoute.EditProduct>() -> toRoute<AdminRoute.EditProduct>()
        destination.hasRoute<AdminRoute.Support>() -> toRoute<AdminRoute.Support>()
        destination.hasRoute<AdminRoute.Settings>() -> toRoute<AdminRoute.Settings>()
        destination.hasRoute<AdminRoute.TicketChat>() -> toRoute<AdminRoute.TicketChat>()
        destination.hasRoute<AdminRoute.OrderSummary>() -> toRoute<AdminRoute.OrderSummary>()
        destination.hasRoute<AdminRoute.UserManagement>() -> toRoute<AdminRoute.UserManagement>()
        destination.hasRoute<AdminRoute.UserDetails>() -> toRoute<AdminRoute.UserDetails>()
        destination.hasRoute<AdminRoute.HomeCarousel>() -> toRoute<AdminRoute.HomeCarousel>()
        destination.hasRoute<AdminRoute.CustomRequests>() -> toRoute<AdminRoute.CustomRequests>()
        destination.hasRoute<AdminRoute.CustomRequestDetails>() -> toRoute<AdminRoute.CustomRequestDetails>()
        destination.hasRoute<AdminRoute.PromoCodes>() -> toRoute<AdminRoute.PromoCodes>()
        destination.hasRoute<AdminRoute.PromoCodeEdit>() -> toRoute<AdminRoute.PromoCodeEdit>()
        else -> null
    }