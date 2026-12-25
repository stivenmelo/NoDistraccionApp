# NoDistraccionApp: contexto del proyecto

Documento interno. Resume qué es la app, qué se ha decidido, cómo está hecha y qué falta.
Última actualización: 24 de diciembre de 2026.

## 1. Qué es

App Android para reducir la adicción al celular. Mide el uso, frena el scroll continuo y bloquea
apps al cumplir su tiempo diario, **sin formas fáciles de saltárselo**. Primero es para uso propio
en un Xiaomi/POCO (HyperOS 3, Android 16); después se quiere publicar en Google Play.

La interfaz está solo en español.

## 2. Decisiones de producto

| Tema | Decisión |
|---|---|
| Dureza | Estricta, sin restablecer el celular. No se usa Device Owner. |
| Scroll | Bloqueo directo tras 5 min seguidos (configurable), solo en apps elegidas. |
| Duración de la pausa | 15 min por defecto. Subirla alarga las pausas activas descontando lo ya esperado; bajarla no las acorta. |
| Límite diario | Por app. Al cumplirlo, bloqueo hasta mañana. **Sin prórrogas.** |
| Aflojar reglas | Subir o quitar un límite diario se aplica desde mañana. Endurecer es inmediato. |
| Quitar apps de la lista | No se puede si están en pausa o tienen límite diario. |
| Bloqueo del dispositivo | Manual y programado, sin salida de emergencia. Permitidas: llamadas, mensajería, utilidades y una lista propia. *Aplazado: no empezarlo sin que se pida.* |
| Estadísticas | Todas las apps, con filtro de vigiladas. Día, semana de lunes a domingo y mes de calendario. Uso por horas, promedio y comparación. Gráficas separadas por app, en barras apiladas o en anillo. |
| Motivación | Estadísticas (hechas), rachas y metas (*pendiente*). |
| Estilo | Material 3 Expressive con paleta verde propia. No usa los colores del fondo de pantalla. |

Regla general: no añadir salidas fáciles ni alternativas más suaves sin consultarlo.

## 3. Estado

**Hecho**
- Detección de scroll, pausa y pantalla de bloqueo.
- Límite diario por app y aplazamiento de los cambios que aflojan.
- Selector de apps, reglas generales y reglas por app.
- Estadísticas con historial propio.
- Petición de permisos y diseño Expressive en claro y oscuro.

**Pendiente**
1. Bloqueo del dispositivo completo, manual y programado. **Aplazado por ahora.**
2. Protección estricta (ver sección 7).
3. Espera de 24 h también para aflojar las reglas de scroll. Hoy esos cambios son inmediatos.
4. Rachas y metas.
5. Versión para Google Play (ver sección 8).

## 4. Cómo funciona

### Scroll
`ServicioBloqueo` (servicio de Accesibilidad) recibe `TYPE_VIEW_SCROLLED` solo de las apps vigiladas.
`ScrollTracker` mide la sesión: una pausa de hasta 60 s no la corta, porque ver un video corto sigue
siendo scroll. Se ignoran los eventos sin desplazamiento que emiten las listas al abrirse.

### Límite diario
El tiempo sale de `UsageStatsManager` (`MedidorUso` + `CalculadorUso`). Al abrirse una app con límite,
el servicio programa la revisión para el momento en que se cumpliría, con un máximo de 30 s entre
revisiones. Al cumplirse se anota el día (`agotada_dia:`) y ningún cambio de ajustes lo deshace.

### Pantalla de bloqueo
Es una capa `TYPE_ACCESSIBILITY_OVERLAY`, así que no necesita el permiso de mostrarse sobre otras apps
ni el de ventanas emergentes de Xiaomi. Siempre se envía además al inicio para pausar la app de debajo.

### Estadísticas
Android borra el detalle de uso a los pocos días. `HistorialUso` copia los días terminados a una base
SQLite propia; hoy se lee en vivo. La copia se hace al conectar el servicio, una vez al día y al abrir
Estadísticas. Detalles que conviene recordar:
- Al instalar solo se recupera lo que Android aún conserve (unos días). Los meses anteriores no existen.
- El primer día recuperado se descarta por estar incompleto.
- No cuentan las pantallas de inicio ni la interfaz del sistema. Lo que no tiene icono va a "Otras apps y sistema".
- Las 6 apps más usadas llevan color; el resto va a "Otras" en gris. El color de cada app se recuerda en las
  preferencias `colores_apps`, para que no cambie entre fechas ni filtros.
- Hoy se compara con ayer **a la misma hora**; semanas y meses, por promedio diario de días terminados.

## 5. Estructura

`app/src/main/java/com/example/nodistraccionapp/`

| Archivo | Contenido |
|---|---|
| `bloqueo/ServicioBloqueo` | Servicio de Accesibilidad: une scroll, límites y bloqueo |
| `bloqueo/PantallaBloqueo` | Capa de bloqueo (vistas clásicas, no Compose) |
| `bloqueo/Ajustes` | Configuración y bloqueos, en SharedPreferences |
| `bloqueo/ScrollTracker`, `Pausa`, `LimiteDiario`, `CalculadorUso`, `Dia` | Lógica sin interfaz |
| `bloqueo/MedidorUso` | Lectura de eventos de uso del sistema |
| `bloqueo/Diagnostico` | Última lectura de scroll por app, en memoria |
| `estadisticas/Periodo`, `Estadisticas` | Períodos y cálculos |
| `estadisticas/Colores` | Reparto de colores entre apps |
| `estadisticas/HistorialUso` | Base de datos `historial_uso.db` |
| `ui/PantallaPrincipal` | Navegación y permisos |
| `ui/Inicio`, `TarjetaApp`, `HojaApp`, `SelectorApps`, `SelectorTiempo`, `PantallaPermiso` | Pantallas |
| `ui/estadisticas/` | Pantalla de estadísticas, barras apiladas, anillo y colores de las series |
| `ui/Componentes`, `Duracion`, `theme/` | Piezas compartidas, textos de tiempo y tema |

Las pruebas unitarias están en `app/src/test` y cubren la lógica sin interfaz.

### Claves de SharedPreferences (`ajustes`)
`apps_vigiladas`, `apps_sin_scroll`, `limite_scroll_min`, `duracion_bloqueo_min`,
`bloqueo_desde:<paquete>`, `bloqueo_hasta:<paquete>`, `limite_diario:<paquete>`
(`actual;pendiente;desdeDia`), `agotada_dia:<paquete>`, `aviso_fabricante_visto`.

## 6. Técnica

- Kotlin y Jetpack Compose. `minSdk` 24, `compileSdk` y `targetSdk` 37.
- Material 3 **1.5.0** está fijado aparte del BOM: trae Expressive y compila con el SDK 37.0.
  Compose 1.13 ya exige el SDK 37.1.
- Código, comentarios y textos en español. Los textos visibles van en `strings.xml`.
- Repositorio público: https://github.com/stivenmelo/NoDistraccionApp. No subir claves ni datos personales.
- Sin dependencias de red: ningún dato sale del celular.
- `java.time` no se usa porque `minSdk` es 24; los días son enteros `AAAAMMDD` (`Dia`).

Compilar y probar:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew testDebugUnitTest lintDebug assembleDebug
```

### Permisos en el celular
| Permiso | Para qué | En HyperOS (inglés) |
|---|---|---|
| Accesibilidad | Detectar scroll y bloquear | Accessibility > NoDistraccionApp |
| Datos de uso | Límite diario y estadísticas | Usage access > Permit usage access |
| Inicio automático | Que HyperOS no apague la vigilancia | Background autostart |
| Batería sin restricciones | Lo mismo | App info > Power > No restrictions |

### Al probar
- `uiautomator dump` desactiva temporalmente el servicio de Accesibilidad: mejor capturas y coordenadas.
- `am force-stop` también lo apaga. Reinstalar con `adb install -r` lo conserva.
- HyperOS pide confirmar en pantalla cada instalación por USB.

## 7. Formas conocidas de saltárselo

Se cierran en la fase de protección estricta:
- Cambiar la fecha o la hora (todo usa el reloj del sistema).
- Quitar los permisos, borrar los datos de la app o desinstalarla.
- Desactivar "Frenar el scroll" en una app o subir el scroll permitido, que hoy es inmediato.

Sin solución razonable en una app normal: modo seguro y desinstalación por cable.

## 8. Google Play

- Su política no permite usar Accesibilidad para impedir que se desinstale una app, salvo control
  parental o empresas. Plan: una versión propia estricta y otra para Play sin esa protección.
- Hay que cambiar el identificador `com.example.nodistraccionapp`, que Play no acepta.
- Harán falta declaración de uso de Accesibilidad y política de privacidad.

## 9. Limitaciones conocidas

- No todas las apps informan su scroll. En ellas conviene el límite diario.
- Un carrusel que avanza solo puede contar como scroll.
- Un video de más de 60 s sin deslizar reinicia la cuenta de scroll.
- El botón "Abrir ajustes" del aviso para Xiaomi abre la información de la app, donde HyperOS 3 no
  muestra el inicio automático. La pantalla correcta es
  `com.miui.securitycenter/com.miui.permcenter.autostart.AutoStartManagementActivity`.
