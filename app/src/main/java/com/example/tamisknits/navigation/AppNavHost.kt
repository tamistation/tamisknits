package com.example.tamisknits.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.tamisknits.features.admin.navigation.AdminRootPage
import com.example.tamisknits.features.authentication.login.LoginPage
import com.example.tamisknits.features.authentication.onboarding.OnboardingScreen
import com.example.tamisknits.features.authentication.onboarding.OnboardingViewModel
import com.example.tamisknits.features.authentication.register.RegisterPage
import com.example.tamisknits.features.authentication.splash.SplashScreen
import com.example.tamisknits.features.client.ClientApp
import com.example.tamisknits.features.delivery.DeliveryApp

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.Splash,
    ) {
        composable<AppRoute.Splash> {

            val onboardingViewModel: OnboardingViewModel = hiltViewModel()
            val onboardingCompleted by onboardingViewModel.onboardingCompleted.collectAsState()

            var splashFinished by remember {
                mutableStateOf(false)
            }

            SplashScreen(
                onFinished = {
                    splashFinished = true
                }
            )

            LaunchedEffect(splashFinished, onboardingCompleted) {
                if (splashFinished) {
                    val destination = if (onboardingCompleted) {
                        AppRoute.Login()
                    } else {
                        AppRoute.Onboarding
                    }

                    navController.navigate(destination) {
                        popUpTo(AppRoute.Splash) {
                            inclusive = true
                        }
                    }
                }
            }
        }

        composable<AppRoute.Onboarding> {

            val onboardingViewModel: OnboardingViewModel = hiltViewModel()

            OnboardingScreen(
                viewModel = onboardingViewModel,
                onFinished = {
                    navController.navigate(AppRoute.Login()) {
                        popUpTo(AppRoute.Onboarding) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        composable<AppRoute.Login> { entry ->
            val returnToProductId = entry.toRoute<AppRoute.Login>().returnToProductId
            LoginPage(
                viewModel = hiltViewModel(),
                onLoginSuccess = { user ->
                    val destination: AppRoute? = when (user.userType.type) {
                        "admin" -> AppRoute.AdminHome
                        "client" -> AppRoute.ClientHome(openProductId = returnToProductId)
                        "delivery" -> AppRoute.DeliveryHome
                        else -> null
                    }
                    // Clears everything, including a guest client app left under the login screen.
                    destination?.let { navController.navigateClearingStack(it) }
                },
                onRedirectToRegister = {
                    navController.navigate(AppRoute.Register(returnToProductId))
                },
                onBrowseAsGuest = {
                    navController.navigateClearingStack(AppRoute.ClientHome())
                }
            )
        }

        composable<AppRoute.Register> { entry ->
            val returnToProductId = entry.toRoute<AppRoute.Register>().returnToProductId
            RegisterPage(
                viewModel = hiltViewModel(),
                onRegisterSuccess = { user ->
                    val destination: AppRoute? = when (user.userType.type) {
                        "client" -> AppRoute.ClientHome(openProductId = returnToProductId)
                        "delivery" -> AppRoute.DeliveryHome
                        else -> null
                    }
                    destination?.let { navController.navigateClearingStack(it) }
                },
                onRedirectToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable<AppRoute.AdminHome> {
            AdminRootPage(
                onLoggedOut = {
                    navController.navigate(AppRoute.Login()) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }


        composable<AppRoute.ClientHome> { entry ->
            ClientApp(
                openProductId = entry.toRoute<AppRoute.ClientHome>().openProductId,
                // Guests sign in on top of the client app, so "back" returns to browsing.
                onSignIn = { productId -> navController.navigate(AppRoute.Login(productId)) },
                onCreateAccount = { productId -> navController.navigate(AppRoute.Register(productId)) },
                onLoggedOut = {
                    navController.navigate(AppRoute.Login()) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onAccountBlocked = {
                    navController.navigate(AppRoute.Login(accountBlocked = true)) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable<AppRoute.DeliveryHome> {
            DeliveryApp(
                onLoggedOut = {
                    navController.navigate(AppRoute.Login()) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onAccountBlocked = {
                    navController.navigate(AppRoute.Login(accountBlocked = true)) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}

private fun NavHostController.navigateClearingStack(route: AppRoute) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}
