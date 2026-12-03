# 420 World

*Distintas ciudades. La misma vibra.* — App Android (Kotlin + Jetpack Compose) que notifica cada vez que una ciudad del mundo llega a las 16:20.

## Estructura
```
app/src/main/
  assets/cities.json            ← ciudades, zonas horarias y frases (editar aquí para sumar contenido)
  java/app/world420/
    data/model                  ← World420Location, Event420, enums
    data/repository             ← LocationRepository (lee cities.json)
    data/local                  ← PreferencesDataStore (ajustes + dedupe)
    domain/                     ← CalculateNext420UseCase, PhrasePicker, NotificationFilter
    notifications/              ← NotificationScheduler, NotificationReceiver, BootReceiver, NotificationFactory
    ui/{home,feed,map,settings,theme,components}
    MainActivity.kt             ← onboarding (+18, permiso) y navegación
```

## Cómo funciona
- **Motor**: `java.time` con zonas reales (soporta +5:45, +8:45, +12:45, −9:30 y horario de verano).
- **Una sola alarma** con `AlarmManager` (exacta si el usuario concede "Alarmas y recordatorios"; si no, inexacta). Al sonar publica la alerta y agenda la siguiente.
- **Sin duplicados**: se guarda el último instante atendido; re-publicar usa un id estable por instante.
- **Reinicio / cambio de hora / zona**: `BootReceiver` reprograma.
- **Notificación persistente** con cronómetro nativo en cuenta regresiva (sin servicio en primer plano).
- **Feed** calculado localmente (últimas 24 h), sin internet. Frase determinista por ciudad+día, así notificación y Feed coinciden.

## Compilar
Requiere el JDK de Android Studio (`C:\Program Files\Android\Android Studio1\jbr`).
```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio1\jbr"; .\gradlew.bat assembleDebug testDebugUnitTest
```
Si Gradle falla con *"Unable to establish loopback connection"*, agrega antes: `$env:JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=$env:USERPROFILE\.gradle\tmp"`.

Para publicar: ver [PLAY_STORE.md](PLAY_STORE.md).
