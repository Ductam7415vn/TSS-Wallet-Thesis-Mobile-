package com.threshwallet.app.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.threshwallet.app.presentation.theme.Error
import com.threshwallet.app.presentation.theme.Primary
import com.threshwallet.app.presentation.theme.Success

enum class StatusType {
    INFO, LOADING, SUCCESS, ERROR
}

@Composable
fun StatusCard(
    type: StatusType,
    title: String,
    message: String,
    progress: Int? = null,
    modifier: Modifier = Modifier
) {
    val (icon, iconColor) = when (type) {
        StatusType.INFO -> Icons.Default.Info to Primary
        StatusType.LOADING -> null to Primary
        StatusType.SUCCESS -> Icons.Default.CheckCircle to Success
        StatusType.ERROR -> Icons.Default.Error to Error
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon or Progress
            if (type == StatusType.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    progress = { (progress ?: 0) / 100f },
                    color = Primary
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = iconColor
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when (type) {
                        StatusType.SUCCESS -> Success
                        StatusType.ERROR -> Error
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (type == StatusType.LOADING && progress != null) {
                        "$message Progress: $progress%"
                    } else {
                        message
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
