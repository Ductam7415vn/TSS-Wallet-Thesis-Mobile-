package com.threshwallet.app.presentation.features.auth.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.threshwallet.app.R
import com.threshwallet.app.presentation.components.PinIndicator
import com.threshwallet.app.presentation.components.PinKeypad
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthEvent
import com.threshwallet.app.presentation.features.auth.viewmodel.AuthViewModel
import com.threshwallet.app.presentation.features.auth.viewmodel.PinSetupState
import com.threshwallet.app.presentation.theme.GradientEnd
import com.threshwallet.app.presentation.theme.GradientMiddle
import com.threshwallet.app.presentation.theme.GradientStart
import com.threshwallet.app.presentation.theme.Success
import kotlinx.coroutines.flow.collectLatest

@Composable
fun PinSetupScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onNavigateToMain: () -> Unit
) {
    val currentPin by viewModel.currentPin.collectAsState()
    val pinSetupState by viewModel.pinSetupState.collectAsState()
    val biometricAvailable by viewModel.biometricAvailable.collectAsState()

    var shakeIndicator by remember { mutableStateOf(false) }

    // Handle navigation events
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is AuthEvent.NavigateToMain -> onNavigateToMain()
                is AuthEvent.PinSetupSuccess -> { /* Handled by state */ }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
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
                                imageVector = when (pinSetupState) {
                                    is PinSetupState.Success -> Icons.Default.CheckCircle
                                    is PinSetupState.AskBiometric -> Icons.Default.Fingerprint
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = when (pinSetupState) {
                            is PinSetupState.EnterPin -> stringResource(R.string.create_pin)
                            is PinSetupState.ConfirmPin -> stringResource(R.string.confirm_pin)
                            is PinSetupState.Success -> stringResource(R.string.pin_created)
                            is PinSetupState.AskBiometric -> stringResource(R.string.enable_biometric)
                            else -> stringResource(R.string.create_pin)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when (pinSetupState) {
                            is PinSetupState.EnterPin -> stringResource(R.string.enter_6_digit_pin)
                            is PinSetupState.ConfirmPin -> stringResource(R.string.enter_pin_again)
                            is PinSetupState.Saving -> stringResource(R.string.saving)
                            is PinSetupState.Success -> stringResource(R.string.pin_setup_success)
                            is PinSetupState.AskBiometric -> stringResource(R.string.biometric_prompt)
                            is PinSetupState.Error -> (pinSetupState as PinSetupState.Error).message
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pinSetupState is PinSetupState.Error) {
                            Color.Red.copy(alpha = 0.9f)
                        } else {
                            Color.White.copy(alpha = 0.8f)
                        },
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

                // PIN Indicator (hidden during biometric ask)
                AnimatedVisibility(
                    visible = pinSetupState !is PinSetupState.AskBiometric &&
                            pinSetupState !is PinSetupState.Success,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    PinIndicator(
                        pinLength = AuthViewModel.PIN_LENGTH,
                        filledCount = currentPin.length,
                        shake = shakeIndicator
                    )
                }

                // Success animation
                AnimatedVisibility(
                    visible = pinSetupState is PinSetupState.Success,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(Success.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Success,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                }

                // Biometric section
                AnimatedVisibility(
                    visible = pinSetupState is PinSetupState.AskBiometric,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    BiometricEnableSection(
                        onEnableBiometric = { enabled ->
                            viewModel.enableBiometric(enabled)
                        }
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Keypad (hidden during biometric ask and saving/success)
                AnimatedVisibility(
                    visible = pinSetupState !is PinSetupState.AskBiometric &&
                            pinSetupState !is PinSetupState.Saving &&
                            pinSetupState !is PinSetupState.Success,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    PinKeypad(
                        onDigitClick = { digit ->
                            viewModel.onDigitEntered(digit)
                        },
                        onBackspaceClick = {
                            viewModel.onBackspace()
                        },
                        enabled = pinSetupState !is PinSetupState.Saving
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun BiometricEnableSection(
    onEnableBiometric: (Boolean) -> Unit
) {
    var isEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.use_biometric),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Quick & secure unlock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { checked ->
                        isEnabled = checked
                        onEnableBiometric(checked)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Biometric adds an extra layer of security to your wallet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
