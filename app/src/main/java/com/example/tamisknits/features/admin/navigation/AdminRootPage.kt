package com.example.tamisknits.features.admin.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.tamisknits.features.admin.customrequests.details.CustomRequestAdminDetailsPage
import com.example.tamisknits.features.admin.customrequests.list.CustomRequestsAdminPage
import com.example.tamisknits.features.admin.dashboard.DashboardPage
import com.example.tamisknits.features.admin.homecarousel.HomeCarouselPage
import com.example.tamisknits.features.admin.orders.OrderManagementPage
import com.example.tamisknits.features.admin.ordersummary.OrderSummaryPage
import com.example.tamisknits.features.admin.products.add.AddProductPage
import com.example.tamisknits.features.admin.products.edit.EditProductPage
import com.example.tamisknits.features.admin.products.productmanagement.ProductManagementPage
import com.example.tamisknits.features.admin.promocodes.edit.PromoCodeEditPage
import com.example.tamisknits.features.admin.promocodes.list.PromoCodesAdminPage
import com.example.tamisknits.features.admin.settings.SettingsPage
import com.example.tamisknits.features.admin.support.chat.TicketChatPage
import com.example.tamisknits.features.admin.support.list.SupportPage
import com.example.tamisknits.features.admin.userManagement.UserManagementPage
import com.example.tamisknits.features.admin.userManagement.addDelivery.AddDeliveryPage
import com.example.tamisknits.features.admin.userManagement.details.UserDetailsPage

import com.example.tamisknits.features.admin.userManagement.edit.EditUserPage
import com.example.tamisknits.navigation.AdminRoute
import com.example.tamisknits.navigation.currentAdminRoute


@Composable
fun AdminRootPage(onLoggedOut: () -> Unit) {
    val innerNavController: NavHostController = rememberNavController()
    val backStackEntry by innerNavController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.currentAdminRoute
    val isTopLevel = currentRoute is AdminRoute.Dashboard ||
            currentRoute is AdminRoute.Orders ||
            currentRoute is AdminRoute.Products ||
            currentRoute is AdminRoute.Support ||
            currentRoute is AdminRoute.Settings

    Scaffold(
        bottomBar = {
            if (isTopLevel) {
                AdminBottomNav(
                    currentRoute = currentRoute,
                    onRouteSelected = { route ->
                        innerNavController.navigate(route) {
                            popUpTo(innerNavController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(Modifier
            .fillMaxSize()
            .padding(innerPadding)) {
            NavHost(
                navController = innerNavController,
                startDestination = AdminRoute.Dashboard,
            ) {
                composable<AdminRoute.Dashboard> {
                    // Tab destinations switch tabs exactly like the bottom bar does.
                    DashboardPage(
                        viewModel = hiltViewModel(),
                        onOpenOrders = {
                            innerNavController.navigate(AdminRoute.Orders) {
                                popUpTo(innerNavController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenSupport = {
                            innerNavController.navigate(AdminRoute.Support) {
                                popUpTo(innerNavController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenProducts = {
                            innerNavController.navigate(AdminRoute.Products) {
                                popUpTo(innerNavController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenCustomRequests = {
                            innerNavController.navigate(AdminRoute.CustomRequests)
                        },
                        onEditProduct = { productId ->
                            innerNavController.navigate(AdminRoute.EditProduct(productId))
                        }
                    )
                }
                composable<AdminRoute.Orders> {
                    OrderManagementPage(
                        viewModel = hiltViewModel(),
                        onOrderClick = { orderId ->
                            innerNavController.navigate(
                                AdminRoute.OrderSummary(
                                    orderId
                                )
                            )
                        })
                }
                composable<AdminRoute.Products> {
                    ProductManagementPage(
                        viewModel = hiltViewModel(),
                        onAddProductClick = {
                            innerNavController.navigate(
                                AdminRoute.AddProduct
                            )
                        },
                        onEditProductClick = { productId ->
                            innerNavController.navigate(
                                AdminRoute.EditProduct(productId)
                            )
                        }
                    )
                }
                composable<AdminRoute.AddProduct> {
                    AddProductPage(
                        viewModel = hiltViewModel(),
                        onProductAdded = {
                            innerNavController.popBackStack()
                        },
                        onBackClick = {
                            innerNavController.popBackStack()
                        }
                    )
                }

                composable<AdminRoute.EditProduct> { backStackEntry ->
                    val route = backStackEntry.toRoute<AdminRoute.EditProduct>()

                    EditProductPage(
                        productId = route.productId,
                        viewModel = hiltViewModel(),
                        onProductUpdated = {
                            innerNavController.popBackStack()
                        },
                        onBackClick = {
                            innerNavController.popBackStack()
                        }
                    )
                }

                composable<AdminRoute.OrderSummary> { backStackEntry ->
                    val route = backStackEntry.toRoute<AdminRoute.OrderSummary>()
                    OrderSummaryPage(
                        orderId = route.orderId,
                        viewModel = hiltViewModel(),
                        onBackClick = { innerNavController.popBackStack() }
                    )
                }



                composable<AdminRoute.Support> {
                    SupportPage(
                        viewModel = hiltViewModel(),
                        onOpenTicket = { ticketId, _, _ ->
                            innerNavController.navigate(AdminRoute.TicketChat(ticketId))
                        }
                    )
                }

                composable<AdminRoute.TicketChat> {
                    TicketChatPage(
                        viewModel = hiltViewModel(),
                        onBack = { innerNavController.popBackStack() },
                        onClosed = { innerNavController.popBackStack() },
                    )
                }

                composable<AdminRoute.Settings> {
                    SettingsPage(
                        viewModel = hiltViewModel(),
                        onUserManagementClick = {
                            innerNavController.navigate(
                                AdminRoute.UserManagement
                            )
                        },
                        onCustomRequestsClick = {
                            innerNavController.navigate(AdminRoute.CustomRequests)
                        },
                        onHomeCarouselClick = {
                            innerNavController.navigate(AdminRoute.HomeCarousel)
                        },
                        onPromoCodesClick = {
                            innerNavController.navigate(AdminRoute.PromoCodes)
                        },
                        onLoggedOut = onLoggedOut
                    )
                }
                composable<AdminRoute.CustomRequests> {
                    CustomRequestsAdminPage(
                        viewModel = hiltViewModel(),
                        onRequestClick = { requestId ->
                            innerNavController.navigate(AdminRoute.CustomRequestDetails(requestId))
                        },
                        onBackClick = { innerNavController.popBackStack() }
                    )
                }
                composable<AdminRoute.CustomRequestDetails> {
                    CustomRequestAdminDetailsPage(
                        viewModel = hiltViewModel(),
                        onBackClick = { innerNavController.popBackStack() },
                        onOpenOrder = { orderId ->
                            innerNavController.navigate(AdminRoute.OrderSummary(orderId))
                        }
                    )
                }
                composable<AdminRoute.PromoCodes> {
                    PromoCodesAdminPage(
                        viewModel = hiltViewModel(),
                        onCreateClick = {
                            innerNavController.navigate(AdminRoute.PromoCodeEdit())
                        },
                        onCodeClick = { code ->
                            innerNavController.navigate(AdminRoute.PromoCodeEdit(code))
                        },
                        onBackClick = { innerNavController.popBackStack() }
                    )
                }
                composable<AdminRoute.PromoCodeEdit> {
                    PromoCodeEditPage(
                        viewModel = hiltViewModel(),
                        onBackClick = { innerNavController.popBackStack() },
                        onDone = { innerNavController.popBackStack() }
                    )
                }
                composable<AdminRoute.HomeCarousel> {
                    HomeCarouselPage(
                        viewModel = hiltViewModel(),
                        onBackClick = { innerNavController.popBackStack() }
                    )
                }
                composable<AdminRoute.UserManagement> {
                    UserManagementPage(
                        viewModel = hiltViewModel(),
                        onUserClick = { id ->
                            innerNavController.navigate(
                                AdminRoute.UserDetails(id)
                            )
                        },
                        onAddDeliveryClick = {
                            innerNavController.navigate(
                                AdminRoute.AddDelivery
                            )
                        },
                        onBackClick = {
                            innerNavController.popBackStack()
                        }
                    )
                }

                composable<AdminRoute.UserDetails> { backStackEntry ->
                    val route = backStackEntry.toRoute<AdminRoute.UserDetails>()

                    UserDetailsPage(
                        uid = route.uid,
                        viewModel = hiltViewModel(),
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        onEditClick = {
                            innerNavController.navigate(
                                AdminRoute.EditUser(route.uid)
                            )
                        },
                        onDeleteSuccess = {
                            innerNavController.popBackStack()
                        }
                    )
                }
                composable<AdminRoute.EditUser> { backStackEntry ->
                    val route = backStackEntry.toRoute<AdminRoute.EditUser>()

                    EditUserPage(
                        uid = route.uid,
                        viewModel = hiltViewModel(),
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        onSaveSuccess = {
                            innerNavController.popBackStack()
                        }
                    )
                }

                composable<AdminRoute.AddDelivery> {
                    AddDeliveryPage(
                        viewModel = hiltViewModel(),
                        onBackClick = {
                            innerNavController.popBackStack()
                        },
                        onCreateSuccess = {
                            innerNavController.popBackStack()
                        }
                    )
                }

            }
        }
    }
}