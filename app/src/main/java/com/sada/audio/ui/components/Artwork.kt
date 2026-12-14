package com.sada.audio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sada.audio.content.ContentCategory
import com.sada.audio.domain.model.Track
import com.sada.audio.ui.theme.Champagne
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.InkElevated
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.SadaArabic
import com.sada.audio.ui.theme.SadaSerif
import com.sada.audio.ui.theme.SurfaceHigh
import java.io.File

fun ContentCategory.glyph(): String = when (this) {
    ContentCategory.NAAT -> "ن"
    ContentCategory.NASHEED -> "ن"
    ContentCategory.MANQABAT -> "م"
    ContentCategory.HAMD -> "ح"
    ContentCategory.QURAN -> "ق"
    ContentCategory.DUROOD -> "ص"
    ContentCategory.LECTURE -> "ع"
    ContentCategory.DUA -> "د"
}

/** Procedural fallback cover. No fabricated artist imagery, no stock "Islamic" clip art. */
@Composable
fun ArtworkFallback(
    seed: String,
    category: ContentCategory?,
    modifier: Modifier = Modifier,
    glyphSize: Int = 28
) {
    val tilt = ((seed.hashCode() and 0xFF) / 255f) * 0.5f - 0.25f
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(SurfaceHigh, InkElevated),
                start = Offset(0f, 0f),
                end = Offset(900f * (0.6f + tilt), 900f)
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val base = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = Olive.copy(alpha = 0.16f),
                radius = base * 0.30f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Olive.copy(alpha = 0.08f),
                radius = base * 0.44f,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
            drawCircle(
                color = Champagne.copy(alpha = 0.10f),
                radius = 2.4.dp.toPx(),
                center = center
            )
        }
        Text(
            text = category?.glyph() ?: "ﷺ",
            fontFamily = if (category == ContentCategory.QURAN) SadaArabic else SadaSerif,
            fontWeight = FontWeight.Normal,
            fontSize = glyphSize.sp,
            color = Color(0xFFD8D3C2).copy(alpha = 0.72f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TrackArtwork(
    track: Track,
    category: ContentCategory?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val model: Any? = track.artworkLocalPath
        ?.takeIf { it.isNotBlank() && File(it).exists() }
        ?.let(::File)
        ?: track.artworkUrl.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(InkElevated)
    ) {
        ArtworkFallback(
            seed = track.id,
            category = category,
            modifier = Modifier.fillMaxSize(),
            glyphSize = (size.value * 0.34f).toInt().coerceAtLeast(12)
        )
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(model)
                    .crossfade(180)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Tall artwork with a bottom scrim, used by Home and Now Playing. */
@Composable
fun HeroArtwork(
    track: Track,
    category: ContentCategory?,
    modifier: Modifier = Modifier,
    corner: Dp = 10.dp
) {
    val context = LocalContext.current
    val model: Any? = track.artworkLocalPath
        ?.takeIf { it.isNotBlank() && File(it).exists() }
        ?.let(::File)
        ?: track.artworkUrl.takeIf { it.isNotBlank() }

    Box(modifier = modifier.clip(RoundedCornerShape(corner)).background(InkElevated)) {
        ArtworkFallback(
            seed = track.id,
            category = category,
            modifier = Modifier.fillMaxSize(),
            glyphSize = 64
        )
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(model).crossfade(220).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Ink.copy(alpha = 0.92f)
                    )
                )
        )
    }
}

@Composable
fun CategoryTileArtwork(category: ContentCategory, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(SurfaceHigh, Ink))
        )
    ) {
        ArtworkFallback(
            seed = category.key,
            category = category,
            modifier = Modifier.fillMaxSize(),
            glyphSize = 40
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Ink.copy(alpha = 0.85f)
                    )
                )
        )
    }
}

@Composable
fun BrandMark(size: Dp, tint: Color = Champagne) {
    Canvas(Modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension
        drawCircle(tint, radius * 0.05f, center)
        drawCircle(tint, radius * 0.28f, center, style = Stroke(1.4.dp.toPx()))
        drawCircle(
            tint.copy(alpha = 0.55f),
            radius * 0.44f,
            center,
            style = Stroke(1.dp.toPx())
        )
    }
}

@Composable
fun SectionLabel(text: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = tint
    )
}
