package app.world420

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.world420.notifications.NotificationFactory
import app.world420.ui.MainViewModel
import app.world420.ui.components.AppMark
import app.world420.ui.components.SmokeBackground
import app.world420.ui.feed.FeedScreen
import app.world420.ui.home.HomeScreen
import app.world420.ui.map.MapScreen
import app.world420.ui.settings.SettingsScreen
import app.world420.ui.theme.W420
import app.world420.ui.theme.World420Theme

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()
    private val openFeed = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { vm.onboarded.value == null }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        NotificationFactory.createChannels(this)
        vm.reschedule()
        handleIntent(intent)

        setContent {
            World420Theme {
                val onboarded by vm.onboarded.collectAsState()
                Box(Modifier.fillMaxSize()) {
                    SmokeBackground()
                    when (onboarded) {
                        null -> Unit
                        false -> Onboarding(onDone = { vm.finishOnboarding(); vm.reschedule() })
                        true -> AppScaffold(vm, openFeed.value)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val city = intent?.getStringExtra(NotificationFactory.EXTRA_CITY_ID) ?: return
        vm.setHighlight(city)
        openFeed.value++
    }
}

private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Inicio", Icons.Default.Home),
    FEED("feed", "Feed", Icons.Default.List),
    MAP("map", "Mapa", Icons.Default.LocationOn),
    SETTINGS("settings", "Configuración", Icons.Default.Settings),
}

@Composable
private fun AppScaffold(vm: MainViewModel, openFeedSignal: Int) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    fun go(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    LaunchedEffect(openFeedSignal) { if (openFeedSignal > 0) go(Tab.FEED.route) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            NavigationBar(containerColor = W420.Background.copy(alpha = 0.96f)) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.route,
                        onClick = { go(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = W420.Green,
                            selectedTextColor = W420.Green,
                            indicatorColor = W420.Green.copy(alpha = 0.14f),
                            unselectedIconColor = W420.TextDim,
                            unselectedTextColor = W420.TextDim,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Tab.HOME.route, modifier = Modifier.padding(padding)) {
            composable(Tab.HOME.route) {
                HomeScreen(vm, onOpenMap = { go(Tab.MAP.route) }, onOpenSettings = { go(Tab.SETTINGS.route) })
            }
            composable(Tab.FEED.route) { FeedScreen(vm) }
            composable(Tab.MAP.route) { MapScreen(vm) }
            composable(Tab.SETTINGS.route) { SettingsScreen(vm) }
        }
    }
}

@Composable
private fun Onboarding(onDone: () -> Unit) {
    var adult by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppMark(96.dp)
        Spacer(Modifier.height(20.dp))
        Row {
            Text("420 ", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = W420.Text)
            Text("World", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = W420.Green)
        }
        Text("Distintas ciudades. La misma vibra.", color = W420.Mint, fontSize = 15.sp)
        Spacer(Modifier.height(28.dp))
        Text(
            "Cada vez que una ciudad del mundo llega a las 16:20, te llega una alerta con humor local. Unas 40 veces al día, si te la puedes.\n\n" +
                "No tienes que abrir la app: tu barra de notificaciones es el show. Tú solo pon cara de que estás trabajando.",
            color = W420.TextDim, textAlign = TextAlign.Center, fontSize = 14.sp,
        )
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(
                checked = adult, onCheckedChange = { adult = it },
                colors = CheckboxDefaults.colors(checkedColor = W420.Green, checkmarkColor = W420.Background),
            )
            Spacer(Modifier.width(4.dp))
            Text("Tengo 18 años o más", color = W420.Text)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else onDone()
            },
            enabled = adult,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = W420.Green, contentColor = W420.Background),
        ) { Text("Dale, prende las alertas", fontWeight = FontWeight.Bold) }
    }
}
