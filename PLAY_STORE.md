# 420 World — Publicar en Google Play

## 0. Antes de nada: el ID de la app
El `applicationId` es **`app.world420`** (en `app/build.gradle.kts`). Una vez subida la app a Play **no se puede cambiar nunca**.
Si prefieres otro (p. ej. `com.tunombre.world420`), cámbialo ahora en `applicationId` antes de la primera subida.

## 1. Crear tu clave de subida (una sola vez)
Ejecuta en PowerShell, en la carpeta del proyecto. Te pedirá una contraseña y tus datos:

```powershell
& "C:\Program Files\Android\Android Studio1\jbr\bin\keytool.exe" -genkeypair -v -keystore upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Luego crea el archivo `keystore.properties` en la raíz del proyecto (ya está en `.gitignore`):

```
storeFile=upload-key.jks
storePassword=TU_CONTRASEÑA
keyAlias=upload
keyPassword=TU_CONTRASEÑA
```

**Guarda `upload-key.jks` y la contraseña en un lugar seguro** (backup). Si los pierdes, tendrás que pedir a Google un reseteo de la clave de subida.

## 2. Generar el AAB firmado

```powershell
.\gradlew.bat bundleRelease
```

Resultado: `app\build\outputs\bundle\release\app-release.aab` → ese es el archivo que se sube a Play.
(En Android Studio también sirve: *Build → Generate Signed App Bundle*.)

Para cada actualización, sube `versionCode` (+1) y `versionName` en `app/build.gradle.kts`.

## 3. Play Console — checklist
1. Cuenta de desarrollador (pago único de 25 USD). Las cuentas personales nuevas deben hacer una **prueba cerrada con 12 testers durante 14 días** antes de poder publicar en producción.
2. **Crear app** → nombre "420 World", idioma español, App, Gratis.
3. **Política de privacidad**: publica `privacy-policy.html` en una URL pública (GitHub Pages, Google Sites, etc.) y pega la URL.
4. **Seguridad de los datos**: la app **no recopila ni comparte datos**. No usa internet. Marca "No se recopilan datos".
5. **Clasificación de contenido** (cuestionario IARC): responde con honestidad que hay **referencias a drogas (cannabis) en tono humorístico**. Probablemente quede +16/+18 (Mature). No hay venta ni consumo mostrado.
6. **Público objetivo**: solo **18+**. La app ya incluye confirmación de mayoría de edad al iniciar.
7. **Anuncios**: No contiene anuncios.
8. **Permisos**:
   - `SCHEDULE_EXACT_ALARM`: lo concede el usuario en Ajustes; no requiere declaración especial (no usamos `USE_EXACT_ALARM`, que Play restringe a apps de alarma/calendario).
   - `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`: estándar.
   - No hay servicio en primer plano (la notificación persistente usa un cronómetro nativo), así que no hay declaración de FGS.
9. **Ficha de Play Store**: icono 512×512, gráfico destacado 1024×500, mínimo 2 capturas de teléfono (puedes sacarlas del emulador), descripción corta y larga (abajo).

### Política de contenido — importante
Google Play prohíbe apps que **faciliten la venta** de marihuana o productos de cannabis. 420 World es un reloj mundial humorístico: no vende, no enlaza a tiendas, no geolocaliza dispensarios. **No agregues** nada de eso (ni links a tiendas, ni "delivery", ni precios), o la app será rechazada.

## 4. Textos sugeridos para la ficha

**Descripción corta (80 car.)**
> Cada vez que una ciudad del mundo llega a las 4:20, te enteras. Con humor.

**Descripción larga**
> 420 World convierte el reloj mundial en un feed de momentos 4:20.
>
> Cada vez que una ciudad del planeta llega a las 16:20, recibes una notificación corta, con bandera y una frase con humor local. Tokio, Katmandú, Ámsterdam, Buenos Aires, Nueva York… más de 60 ciudades que cubren todos los husos horarios del mundo, incluso los de :30 y :45 minutos.
>
> • Inicio: la próxima 4:20 con cuenta regresiva en vivo.
> • Feed 420: las 4:20 que ya ocurrieron hoy. Compártelas.
> • Mapa: mira la ola de las 4:20 recorriendo el planeta.
> • Configuración: todas las ciudades, solo las clave o tus favoritas; modo silencioso, horario de descanso, notificación fija con cuenta regresiva y tres estilos de frases (Meme, Relajado, Minimal).
>
> Sin cuentas, sin anuncios, sin internet: todo ocurre en tu teléfono.
>
> App de humor para mayores de 18 años. No vende ni promueve el consumo de ninguna sustancia.

## 5. QA recomendado antes de producción
- Probar en un Pixel y en un Samsung/Xiaomi (gestión agresiva de batería). Si en Xiaomi/Huawei no llegan alertas con la app cerrada, el usuario debe quitar la optimización de batería para 420 World.
- Reiniciar el teléfono → abrir Inicio → la próxima alerta sigue agendada.
- Cambiar zona horaria del teléfono → el countdown se recalcula.
