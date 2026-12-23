package com.clearsms.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.ui.theme.CategoryImportant
import com.clearsms.app.ui.theme.CategoryOther
import com.clearsms.app.ui.theme.CategoryOtp
import com.clearsms.app.ui.theme.CategoryPersonal
import com.clearsms.app.ui.theme.CategoryPromo
import com.clearsms.app.ui.theme.CategoryTransaction
import com.clearsms.app.ui.theme.CategoryTravel

fun categoryAccentColor(category: SmsCategory): Color = when (category) {
    SmsCategory.PERSONAL -> CategoryPersonal
    SmsCategory.TRANSACTIONS -> CategoryTransaction
    SmsCategory.PROMOTIONS -> CategoryPromo
    SmsCategory.OTP -> CategoryOtp
    SmsCategory.IMPORTANT -> CategoryImportant
    SmsCategory.TRAVEL -> CategoryTravel
    SmsCategory.OTHER -> CategoryOther
}

fun categoryIcon(category: SmsCategory): ImageVector? = when (category) {
    SmsCategory.TRANSACTIONS -> Icons.Rounded.AccountBalance
    SmsCategory.PROMOTIONS -> Icons.Rounded.LocalOffer
    SmsCategory.OTP -> Icons.Rounded.Password
    SmsCategory.IMPORTANT -> Icons.Rounded.PriorityHigh
    SmsCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
    else -> null
}

@Composable
fun SenderAvatar(
    label: String,
    category: SmsCategory,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    val icon = categoryIcon(category)
    val initial = label.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null && category != SmsCategory.PERSONAL) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(size * 0.46f)
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
fun CategoryBadge(
    category: SmsCategory,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(Modifier.height(22.dp))
            action()
        }
    }
}
