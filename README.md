# NoDistraccionApp

App Android para usar menos el celular. Mide tu tiempo en pantalla, frena el scroll sin fin y bloquea
cada app cuando cumple su tiempo diario, sin botón de "5 minutos más".

<p>
  <img src="docs/inicio.png" width="240" alt="Pantalla de inicio con la protección activa, las reglas y las apps vigiladas">
  <img src="docs/estadisticas.png" width="240" alt="Estadísticas del mes con un anillo que reparte el tiempo por app">
  <img src="docs/bloqueo.png" width="240" alt="Pantalla de bloqueo con la cuenta atrás hasta mañana">
</p>

*Capturas hechas con datos de ejemplo.*

## Qué hace

- **Freno de scroll.** Si deslizas sin parar en una app vigilada (5 minutos por defecto), la pone en pausa
  durante el tiempo que elijas.
- **Límite diario por app.** Al cumplirlo, la app queda bloqueada hasta mañana, sin prórrogas. Bajar un
  límite vale al instante; subirlo o quitarlo se aplica desde el día siguiente.
- **Estadísticas.** Tiempo en pantalla por día, semana o mes, repartido por apps en barras o en anillo, con
  promedio, uso por horas y comparación con el período anterior.
- **Privada.** No usa internet ni tiene servidores: la app no envía tus datos a nadie. Si tienes activada la
  copia de seguridad de Android, esta puede incluir los ajustes y el historial.

La interfaz está en español, con diseño Material 3 Expressive en claro y oscuro.

## Estado

Proyecto personal en desarrollo. Todavía no está en Google Play y no hay versiones para descargar: hay que
compilarlo.

Limitaciones actuales:

- No todas las apps informan de su scroll. En ellas conviene usar el límite diario.
- Los límites aún se pueden evitar cambiando la hora del sistema, quitando los permisos o desinstalando la app.
- Android solo conserva unos días de detalle de uso, así que el historial se va completando desde que se
  instala la app.

## Compilar

Necesitas Android Studio, con el SDK de Android 37, y un celular con Android 7.0 o posterior.

```bash
git clone https://github.com/stivenmelo/NoDistraccionApp.git
cd NoDistraccionApp
./gradlew assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/`. También puedes abrir la carpeta en Android Studio y pulsar
**Run**.

Para pasar las pruebas y el análisis de código:

```bash
./gradlew testDebugUnitTest lintDebug
```

## Permisos

| Permiso | Para qué se usa |
|---|---|
| Accesibilidad | Detectar el scroll en las apps vigiladas y mostrar la pantalla de bloqueo. No lee el contenido de la pantalla. |
| Acceso a datos de uso | Medir el tiempo de cada app para los límites diarios y las estadísticas. |

En Xiaomi, Redmi y POCO conviene activar además el inicio automático y quitar las restricciones de batería,
para que el sistema no cierre la protección.

## Tecnología

Kotlin, Jetpack Compose y Material 3. El bloqueo funciona con un servicio de Accesibilidad, el uso se lee con
`UsageStatsManager` y el historial se guarda en SQLite.

Las decisiones, la arquitectura y lo pendiente están en [CONTEXTO.md](CONTEXTO.md).
