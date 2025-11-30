package com.threshwallet.app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.threshwallet.app.presentation.features.auth.screen.PinSetupScreen
import com.threshwallet.app.presentation.features.auth.screen.PinUnlockScreen
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthEvent
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthViewModel
import com.threshwallet.app.presentation.features.send.screen.SendScreen
import com.threshwallet.app.presentation.features.setup.screen.SetupScreen
import com.threshwallet.app.presentation.features.signing.screen.SigningScreen
import com.threshwallet.app.presentation.features.user.screen.UserListScreen
import com.threshwallet.app.presentation.features.wallet.screen.WalletScreen

@Composable
fun ThreshWalletNavHost(
    navController: NavHostController = rememberNavController(),
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = NavRoutes.AuthDecision,
        modifier = modifier
    ) {
        // Auth Decision - determines which screen to show
        composable<NavRoutes.AuthDecision> {
            AuthDecisionRoute(
                onNavigateToPinSetup = {
                    navController.navigate(NavRoutes.PinSetup) {
                        popUpTo(NavRoutes.AuthDecision) { inclusive = true }
                    }
                },
                onNavigateToPinUnlock = {
                    navController.navigate(NavRoutes.PinUnlock) {
                        popUpTo(NavRoutes.AuthDecision) { inclusive = true }
                    }
                }
            )
        }

        // PIN Setup Screen
        composable<NavRoutes.PinSetup> {
            PinSetupScreen(
                onNavigateToMain = {
                    navController.navigate(NavRoutes.Setup) {
                        popUpTo(NavRoutes.PinSetup) { inclusive = true }
                    }
                }
            )
        }

        // PIN Unlock Screen
        composable<NavRoutes.PinUnlock> {
            PinUnlockScreen(
                onNavigateToMain = {
                    navController.navigate(NavRoutes.Setup) {
                        popUpTo(NavRoutes.PinUnlock) { inclusive = true }
                    }
                }
            )
        }

        // Setup Screen (KeyGen)
        composable<NavRoutes.Setup> {
            SetupScreen(
                onNavigateToWallet = {
                    navController.navigate(NavRoutes.Wallet) {
                        popUpTo(NavRoutes.Setup) { inclusive = true }
                    }
                }
            )
        }

        // Wallet Screen (Main dashboard after KeyGen)
        composable<NavRoutes.Wallet> {
            WalletScreen(
                onNavigateToSigning = {
                    navController.navigate(NavRoutes.Signing)
                },
                onNavigateToSend = {
                    navController.navigate(NavRoutes.Send)
                },
                onNavigateToSettings = {
                    // TODO: Navigate to settings
                }
            )
        }

        // Signing Screen
        composable<NavRoutes.Signing> {
            SigningScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Send Transaction Screen
        composable<NavRoutes.Send> {
            SendScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // User List Screen (kept for demo purposes)
        composable<NavRoutes.UserList> {
            UserListScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun AuthDecisionRoute(
    viewModel: AuthViewModel = hiltViewModel(),
    onNavigateToPinSetup: () -> Unit,
    onNavigateToPinUnlock: () -> Unit
) {
    LaunchedEffect(Unit) {
        val isPinSetup = viewModel.isPinSetup()
        if (isPinSetup) {
            onNavigateToPinUnlock()
        } else {
            onNavigateToPinSetup()
        }
    }
}
