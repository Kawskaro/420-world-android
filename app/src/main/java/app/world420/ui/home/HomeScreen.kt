package app.world420.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.world420.data.model.Event420
import app.world420.notifications.NotificationScheduler
import app.world420.ui.settings.openExactAlarmSettings
import app.world420.ui.MainViewModel
import app.world420.ui.components.AppMark
import app.world420.ui.components.CityArt
import app.world420.ui.components.CityThumb
import app.world420.ui.components.LeafIcon
import app.world420.ui.components.SectionTitle
import app.world420.ui.components.formatCountdown
import app.world420.ui.theme.CountdownStyle
import app.world420.ui.theme.W420
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val hhmm = DateTimeFormatter.ofPattern("HH:mm")

private val HOME_TAGLINES = listOf(
    "Siempre hay un lugar en el mundo prendiendo la buena energía.",
    "El reloj mundial que tu jefe no quiere que veas.",
    "Spoiler: en algún lado del mundo ya es la hora.",
    "Tu excusa oficial para bajar un cambio, 40 veces al día.",
    "Geografía aplicada. Lo que el colegio nunca te enseñó.",
)

@Composable
fun HomeScreen(vm: MainViewModel, onOpenMap: () -> Unit, onOpenSettings: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val now by vm.now.collectAsState()
    val events = vm.upcoming(settings, now)
    val next = events.firstOrNull()
    val context = LocalContext.current
    var exact by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        exact = NotificationScheduler.canScheduleExact(context)
        onPauseOrDispose { }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppMark(28.dp)
                Spacer(Modifier.width(8.dp))
                Text("420 ", fontWeight = FontWeight.Bold, color = W420.Text)
                Text("World", fontWeight = FontWeight.Bold, color = W420.Green)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Configuración", tint = W420.TextDim)
                }
            }
        }
        item {
            Column(Modifier.padding(top = 8.dp, bottom = 6.dp)) {
                Text("Próxima 4:20", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = W420.Text)
                Text(
                    HOME_TAGLINES[((now.epochSecond / 3600) % HOME_TAGLINES.size).toInt()],
                    fontSize = 13.sp, color = W420.TextDim,
                )
            }
        }
        if (!exact) item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(W420.Green.copy(alpha = 0.10f))
                    .border(1.dp, W420.Green.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Activa “Alarmas y recordatorios” o los avisos llegan tarde, como tu amigo que ‘ya va saliendo’.",
                    fontSize = 12.sp, color = W420.Mint, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { openExactAlarmSettings(context) }) {
                    Text("Activar", color = W420.Green, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (next != null) item { HeroCard(vm, next, now) }
        item {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SectionTitle("Hoy", "Próximas 4:20 alrededor del mundo") }
                TextButton(
                    onClick = onOpenMap,
                    modifier = Modifier.border(1.dp, W420.Outline, RoundedCornerShape(50)),
                ) {
                    Text("Ver mapa", color = W420.Green, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowForward, null, tint = W420.Green, modifier = Modifier.height(14.dp))
                }
            }
        }
        items(events.drop(1), key = { it.instant.epochSecond }) { ev -> UpcomingRow(vm, ev, now) }
    }
}

@Composable
private fun HeroCard(vm: MainViewModel, ev: Event420, now: Instant) {
    val settings by vm.settings.collectAsState()
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(1f, 1.025f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "s")
    val remaining = Duration.between(now, ev.instant)

    Box(
        Modifier.fillMaxWidth().height(232.dp).clip(RoundedCornerShape(24.dp))
            .border(1.dp, W420.Outline, RoundedCornerShape(24.dp))
    ) {
        AnimatedContent(ev.primary.id, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "city") { _ ->
            CityArt(ev.primary, darken = 0.75f)
        }
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(
                "Siguiente en...", fontSize = 11.sp, color = W420.Mint,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(W420.Green.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "${ev.primary.city}, ${ev.primary.country} ${ev.primary.flag}",
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = W420.Text,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                formatCountdown(remaining), style = CountdownStyle, color = W420.Green,
                modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                LeafIcon(16.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    vm.phrase(ev.primary, settings, ev.instant), fontSize = 13.sp, color = W420.Text,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (ev.locations.size > 1) {
                Text(
                    "También: " + ev.locations.drop(1).joinToString(", ") { it.city },
                    fontSize = 11.sp, color = W420.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpcomingRow(vm: MainViewModel, ev: Event420, now: Instant) {
    val settings by vm.settings.collectAsState()
    val p = ev.primary
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W420.Surface)
            .border(1.dp, W420.Outline, RoundedCornerShape(16.dp)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CityThumb(p, 44.dp, showLeaf = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${p.city}, ${p.country} ${p.flag}" + if (ev.locations.size > 1) "  +${ev.locations.size - 1}" else "",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = W420.Text,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                vm.phrase(p, settings, ev.instant), fontSize = 12.sp, color = W420.TextDim,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatCountdown(Duration.between(now, ev.instant)),
                color = W420.Green, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                style = CountdownStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
            )
            Text(
                ev.instant.atZone(ZoneId.systemDefault()).format(hhmm) + " tu hora",
                fontSize = 10.sp, color = W420.TextDim,
            )
        }
        Spacer(Modifier.width(6.dp))
        LeafIcon(18.dp)
    }
}
