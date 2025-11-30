package com.threshwallet.app.presentation.features.auth.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.threshwallet.app.R
import com.threshwallet.app.data.local.security.BiometricHelper
import com.threshwallet.app.presentation.components.LockoutOverlay
import com.threshwallet.app.presentation.components.PinIndicator
import com.threshwallet.app.presentation.components.PinKeypad
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthEvent
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthViewModel
import com.threshwallet.app.presentation.theme.GradientMiddle
import com.threshwallet.app.presentation.theme.GradientStart
import kotlinx.coroutines.flow.collectLatest

@Composable
fun PinUnlockScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onNavigateToMain: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    val currentPin by viewModel.currentPin.collectAsState()
    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val biometricAvailable by viewModel.biometricAvailable.collectAsState()

    var shakeIndicator by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLockedOut by remember { mutableStateOf(false) }
    var showBiometric by remember { mutableStateOf(false) }

    // Get BiometricHelper
    val biometricHelper = remember {
        BiometricHelper(context.applicationContext)
    }

    // Check biometric status
    LaunchedEffect(Unit) {
        showBiometric = viewModel.shouldShowBiometric()
    }

    // Handle navigation events
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is AuthEvent.UnlockSuccess -> onNavigateToMain()
                is AuthEvent.UnlockFailed -> {
                    shakeIndicator = true
                    errorMessage = "${event.message}. ${event.attemptsRemaining} attempts remaining"
                }
                is AuthEvent.LockedOut -> {
                    isLockedOut = true
                }
                is AuthEvent.BiometricError -> {
                    errorMessage = event.message
                }
                else -> {}
            }
        }
    }

    // Reset shake after animation
    LaunchedEffect(shakeIndicator) {
        if (shakeIndicator) {
            kotlinx.coroutines.delay(500)
            shakeIndicator = false
        }
    }

    // Clear error after delay
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            kotlinx.coroutines.delay(3000)
            errorMessage = null
        }
    }

    // Show biometric prompt on start
    LaunchedEffect(showBiometric) {
        if (showBiometric && activity != null) {
            biometricHelper.showBiometricPrompt(
                activity = activity,
                title = context.getString(R.string.biometric_title),
                subtitle = context.getString(R.string.biometric_subtitle),
                negativeButtonText = context.getString(R.string.use_pin),
                onSuccess = {
                    viewModel.onBiometricSuccess()
                },
                onError = { errorCode, errMessage ->
                    if (!biometricHelper.isUserCancellation(errorCode)) {
                        viewModel.onBiometricError(errorCode, errMessage)
                    }
                }
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header with gradient
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    GradientStart,
                                    GradientMiddle
                                )
                            )
                        )
                        .padding(vertical = 32.dp, horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.welcome_back),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.enter_pin_to_unlock),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(32.dp))

                    // PIN Indicator
                    PinIndicator(
                        pinLength = AuthViewModel.PIN_LENGTH,
                        filledCount = currentPin.length,
                        shake = shakeIndicator
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Error message
                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Keypad
                    PinKeypad(
                        onDigitClick = { digit ->
                            viewModel.onUnlockDigitEntered(digit)
                        },
                        onBackspaceClick = {
                            viewModel.onBackspace()
                        },
                        onBiometricClick = {
                            activity?.let { act ->
                                biometricHelper.showBiometricPrompt(
                                    activity = act,
                                    title = context.getString(R.string.biometric_title),
                                    subtitle = context.getString(R.string.biometric_subtitle),
                                    negativeButtonText = context.getString(R.string.use_pin),
                                    onSuccess = {
                                        viewModel.onBiometricSuccess()
                                    },
                                    onError = { errorCode, msg ->
                                        if (!biometricHelper.isUserCancellation(errorCode)) {
                                            viewModel.onBiometricError(errorCode, msg)
                                        }
                                    }
                                )
                            }
                        },
                        showBiometric = showBiometric,
                        enabled = !isLockedOut
                    )

                    Spacer(modifier = Modifier.height(32.dp))
                }
            }

            // Lockout overlay
            if (isLockedOut) {
                LockoutOverlay(
                    message = stringResource(R.string.lockout_message)
                )
            }
        }
    }
}
