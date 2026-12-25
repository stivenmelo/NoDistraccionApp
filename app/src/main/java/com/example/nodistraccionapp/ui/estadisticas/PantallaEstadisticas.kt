package com.example.nodistraccionapp.ui.estadisticas

import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.bloqueo.Ajustes
import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.MedidorUso
import com.example.nodistraccionapp.estadisticas.DatosUso
import com.example.nodistraccionapp.estadisticas.Escala
import com.example.nodistraccionapp.estadisticas.Estadisticas
import com.example.nodistraccionapp.estadisticas.HistorialUso
import com.example.nodistraccionapp.estadisticas.Periodo
import com.example.nodistraccionapp.estadisticas.UsoApp
import com.example.nodistraccionapp.estadisticas.calcularEstadisticas
import com.example.nodistraccionapp.ui.AlVolver
import com.example.nodistraccionapp.ui.AppInstalada
import com.example.nodistraccionapp.ui.BotonGrande
import com.example.nodistraccionapp.ui.IconoConForma
import com.example.nodistraccionapp.ui.ReglasDeApp
import com.example.nodistraccionapp.ui.Seccion
import com.example.nodistraccionapp.ui.Tarjeta
import com.example.nodistraccionapp.ui.TituloPantalla
import com.example.nodistraccionapp.ui.datosEnVivo
import com.example.nodistraccionapp.ui.formaDeGrupo
import com.example.nodistraccionapp.ui.paquetesDeInicio
import com.example.nodistraccionapp.ui.textoUsado
import com.example.nodistraccionapp.ui.textoUso
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val ESPANOL = Locale.forLanguageTag("es")
private const val APPS_RESUMEN = APPS_CON_COLOR

/** Agrupa lo que no tiene icono en el inicio: llamadas en curso, avisos del sistema, apps borradas… */
private const val OTRAS = ""

/** Tiempo en pantalla por día, semana o mes, con sus apps más usadas. */
@Composable
fun PantallaEstadisticas(
    bordes: PaddingValues,
    ajustes: Ajustes,
    apps: List<AppInstalada>?,
    vigiladas: Set<String>,
    alCambiarReglas: () -> Unit,
) {
    val context = LocalContext.current
    val medidor = remember { MedidorUso(context) }
    var permiso by remember { mutableStateOf(medidor.tienePermiso()) }
    AlVolver { permiso = medidor.tienePermiso() }

    val hoy = Dia.hoy()
    var escala by rememberSaveable { mutableStateOf(Escala.DIA) }
    var referencia by rememberSaveable { mutableIntStateOf(hoy) }
    var soloVigiladas by rememberSaveable { mutableStateOf(false) }
    var verTodas by rememberSaveable { mutableStateOf(false) }
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }
    val periodo = remember(escala, referencia) { Periodo.de(escala, referencia) }

    val datos by datosEnVivo(periodo, permiso, cadaMs = 30_000) {
        if (permiso) HistorialUso.de(context).consultar(periodo) else null
    }
    val inicios = remember { paquetesDeInicio(context) }
    val porPaquete = remember(apps) { apps.orEmpty().associateBy { it.paquete } }
    val resumen = remember(datos, apps, soloVigiladas, vigiladas) {
        datos?.takeIf { apps != null }?.let {
            resumir(it, hoy) { paquete ->
                when {
                    paquete in inicios || paquete == SISTEMA -> null
                    soloVigiladas -> paquete.takeIf { paquete in vigiladas }
                    paquete in porPaquete -> paquete
                    else -> OTRAS
                }
            }
        }
    }

    val oscuro = isSystemInDarkTheme()
    val paleta = remember { ColoresApps(context) }
    val otras = stringResource(R.string.otras)
    val series = remember(resumen, porPaquete, oscuro, otras) {
        val conColor = resumen?.apps.orEmpty().map { it.paquete }.filter { it != OTRAS }.take(APPS_CON_COLOR)
        val colores = paleta.de(conColor, oscuro)
        val propias = conColor.map { Serie(it, porPaquete[it]?.nombre ?: it, colores.getValue(it)) }
        if (resumen != null && resumen.apps.size > propias.size) propias + Serie(null, otras, colorOtras(oscuro))
        else propias
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(top = bordes.calculateTopPadding()),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bordes.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        item { TituloPantalla(stringResource(R.string.estadisticas_titulo)) }
        if (!permiso) {
            item {
                SinPermiso { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            }
            return@LazyColumn
        }
        item {
            SelectorEscala(escala) {
                escala = it
                // Al ampliar la vista se conserva la fecha; un período con hoy vuelve a hoy.
                if (Periodo.de(it, referencia).contiene(hoy)) referencia = hoy
                verTodas = false
            }
        }
        item {
            SelectorPeriodo(
                texto = nombreDe(periodo, hoy),
                hayAnterior = datos?.let { it.primerDia < periodo.inicio } == true,
                haySiguiente = !periodo.contiene(hoy),
                alAnterior = { referencia = periodo.anterior().fin },
                alSiguiente = { referencia = minOf(periodo.siguiente().inicio, hoy) },
            )
        }
        item {
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!soloVigiladas, { soloVigiladas = false }, { Text(stringResource(R.string.filtro_todas)) })
                FilterChip(soloVigiladas, { soloVigiladas = true }, { Text(stringResource(R.string.filtro_vigiladas)) })
            }
        }
        val e = resumen
        val visto = datos?.periodo
        if (e == null || visto == null) {
            item {
                Box(Modifier.fillMaxWidth().height(320.dp), Alignment.Center) { LoadingIndicator(Modifier.size(64.dp)) }
            }
            return@LazyColumn
        }
        item { TarjetaTotal(e, visto, hoy) }
        item {
            Tarjeta(Modifier.padding(top = 12.dp)) {
                GraficaApps(
                    valores = e.barras,
                    series = series,
                    nombre = { i ->
                        if (visto.escala == Escala.DIA) nombreHora(i)
                        else fecha(Dia.sumar(visto.inicio, i), "EEEE d")
                    },
                    marca = { i -> marcaDe(visto.escala, i) },
                    conAnillo = true,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        if (visto.escala != Escala.DIA) {
            item { Seccion(stringResource(R.string.por_horas)) }
            item {
                Tarjeta {
                    GraficaApps(
                        valores = e.porHora,
                        series = series,
                        nombre = ::nombreHora,
                        marca = { i -> marcaDe(Escala.DIA, i) },
                        conAnillo = false,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        }
        if (e.apps.isNotEmpty()) {
            item {
                Seccion(stringResource(R.string.mas_usadas)) {
                    if (e.apps.size > APPS_RESUMEN) {
                        TextButton(onClick = { verTodas = !verTodas }, shapes = ButtonDefaults.shapes()) {
                            Text(
                                if (verTodas) stringResource(R.string.ver_menos)
                                else stringResource(R.string.ver_todas, e.apps.size)
                            )
                        }
                    }
                }
            }
            val visibles = if (verTodas) e.apps else e.apps.take(APPS_RESUMEN)
            itemsIndexed(visibles, key = { _, uso -> uso.paquete }) { i, uso ->
                val app = porPaquete[uso.paquete]
                FilaUsoApp(
                    uso = uso,
                    app = app,
                    puesto = i,
                    total = visibles.size,
                    parte = uso.ms.toFloat() / e.totalMs,
                    relativo = uso.ms.toFloat() / e.apps.first().ms,
                    color = series.find { it.paquete == uso.paquete }?.color ?: colorOtras(oscuro),
                    alPulsar = if (app?.vigilable == true) ({ abierta = uso.paquete }) else null,
                )
            }
        }
        item {
            Text(
                stringResource(R.string.historial_nota, fecha(datos?.primerDia ?: hoy, "d 'de' MMMM")),
                Modifier.fillMaxWidth().padding(top = 20.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }

    porPaquete[abierta]?.let { app ->
        ReglasDeApp(
            app = app,
            ajustes = ajustes,
            alGuardar = {
                alCambiarReglas()
                abierta = null
            },
            alCerrar = { abierta = null },
        )
    }
}

private const val SISTEMA = "com.android.systemui"

/** Aplica el filtro y agrupa: [grupo] devuelve bajo qué nombre cuenta un paquete, o null si no cuenta. */
private fun resumir(datos: DatosUso, hoy: Int, grupo: (String) -> String?): Estadisticas {
    val reloj = Calendar.getInstance()
    return calcularEstadisticas(
        periodo = datos.periodo,
        filas = datos.filas.mapNotNull { fila -> grupo(fila.paquete)?.let { fila.copy(paquete = it) } },
        diasConDatos = datos.dias,
        hoy = hoy,
        ahora = reloj.get(Calendar.HOUR_OF_DAY) * 60 + reloj.get(Calendar.MINUTE),
    )
}

@Composable
private fun SelectorEscala(actual: Escala, alElegir: (Escala) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        Escala.entries.forEachIndexed { i, escala ->
            ToggleButton(
                checked = escala == actual,
                onCheckedChange = { alElegir(escala) },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    Escala.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(stringResource(escala.nombre)) }
        }
    }
}

@get:StringRes
private val Escala.nombre: Int
    get() = when (this) {
        Escala.DIA -> R.string.escala_dia
        Escala.SEMANA -> R.string.escala_semana
        Escala.MES -> R.string.escala_mes
    }

@Composable
private fun SelectorPeriodo(
    texto: String,
    hayAnterior: Boolean,
    haySiguiente: Boolean,
    alAnterior: () -> Unit,
    alSiguiente: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(alAnterior, IconButtonDefaults.shapes(), enabled = hayAnterior) {
            Icon(painterResource(R.drawable.ic_flecha_atras), stringResource(R.string.periodo_anterior))
        }
        Text(
            texto,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(alSiguiente, IconButtonDefaults.shapes(), enabled = haySiguiente) {
            Icon(painterResource(R.drawable.ic_flecha), stringResource(R.string.periodo_siguiente))
        }
    }
}

@Composable
private fun TarjetaTotal(e: Estadisticas, periodo: Periodo, hoy: Int) {
    val colores = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = colores.primaryContainer,
        contentColor = colores.onPrimaryContainer,
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(stringResource(R.string.tiempo_pantalla), style = MaterialTheme.typography.titleMedium)
            Text(textoUsado(e.totalMs), style = MaterialTheme.typography.displayMediumEmphasized)
            if (periodo.escala != Escala.DIA) {
                Text(
                    stringResource(R.string.promedio_diario, textoUsado(e.promedioMs)),
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Comparacion(e.cambioMs, periodo, hoy)
        }
    }
}

@Composable
private fun Comparacion(cambioMs: Long?, periodo: Periodo, hoy: Int) {
    val contra = stringResource(
        when (periodo.escala) {
            Escala.DIA -> if (periodo.inicio == hoy) R.string.contra_ayer else R.string.contra_dia
            Escala.SEMANA -> R.string.contra_semana
            Escala.MES -> R.string.contra_mes
        }
    )
    val igual = cambioMs != null && abs(cambioMs) < 60_000
    Row(
        Modifier.padding(top = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (cambioMs != null && !igual) {
            IconoConForma(
                if (cambioMs < 0) R.drawable.ic_baja else R.drawable.ic_sube,
                forma = MaterialShapes.Cookie6Sided,
                tamano = 36.dp,
                fondo = MaterialTheme.colorScheme.onPrimaryContainer,
                color = MaterialTheme.colorScheme.primaryContainer,
            )
        }
        Text(
            when {
                cambioMs == null -> stringResource(R.string.sin_comparacion)
                igual -> stringResource(R.string.cambio_igual, contra)
                cambioMs < 0 -> stringResource(R.string.cambio_menos, textoUsado(-cambioMs), contra)
                else -> stringResource(R.string.cambio_mas, textoUsado(cambioMs), contra)
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun FilaUsoApp(
    uso: UsoApp,
    app: AppInstalada?,
    puesto: Int,
    total: Int,
    parte: Float,
    relativo: Float,
    color: Color,
    alPulsar: (() -> Unit)?,
) {
    val colores = MaterialTheme.colorScheme
    Tarjeta(forma = formaDeGrupo(puesto, total), alPulsar = alPulsar) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (app != null) {
                Image(app.icono, contentDescription = null, Modifier.size(44.dp))
            } else {
                IconoConForma(R.drawable.ic_otras, tamano = 44.dp)
            }
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        app?.nombre ?: stringResource(R.string.otras_apps),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        textoUso(uso.ms),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.weight(1f)) {
                        Box(
                            Modifier
                                .fillMaxWidth(relativo.coerceIn(0.02f, 1f))
                                .height(8.dp)
                                .background(color, CircleShape)
                        )
                    }
                    Text(
                        stringResource(R.string.porcentaje, (parte * 100).roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SinPermiso(alActivar: () -> Unit) {
    Tarjeta {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconoConForma(R.drawable.ic_grafica, forma = MaterialShapes.Sunny, tamano = 96.dp)
            Text(
                stringResource(R.string.estadisticas_permiso),
                style = MaterialTheme.typography.headlineSmallEmphasized,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.estadisticas_permiso_detalle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            BotonGrande(stringResource(R.string.permiso_activar), alActivar)
        }
    }
}

private fun fecha(dia: Int, formato: String): String =
    SimpleDateFormat(formato, ESPANOL).format(Dia.calendario(dia).time).replaceFirstChar { it.titlecase(ESPANOL) }

@Composable
private fun nombreDe(periodo: Periodo, hoy: Int): String = when (periodo.escala) {
    Escala.DIA -> when (periodo.inicio) {
        hoy -> stringResource(R.string.periodo_hoy, fecha(hoy, "d MMM").lowercase(ESPANOL))
        Dia.sumar(hoy, -1) -> stringResource(R.string.periodo_ayer, fecha(periodo.inicio, "d MMM").lowercase(ESPANOL))
        else -> fecha(periodo.inicio, "EEEE d MMM")
    }
    Escala.SEMANA -> "${fecha(periodo.inicio, "d MMM")} – ${fecha(periodo.fin, "d MMM")}"
    Escala.MES -> fecha(periodo.inicio, "MMMM yyyy")
}

private fun nombreHora(hora: Int) = "%d:00 – %d:00".format(hora, (hora + 1) % 24)

private fun marcaDe(escala: Escala, i: Int): String? = when (escala) {
    Escala.DIA -> if (i % 6 == 0) "$i:00" else null
    Escala.SEMANA -> "LMXJVSD"[i].toString()
    Escala.MES -> if (i % 7 == 0) "${i + 1}" else null
}
