package app.world420.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import app.world420.R
import app.world420.data.model.World420Location
import app.world420.ui.theme.W420
import java.time.Duration
import kotlin.math.abs
import kotlin.random.Random

@Composable
fun LeafIcon(size: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.ic_leaf), contentDescription = null, modifier = modifier.size(size))
}

/** Logo cuadrado con la hoja. */
@Composable
fun AppMark(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4))
            .background(Brush.radialGradient(listOf(Color(0xFF0E3A26), W420.Background)))
            .border(1.dp, W420.Outline, RoundedCornerShape(size / 4)),
        contentAlignment = Alignment.Center,
    ) { LeafIcon(size * 0.8f) }
}

private val skies = listOf(
    listOf(Color(0xFFF08A4B), Color(0xFF8E3B6B), Color(0xFF1B1036)), // atardecer
    listOf(Color(0xFF4B7BF0), Color(0xFF2A2C6B), Color(0xFF0B1030)), // hora azul
    listOf(Color(0xFFE9B949), Color(0xFFB0503A), Color(0xFF2B0F1A)), // dorado
    listOf(Color(0xFF39C2A0), Color(0xFF145C59), Color(0xFF061A1C)), // verde noche
    listOf(Color(0xFFD96BA8), Color(0xFF5A2A7A), Color(0xFF120A2A)), // magenta
)

/**
 * Ilustración procedural de la ciudad: cielo de atardecer + skyline con ventanas,
 * estable por ciudad. Evita depender de fotos con derechos.
 */
@Composable
fun CityArt(location: World420Location, modifier: Modifier = Modifier, darken: Float = 0.35f) {
    val seed = location.id.hashCode()
    val sky = skies[abs(seed) % skies.size]
    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(sky))
        val rnd = Random(seed)
        // sol / luna
        drawCircle(
            sky.first().copy(alpha = 0.55f),
            radius = size.minDimension * 0.16f,
            center = Offset(size.width * (0.2f + rnd.nextFloat() * 0.6f), size.height * 0.42f),
        )
        // dos capas de edificios
        for (layer in 0..1) {
            var x = -rnd.nextFloat() * 20f
            val color = if (layer == 0) Color(0xFF1A1530).copy(alpha = 0.75f) else Color(0xFF07100C)
            while (x < size.width) {
                val w = size.width * (0.05f + rnd.nextFloat() * (if (layer == 0) 0.08f else 0.11f))
                val hFrac = if (layer == 0) 0.25f + rnd.nextFloat() * 0.45f else 0.12f + rnd.nextFloat() * 0.38f
                val h = size.height * hFrac
                drawRect(color, Offset(x, size.height - h), Size(w, h))
                if (layer == 1 && w > 6f) {
                    var wy = size.height - h + 4f
                    while (wy < size.height - 4f) {
                        if (rnd.nextFloat() > 0.55f) {
                            drawRect(
                                Color(0xFFFFE6A3).copy(alpha = 0.55f),
                                Offset(x + w * 0.3f, wy), Size(w * 0.15f, 2.5f),
                            )
                        }
                        wy += 7f
                    }
                }
                x += w + rnd.nextFloat() * 4f
            }
        }
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = darken))))
    }
}

/** Miniatura redondeada con ilustración + hoja. */
@Composable
fun CityThumb(location: World420Location, size: Dp, showLeaf: Boolean = true) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size / 4))) {
        CityArt(location)
        if (showLeaf) LeafIcon(size * 0.5f, Modifier.align(Alignment.Center))
    }
}

/** Humo suave de fondo, a muy baja opacidad. */
@Composable
fun SmokeBackground(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "smoke")
    val drift by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    Canvas(modifier.fillMaxSize()) {
        val g = W420.Green
        drawCircle(
            Brush.radialGradient(listOf(g.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width * (0.85f - 0.1f * drift), size.height * 0.08f), radius = size.width * 0.7f),
            radius = size.width * 0.7f, center = Offset(size.width * (0.85f - 0.1f * drift), size.height * 0.08f),
        )
        drawCircle(
            Brush.radialGradient(listOf(g.copy(alpha = 0.06f), Color.Transparent), center = Offset(size.width * (0.1f + 0.15f * drift), size.height * 0.55f), radius = size.width * 0.6f),
            radius = size.width * 0.6f, center = Offset(size.width * (0.1f + 0.15f * drift), size.height * 0.55f),
        )
    }
}

fun formatCountdown(d: Duration): String {
    val s = d.seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
}

fun formatAgo(d: Duration): String {
    val m = d.toMinutes()
    return when {
        m < 1 -> "Ahora"
        m < 60 -> "Hace $m min"
        else -> "Hace ${m / 60} h"
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    androidx.compose.foundation.layout.Column {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = W420.Text)
        if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = W420.TextDim)
    }
}
