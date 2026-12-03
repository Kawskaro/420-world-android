package app.world420.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.world420.data.local.Settings
import app.world420.data.model.Event420
import app.world420.data.model.FrequencyMode
import app.world420.data.model.PhraseStyle
import app.world420.notifications.NotificationFactory
import app.world420.notifications.NotificationScheduler
import app.world420.ui.MainViewModel
import app.world420.ui.components.LeafIcon
import app.world420.ui.components.SectionTitle
import app.world420.ui.theme.W420
import java.time.Instant

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val s by vm.settings.collectAsState()
    val now by vm.now.collectAsState()
    val context = LocalContext.current
    var notifAllowed by remember { mutableStateOf(true) }
    var exactAllowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        notifAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        exactAllowed = NotificationScheduler.canScheduleExact(context)
        vm.reschedule()
        onPauseOrDispose { }
    }
    var showFavorites by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            Text("Configuración", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = W420.Text)
            Text("Tú decides cuántas veces al día te interrumpimos (con cariño).", fontSize = 13.sp, color = W420.TextDim)
        }

        if (!notifAllowed) {
            WarningCard(
                "Las notificaciones están bloqueadas",
                "Sin permiso, 420 World no puede avisarte. Actívalas en los ajustes del sistema.",
                "Abrir ajustes",
            ) { openAppNotificationSettings(context) }
        }
        if (!exactAllowed) {
            WarningCard(
                "Alarmas exactas desactivadas",
                "Sin esto, los avisos pueden llegar unos minutos tarde. Y llegar tarde a las 4:20 es como llegar al asado cuando ya no queda choripán.",
                "Permitir",
            ) { openExactAlarmSettings(context) }
        }

        SectionTitle("Notificaciones")
        ToggleRow("Todas las notificaciones", "Recibe una alerta cada vez que una ciudad llegue a las 4:20.", s.notificationsEnabled) { v ->
            vm.update { it.copy(notificationsEnabled = v) }
        }
        Card {
            Text("Frecuencia", fontWeight = FontWeight.SemiBold, color = W420.Text, fontSize = 14.sp)
            Spacer(Modifier.padding(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeChip("Todo", s.mode == FrequencyMode.ALL, Modifier.weight(1f)) { vm.update { it.copy(mode = FrequencyMode.ALL) } }
                ModeChip("Ciudades clave", s.mode == FrequencyMode.KEY_CITIES, Modifier.weight(1f)) { vm.update { it.copy(mode = FrequencyMode.KEY_CITIES) } }
                ModeChip("Favoritos", s.mode == FrequencyMode.FAVORITES, Modifier.weight(1f)) { vm.update { it.copy(mode = FrequencyMode.FAVORITES) } }
            }
            Spacer(Modifier.padding(2.dp))
            Text(
                when (s.mode) {
                    FrequencyMode.ALL -> "Todas las zonas horarias del planeta. Modo ‘no tengo nada que hacer’."
                    FrequencyMode.KEY_CITIES -> "Solo ciudades clave (Ámsterdam, Santiago, Denver…) y tus favoritos. Modo ‘tengo pega’."
                    FrequencyMode.FAVORITES -> if (s.favorites.isEmpty()) "Sin favoritos no te llega nada, compadre. Elige algunos abajo." else "Solo tus ${s.favorites.size} lugares favoritos."
                },
                fontSize = 12.sp, color = if (s.mode == FrequencyMode.FAVORITES && s.favorites.isEmpty()) Color420Warn else W420.TextDim,
            )
        }
        ToggleRow("Notificación persistente", "Cuenta regresiva fija en la barra. Para los ansiosos.", s.persistent) { v ->
            vm.update { it.copy(persistent = v) }
        }
        ToggleRow("Modo silencioso", "Mismas alertas, sin sonido. Ideal para la reunión de las 4.", s.silent) { v ->
            vm.update { it.copy(silent = v) }
        }
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Horario de descanso", fontWeight = FontWeight.SemiBold, color = W420.Text, fontSize = 14.sp)
                    Text("Para que Tokio no te despierte a las 3 de la mañana.", fontSize = 12.sp, color = W420.TextDim)
                }
                GreenSwitch(s.quietHoursEnabled) { v -> vm.update { it.copy(quietHoursEnabled = v) } }
            }
            if (s.quietHoursEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    HourStepper("Desde", s.quietStartHour) { h -> vm.update { it.copy(quietStartHour = h) } }
                    Spacer(Modifier.width(16.dp))
                    HourStepper("Hasta", s.quietEndHour) { h -> vm.update { it.copy(quietEndHour = h) } }
                }
            }
        }
        Card(Modifier.clickable { showFavorites = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Favorite, null, tint = W420.Green)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Favoritos", fontWeight = FontWeight.SemiBold, color = W420.Text, fontSize = 14.sp)
                    Text(
                        if (s.favorites.isEmpty()) "Las que nunca te puedes perder. Tus regalonas." else "${s.favorites.size} seleccionados · nunca se omiten",
                        fontSize = 12.sp, color = W420.TextDim,
                    )
                }
                Text("Elegir", color = W420.Green, fontSize = 13.sp)
            }
        }

        SectionTitle("Estilo", "Elige el tono de los mensajes.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StyleCard("😎", "Meme", "Talla y chiste", s.style == PhraseStyle.MEME, Modifier.weight(1f)) { vm.update { it.copy(style = PhraseStyle.MEME) } }
            StyleCard("🌿", "Relajado", "Zen y buena onda", s.style == PhraseStyle.RELAXED, Modifier.weight(1f)) { vm.update { it.copy(style = PhraseStyle.RELAXED) } }
            StyleCard("⏺", "Minimal", "Seco y al grano", s.style == PhraseStyle.MINIMAL, Modifier.weight(1f)) { vm.update { it.copy(style = PhraseStyle.MINIMAL) } }
        }
        val preview = vm.upcoming(s, now).firstOrNull()
        if (preview != null) {
            Card {
                Text("Vista previa de notificación", fontSize = 12.sp, color = W420.TextDim)
                Spacer(Modifier.padding(3.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color420Notif).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LeafIcon(28.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Son las 4:20 en ${preview.primary.city} ${preview.primary.flag}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = W420.Text)
                        Text(vm.phrase(preview.primary, s, preview.instant), fontSize = 12.sp, color = W420.TextDim)
                    }
                    Text("ahora", fontSize = 10.sp, color = W420.TextDim)
                }
                Spacer(Modifier.padding(3.dp))
                OutlinedButton(
                    onClick = {
                        NotificationFactory.post420(context, Event420(Instant.now(), preview.locations), s)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Notifications, null, tint = W420.Green)
                    Spacer(Modifier.width(8.dp))
                    Text("Enviar notificación de prueba", color = W420.Green)
                }
            }
        }

        Spacer(Modifier.padding(4.dp))
        Text(
            "420 World 0.1 · Sin cuentas ni servidores: todo ocurre en tu teléfono.\n" +
                "App de humor para mayores de 18 años. No vende ni promueve el consumo de ninguna sustancia.",
            fontSize = 11.sp, color = W420.TextDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.padding(8.dp))
    }

    if (showFavorites) FavoritesDialog(vm, s) { showFavorites = false }
}

private val Color420Warn = androidx.compose.ui.graphics.Color(0xFFFFC857)
private val Color420Notif = androidx.compose.ui.graphics.Color(0xFF1C3A2C)

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W420.Surface)
            .border(1.dp, W420.Outline, RoundedCornerShape(16.dp)).padding(14.dp)
    ) { content() }
}

@Composable
private fun GreenSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(checkedTrackColor = W420.Green, checkedThumbColor = W420.Background),
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(Modifier.clickable { onChange(!checked) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = W420.Text, fontSize = 14.sp)
                Text(subtitle, fontSize = 12.sp, color = W420.TextDim)
            }
            Spacer(Modifier.width(8.dp))
            GreenSwitch(checked, onChange)
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label, fontSize = 12.sp, textAlign = TextAlign.Center,
        color = if (selected) W420.Background else W420.Text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        modifier = modifier.clip(RoundedCornerShape(50))
            .background(if (selected) W420.Green else W420.SurfaceHigh)
            .clickable(onClick = onClick).padding(vertical = 9.dp),
    )
}

@Composable
private fun StyleCard(emoji: String, title: String, sub: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(W420.Surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) W420.Green else W420.Outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 22.sp)
        Text(title, fontWeight = FontWeight.Bold, color = if (selected) W420.Green else W420.Text, fontSize = 13.sp)
        Text(sub, fontSize = 10.sp, color = W420.TextDim, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ", fontSize = 12.sp, color = W420.TextDim)
        TextButton(onClick = { onChange((hour + 23) % 24) }) { Text("−", color = W420.Green) }
        Text("%02d:00".format(hour), color = W420.Text, fontWeight = FontWeight.Bold)
        TextButton(onClick = { onChange((hour + 1) % 24) }) { Text("+", color = W420.Green) }
    }
}

@Composable
private fun WarningCard(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color420Warn.copy(alpha = 0.10f))
            .border(1.dp, Color420Warn.copy(alpha = 0.5f), RoundedCornerShape(16.dp)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Warning, null, tint = Color420Warn)
            Spacer(Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.Bold, color = W420.Text)
        }
        Text(body, fontSize = 12.sp, color = W420.TextDim, modifier = Modifier.padding(vertical = 6.dp))
        TextButton(onClick = onAction) { Text(action, color = Color420Warn) }
    }
}

@Composable
private fun FavoritesDialog(vm: MainViewModel, s: Settings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo", color = W420.Green) } },
        title = { Text("Favoritos") },
        containerColor = W420.Surface,
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(vm.repo.locations.sortedBy { it.city }, key = { it.id }) { loc ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.toggleFavorite(loc.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = loc.id in s.favorites, onCheckedChange = { vm.toggleFavorite(loc.id) },
                            colors = CheckboxDefaults.colors(checkedColor = W420.Green, checkmarkColor = W420.Background),
                        )
                        Text("${loc.flag}  ${loc.city}", color = W420.Text)
                        Spacer(Modifier.weight(1f))
                        Text(loc.country, fontSize = 11.sp, color = W420.TextDim)
                    }
                }
            }
        },
    )
}

private fun openAppNotificationSettings(context: Context) {
    val i = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(i)
}

fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val i = Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }
}
