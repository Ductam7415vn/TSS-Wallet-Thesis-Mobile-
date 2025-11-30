package com.threshwallet.app.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.threshwallet.app.presentation.theme.PinDotEmpty
import com.threshwallet.app.presentation.theme.PinDotFilled
import kotlin.math.roundToInt

@Composable
fun PinIndicator(
    pinLength: Int,
    filledCount: Int,
    shake: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shake) {
        if (shake) {
            // Shake animation
            repeat(3) {
                shakeOffset.animateTo(
                    targetValue = 10f,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh)
                )
                shakeOffset.animateTo(
                    targetValue = -10f,
                    animationSpec = spring(stiffness = Spring.StiffnessHigh)
                )
            }
            shakeOffset.animateTo(0f)
        }
    }

    Row(
        modifier = modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pinLength) { index ->
            PinDot(filled = index < filledCount)
        }
    }
}

@Composable
private fun PinDot(
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .then(
                if (filled) {
                    Modifier.background(PinDotFilled)
                } else {
                    Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, PinDotEmpty, CircleShape)
                }
            )
    )
}
