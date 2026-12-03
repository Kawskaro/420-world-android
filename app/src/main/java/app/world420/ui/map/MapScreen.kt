package app.world420.ui.map

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.world420.data.model.World420Location
import app.world420.domain.CalculateNext420UseCase
import app.world420.ui.MainViewModel
import app.world420.ui.components.CityThumb
import app.world420.ui.components.formatCountdown
import app.world420.ui.theme.W420
import java.time.Duration
import java.time.ZoneOffset

@Composable
fun MapScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val now by vm.now.collectAsState()
    val locations = vm.repo.locations
    val nextIds = remember(now.epochSecond / 30) {
        vm.upcoming(settings, now).take(3).flatMap { e -> e.locations.map { it.id } }.toSet()
    }
    var selected by remember { mutableStateOf<World420Location?>(null) }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Restart), label = "ring")

    // Longitud donde el sol "marca" las 16:20: la ola 4:20 recorriendo el planeta hacia el oeste.
    val utc = now.atOffset(ZoneOffset.UTC)
    val utcHours = utc.hour + utc.minute / 60.0 + utc.second / 3600.0
    var waveLon = (16.0 + 20.0 / 60.0 - utcHours) * 15.0
    while (waveLon > 180) waveLon -= 360
    while (waveLon < -180) waveLon += 360

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.padding(top = 8.dp)) {
            Text("Mapa 420", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = W420.Text)
            Text("La ola de las 4:20 avanza hacia el oeste más lento que un trámite. Toca una ciudad.", fontSize = 13.sp, color = W420.TextDim)
        }
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1.7f).clip(RoundedCornerShape(20.dp))
                .background(W420.Surface).border(1.dp, W420.Outline, RoundedCornerShape(20.dp))
                .pointerInput(locations) {
                    detectTapGestures { tap ->
                        selected = locations.minByOrNull {
                            val p = project(it, size.width.toFloat(), size.height.toFloat())
                            (p - tap).getDistanceSquared()
                        }
                    }
                }
        ) {
            val w = size.width; val h = size.height
            // Retícula de puntos
            for (lat in -60..75 step 15) for (lon in -180..180 step 10) {
                drawCircle(W420.Outline, 1.6f, Offset(((lon + 180) / 360f) * w, ((90 - lat) / 180f) * h))
            }
            // Ola 4:20
            val wx = ((waveLon + 180) / 360f).toFloat() * w
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, W420.Green.copy(alpha = 0.22f), Color.Transparent),
                    startX = wx - w * 0.06f, endX = wx + w * 0.06f,
                ),
                topLeft = Offset(wx - w * 0.06f, 0f), size = Size(w * 0.12f, h),
            )
            drawLine(W420.Green.copy(alpha = 0.7f), Offset(wx, 0f), Offset(wx, h), strokeWidth = 2f)
            // Ciudades
            for (loc in locations) {
                val p = project(loc, w, h)
                val mins = Duration.between(now, CalculateNext420UseCase.next420(loc.zoneId, now)).toMinutes()
                val heat = (1f - mins / 1440f).coerceIn(0f, 1f)
                val isNext = loc.id in nextIds
                if (isNext) {
                    drawCircle(W420.Green.copy(alpha = (1f - ring) * 0.6f), 6f + ring * 22f, p)
                }
                drawCircle(
                    if (isNext) W420.Green else W420.Mint.copy(alpha = 0.25f + 0.6f * heat * heat),
                    if (isNext) 7f else 4.5f, p,
                )
                if (loc.id == selected?.id) drawCircle(Color.White, 10f, p, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
            }
        }

        val sel = selected
        if (sel != null) {
            val nextAt = CalculateNext420UseCase.next420(sel.zoneId, now)
            val localNow = now.atZone(sel.zoneId).toLocalTime()
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W420.Surface)
                    .border(1.dp, W420.Outline, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CityThumb(sel, 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${sel.city}, ${sel.country} ${sel.flag}", fontWeight = FontWeight.Bold, color = W420.Text)
                    Text(
                        "Allá son las %02d:%02d · %s".format(localNow.hour, localNow.minute, sel.zoneId.id),
                        fontSize = 11.sp, color = W420.TextDim,
                    )
                    Text("Próxima 4:20 en ${formatCountdown(Duration.between(now, nextAt))}", color = W420.Green, fontSize = 13.sp)
                    Text(vm.phrase(sel, settings, nextAt), fontSize = 12.sp, color = W420.TextDim)
                }
                IconButton(onClick = { vm.toggleFavorite(sel.id) }) {
                    val fav = sel.id in settings.favorites
                    Icon(
                        if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorito", tint = if (fav) W420.Green else W420.TextDim,
                    )
                }
            }
        }

        Text("Leyenda", fontWeight = FontWeight.Bold, color = W420.Text)
        Text(
            "● Verde que late: próximas 4:20.  ● Más brillo: más cerca de su 4:20.  │ Línea: la ola solar de las 16:20.",
            fontSize = 12.sp, color = W420.TextDim,
        )
    }
}

private fun project(loc: World420Location, w: Float, h: Float) =
    Offset(((loc.lon + 180) / 360.0).toFloat() * w, ((90 - loc.lat) / 180.0).toFloat() * h)
