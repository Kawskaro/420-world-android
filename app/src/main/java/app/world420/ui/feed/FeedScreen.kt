package app.world420.ui.feed

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.world420.data.model.World420Location
import app.world420.ui.MainViewModel
import app.world420.ui.components.CityThumb
import app.world420.ui.components.LeafIcon
import app.world420.ui.components.formatAgo
import app.world420.ui.theme.W420
import java.time.Duration
import java.time.Instant

private val FEED_VERBS = listOf(
    "llegó a las 4:20",
    "marcó 4:20",
    "ya bajó un cambio",
    "entró en modo avión",
    "prendió la buena onda",
    "se puso en modo chill",
    "cumplió con la tradición",
)

/** Una fila por ciudad (no por grupo) para que cada lugar tenga su momento. */
private data class FeedItem(val location: World420Location, val instant: Instant)

@Composable
fun FeedScreen(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val now by vm.now.collectAsState()
    val highlight by vm.highlight.collectAsState()
    // Se recalcula por minuto, no por segundo.
    val minute = now.epochSecond / 60
    val items = remember(minute) {
        vm.recent(now).flatMap { ev -> ev.locations.map { FeedItem(it, ev.instant) } }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(highlight, items.size) {
        val idx = items.indexOfFirst { it.location.id == highlight }
        if (idx >= 0) listState.animateScrollToItem(idx + 1)
    }
    val context = LocalContext.current

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row {
                        Text("Feed ", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = W420.Text)
                        Text("420", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = W420.Green)
                    }
                    Text(
                        "Las 4:20 que ya pasaron. ¿Te las perdiste? Tranqui,\nel mundo es redondo y mañana vuelven.",
                        fontSize = 13.sp, color = W420.TextDim,
                    )
                }
                LeafIcon(32.dp)
            }
        }
        itemsIndexed(items, key = { _, it -> it.location.id + it.instant.epochSecond }) { i, item ->
            val ago = Duration.between(item.instant, now)
            val verb = if (ago.toMinutes() < 60) "está en 4:20 ahora mismo" else {
                val day = item.instant.epochSecond / 86_400
                FEED_VERBS[Math.floorMod(item.location.id.hashCode() + day.toInt(), FEED_VERBS.size)]
            }
            val phrase = vm.phrase(item.location, settings, item.instant)
            FeedRow(
                location = item.location,
                title = verb.replaceFirstChar { it.uppercase() },
                phrase = phrase,
                ago = formatAgo(ago),
                highlighted = item.location.id == highlight,
                isFavorite = item.location.id in settings.favorites,
                onToggleFavorite = { vm.toggleFavorite(item.location.id) },
                onShare = { share(context, item.location, phrase) },
            )
        }
        if (items.isEmpty()) item {
            Text("Nada por acá todavía. Raro. Muy raro.", color = W420.TextDim)
        }
    }
}

@Composable
private fun FeedRow(
    location: World420Location,
    title: String,
    phrase: String,
    ago: String,
    highlighted: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) W420.SurfaceHigh else W420.Surface)
            .border(1.dp, if (highlighted) W420.Green else W420.Outline, RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CityThumb(location, 56.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(location.flag, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    location.city, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = W420.Text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text(ago, fontSize = 10.sp, color = W420.TextDim)
            }
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = W420.Green, maxLines = 1)
            Text(phrase, fontSize = 12.sp, color = W420.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Más", tint = W420.TextDim)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Compartir") },
                    leadingIcon = { Icon(Icons.Default.Share, null) },
                    onClick = { menu = false; onShare() },
                )
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos") },
                    leadingIcon = { Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null) },
                    onClick = { menu = false; onToggleFavorite() },
                )
            }
        }
    }
}

private fun share(context: Context, location: World420Location, phrase: String) {
    val text = "Son las 4:20 en ${location.city} ${location.flag}\n$phrase\n\n#420World — Distintas ciudades. La misma vibra."
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Compartir 4:20"))
}
