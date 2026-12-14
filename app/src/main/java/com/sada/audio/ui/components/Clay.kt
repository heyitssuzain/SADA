package com.sada.audio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sada.audio.content.IslamicChannel
import com.sada.audio.ui.theme.Clay
import com.sada.audio.ui.theme.ClayShadow
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.SadaSerif
import com.sada.audio.ui.theme.Sunflower
import com.sada.audio.ui.theme.SunflowerSoft
import com.sada.audio.ui.theme.Surface

/**
 * Soft raised clay surface: white fill, a warm low shadow and a faint light edge.
 * Kept as one modifier so cards, pills and artwork frames share the same material.
 */
fun Modifier.claySurface(
    shape: Shape = RoundedCornerShape(22.dp),
    background: Color = Surface,
    elevation: Dp = 8.dp
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = ClayShadow,
        spotColor = ClayShadow
    )
    .background(background, shape)
    .border(1.dp, Color.White.copy(alpha = 0.75f), shape)

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(22.dp),
    background: Color = Surface,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .claySurface(shape = shape, background = background)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun ClayPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .claySurface(
                shape = RoundedCornerShape(50),
                background = if (selected) Sunflower else Surface,
                elevation = if (selected) 4.dp else 6.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Ivory else Olive,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Ivory,
            maxLines = 1
        )
    }
}

/** Circular channel artwork with a typographic clay fallback. */
@Composable
fun ChannelArtwork(
    channel: IslamicChannel,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(size)
            .clip(if (size >= 72.dp) RoundedCornerShape(size * 0.34f) else CircleShape)
            .claySurface(
                shape = if (size >= 72.dp) RoundedCornerShape(size * 0.34f) else CircleShape,
                background = SunflowerSoft,
                elevation = 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = channel.name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = SadaSerif,
            color = Olive,
            fontSize = (size.value * 0.38f).sp,
            textAlign = TextAlign.Center
        )
        if (channel.artworkUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(channel.artworkUrl)
                    .crossfade(180)
                    .build(),
                contentDescription = channel.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun ClayStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = Ivory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Muted
        )
    }
}

/** Shared lightweight section divider that reads on warm ivory. */
@Composable
fun ClayDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Clay)
    )
}
