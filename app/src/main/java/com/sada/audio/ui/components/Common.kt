package com.sada.audio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Hairline
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.SurfaceHigh

@Composable
fun SadaHeader(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(if (onBack == null) 22.dp else 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(
                        SadaIcons.ChevronLeft,
                        contentDescription = "Back",
                        tint = Ivory,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                if (eyebrow != null) {
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Olive
                    )
                    Spacer(Modifier.height(5.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Ivory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (action != null) {
                Spacer(Modifier.width(12.dp))
                action()
            }
        }
        if (subtitle != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Ivory,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = Olive,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(vertical = 6.dp, horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = Hairline) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun VerifiedMark(compact: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            SadaIcons.Verified,
            contentDescription = null,
            tint = Olive,
            modifier = Modifier.size(if (compact) 12.dp else 14.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "Verified",
            style = MaterialTheme.typography.labelSmall,
            color = Olive
        )
    }
}

@Composable
fun StatusTag(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = Modifier
            .border(1.dp, Hairline, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    )
}

@Composable
fun CategoryLabel(text: String, accent: Boolean = false) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = if (accent) Olive else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun CategoryFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Ivory else Muted,
        modifier = Modifier
            .background(
                if (selected) SurfaceHigh else Color.Transparent,
                RoundedCornerShape(4.dp)
            )
            .border(
                1.dp,
                if (selected) Olive.copy(alpha = 0.55f) else Hairline,
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
fun SadaButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .background(
                if (filled) Olive.copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent,
                RoundedCornerShape(5.dp)
            )
            .border(
                1.dp,
                if (filled) Color.Transparent else Hairline,
                RoundedCornerShape(5.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (filled) com.sada.audio.ui.theme.Ink else Ivory,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) com.sada.audio.ui.theme.Ink else Ivory
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 38.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = Olive.copy(alpha = 0.75f),
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(16.dp))
        } else {
            BrandMark(size = 40.dp)
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Ivory,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            SadaButton(label = actionLabel, onClick = onAction, filled = false)
        }
    }
}

@Composable
fun InlineNotice(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (accent) SurfaceHigh else com.sada.audio.ui.theme.InkElevated, RoundedCornerShape(6.dp))
            .border(1.dp, Hairline, RoundedCornerShape(6.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            if (accent) SadaIcons.Shield else SadaIcons.Info,
            contentDescription = null,
            tint = if (accent) Olive else Muted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ThinProgress(modifier: Modifier = Modifier, determinate: Float? = null) {
    if (determinate == null) {
        LinearProgressIndicator(
            modifier = modifier.fillMaxWidth().height(1.5.dp),
            color = Olive,
            trackColor = Color.Transparent
        )
    } else {
        LinearProgressIndicator(
            progress = { determinate.coerceIn(0f, 1f) },
            modifier = modifier.fillMaxWidth().height(2.dp),
            color = Olive,
            trackColor = Hairline
        )
    }
}

@Composable
fun KeyValueRow(label: String, value: String, accent: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (accent) Champagne else Ivory
        )
    }
}
