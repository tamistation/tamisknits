package com.example.tamisknits.features.client

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.tamisknits.features.client.guest.GuestGate
import com.example.tamisknits.features.client.guest.LocalGuestGate
import com.example.tamisknits.features.client.guest.SignInPromptSheet
import com.example.tamisknits.features.client.navigation.ClientBottomNav
import com.example.tamisknits.features.client.navigation.ClientNavGraph
import com.example.tamisknits.features.client.navigation.ClientRoute
import com.example.tamisknits.features.client.navigation.currentClientTab
import com.example.tamisknits.features.client.navigation.navigateToTab
import com.example.tamisknits.theme.AppColors

@Composable
fun ClientApp(
    onLoggedOut: () -> Unit,
    // Guest only: open the auth screens. The product being viewed (if any) is passed along so
    // the client app can reopen it after signing in.
    onSignIn: (returnToProductId: String?) -> Unit,
    onCreateAccount: (returnToProductId: String?) -> Unit,
    openProductId: String? = null,
    // The admin blocked this account while signed in (already signed out).
    onAccountBlocked: () -> Unit = onLoggedOut,
    viewModel: ClientAppViewModel = hiltViewModel()
) {
    val accountBlocked by viewModel.accountBlocked.collectAsState()
    LaunchedEffect(accountBlocked) {
        if (accountBlocked) onAccountBlocked()
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = backStackEntry?.currentClientTab
    val cartCount by viewModel.cartCount.collectAsState()

    var showSignInPrompt by rememberSaveable { mutableStateOf(false) }
    val currentProductId = backStackEntry
        ?.takeIf { it.destination.hasRoute<ClientRoute.ProductDetails>() }
        ?.toRoute<ClientRoute.ProductDetails>()
        ?.productId

    val gate = remember(viewModel.isGuest) {
        GuestGate(
            isGuest = viewModel.isGuest,
            onSignInRequired = { showSignInPrompt = true },
            onLogIn = { onSignIn(null) },
            onCreateAccount = { onCreateAccount(null) }
        )
    }

    // After a guest signs in from a product page, reopen that product on top of Home.
    var openedReturnProduct by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openProductId) {
        if (openProductId != null && !openedReturnProduct) {
            openedReturnProduct = true
            navController.navigate(ClientRoute.ProductDetails(openProductId))
        }
    }

    CompositionLocalProvider(LocalGuestGate provides gate) {
        Scaffold(
            containerColor = AppColors.Surface,
            bottomBar = {
                AnimatedVisibility(
                    visible = currentTab != null,
                    enter = slideInVertically(tween(260)) { it } + fadeIn(tween(260)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160))
                ) {
                    ClientBottomNav(
                        currentTab = currentTab,
                        cartCount = cartCount,
                        onTabSelected = { tab ->
                            // Saved and Cart need an account; Profile shows a guest screen instead.
                            val needsAccount =
                                tab is ClientRoute.Favorites || tab is ClientRoute.Cart
                            if (needsAccount) gate.requireAccount { navController.navigateToTab(tab) }
                            else navController.navigateToTab(tab)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                ClientNavGraph(navController = navController, onLoggedOut = onLoggedOut)
            }
        }
    }

    if (showSignInPrompt) {
        SignInPromptSheet(
            onLogIn = {
                showSignInPrompt = false
                onSignIn(currentProductId)
            },
            onCreateAccount = {
                showSignInPrompt = false
                onCreateAccount(currentProductId)
            },
            onDismiss = { showSignInPrompt = false }
        )
    }
}
