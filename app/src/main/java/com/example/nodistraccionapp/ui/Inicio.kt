package com.example.nodistraccionapp.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.bloqueo.Ajustes
import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.Diagnostico
import com.example.nodistraccionapp.bloqueo.MedidorUso
import com.example.nodistraccionapp.bloqueo.ScrollTracker
import kotlinx.coroutines.delay

private enum class Regla { SCROLL, BLOQUEO }

private val ENTRE_GRUPO = 3.dp

/** Estado de la protección, reglas generales y apps vigiladas. */
@Composable
fun Inicio(
    bordes: PaddingValues,
    ajustes: Ajustes,
    servicioActivo: Boolean,
    appsVigiladas: List<AppInstalada>,
    hayApps: Boolean,
    alPedirPermiso: () -> Unit,
    alElegirApps: () -> Unit,
) {
    val context = LocalContext.current
    val lecturas by Diagnostico.lecturas.collectAsState()
    val ahora = relojVisible()
    val hoy = Dia.hoy()
    var limite by remember { mutableIntStateOf(ajustes.limiteScrollMin) }
    var duracion by remember { mutableIntStateOf(ajustes.duracionBloqueoMin) }
    var editando by rememberSaveable { mutableStateOf<Regla?>(null) }
    var abierta by rememberSaveable { mutableStateOf<String?>(null) }
    var cambios by remember { mutableIntStateOf(0) }
    var avisoVisto by remember { mutableStateOf(ajustes.avisoFabricanteVisto) }

    val medidor = remember { MedidorUso(context) }
    var permisoUso by remember { mutableStateOf(medidor.tienePermiso()) }
    AlVolver { permisoUso = medidor.tienePermiso() }
    val usos by datosEnVivo(permisoUso, cadaMs = 10_000) { if (permisoUso) medidor.hoy() else null }
    val faltaPermisoUso = !permisoUso && remember(cambios, appsVigiladas, hoy) {
        appsVigiladas.any { ajustes.limiteDiario(it.paquete).vigente(hoy) != null }
    }
    val lista = rememberLazyListState()
    // Al poner un límite sin el permiso que lo mide, sube hasta el aviso para que se vea.
    LaunchedEffect(cambios) { if (cambios > 0 && faltaPermisoUso) lista.animateScrollToItem(0) }
    val esXiaomi = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(top = bordes.calculateTopPadding()),
        state = lista,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = bordes.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(ENTRE_GRUPO),
    ) {
        item { TituloPantalla(stringResource(R.string.inicio_titulo)) }
        item {
            when {
                !servicioActivo -> TarjetaEstado(
                    titulo = stringResource(R.string.estado_apagado),
                    detalle = stringResource(R.string.estado_apagado_detalle),
                    alerta = true,
                    accion = stringResource(R.string.permiso_activar),
                    alPulsar = alPedirPermiso,
                )
                faltaPermisoUso -> TarjetaEstado(
                    titulo = stringResource(R.string.estado_sin_uso),
                    detalle = stringResource(R.string.estado_sin_uso_detalle),
                    alerta = true,
                    accion = stringResource(R.string.permiso_activar),
                    alPulsar = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                )
                !hayApps -> TarjetaEstado(
                    titulo = stringResource(R.string.estado_sin_apps),
                    detalle = stringResource(R.string.estado_sin_apps_detalle),
                    accion = stringResource(R.string.elegir_apps),
                    alPulsar = alElegirApps,
                )
                else -> TarjetaEstado(
                    titulo = stringResource(R.string.estado_activo),
                    detalle = stringResource(R.string.estado_activo_detalle, textoMinutos(limite)),
                )
            }
        }
        if (servicioActivo && esXiaomi && !avisoVisto) {
            item {
                TarjetaXiaomi(
                    alAbrir = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                        )
                    },
                    alTerminar = {
                        ajustes.avisoFabricanteVisto = true
                        avisoVisto = true
                    },
                )
            }
        }
        item { Seccion(stringResource(R.string.reglas_titulo)) }
        item {
            FilaRegla(
                indice = 0,
                icono = R.drawable.ic_scroll,
                forma = MaterialShapes.Clover4Leaf,
                titulo = stringResource(R.string.regla_scroll),
                detalle = stringResource(R.string.regla_scroll_detalle),
                valor = textoMinutos(limite),
                alPulsar = { editando = Regla.SCROLL },
            )
        }
        item {
            FilaRegla(
                indice = 1,
                icono = R.drawable.ic_candado,
                forma = MaterialShapes.Cookie6Sided,
                titulo = stringResource(R.string.regla_bloqueo),
                detalle = stringResource(R.string.regla_bloqueo_detalle),
                valor = textoMinutos(duracion),
                alPulsar = { editando = Regla.BLOQUEO },
            )
        }
        if (hayApps) {
            item {
                Seccion(stringResource(R.string.apps_titulo)) {
                    TextButton(onClick = alElegirApps, shapes = ButtonDefaults.shapes()) {
                        Text(stringResource(R.string.editar))
                    }
                }
            }
            itemsIndexed(appsVigiladas, key = { _, app -> app.paquete }) { indice, app ->
                val limiteApp = ajustes.limiteDiario(app.paquete)
                TarjetaApp(
                    app = app,
                    forma = formaDeGrupo(indice, appsVigiladas.size),
                    bloqueo = remember(ahora, cambios) { ajustes.bloqueoDe(app.paquete) },
                    limiteMin = limiteApp.vigente(hoy),
                    cambioPendiente = limiteApp.cambioPendiente(hoy),
                    usoMs = usos?.let { it[app.paquete]?.ms ?: 0 },
                    sesionScrollMs = lecturas[app.paquete]?.takeIf {
                        ajustes.vigilaScroll(app.paquete) && it.sesionMs >= 1000 &&
                            ahora - it.momento <= ScrollTracker.PAUSA_MAXIMA_MS
                    }?.sesionMs,
                    limiteScrollMs = limite * 60_000L,
                    alPulsar = { abierta = app.paquete },
                )
            }
        }
    }

    appsVigiladas.find { it.paquete == abierta }?.let { app ->
        ReglasDeApp(
            app = app,
            ajustes = ajustes,
            alGuardar = {
                cambios++
                abierta = null
            },
            alCerrar = { abierta = null },
        )
    }

    when (editando) {
        Regla.SCROLL -> SelectorTiempo(
            titulo = stringResource(R.string.regla_scroll),
            detalle = stringResource(R.string.regla_scroll_detalle),
            inicial = limite,
            rango = Ajustes.RANGO_LIMITE,
            atajos = listOf(1, 3, 5, 10, 15, 30),
            alGuardar = {
                ajustes.limiteScrollMin = it
                limite = it
                editando = null
            },
            alCerrar = { editando = null },
        )
        Regla.BLOQUEO -> SelectorTiempo(
            titulo = stringResource(R.string.regla_bloqueo),
            detalle = stringResource(R.string.regla_bloqueo_ayuda),
            inicial = duracion,
            rango = Ajustes.RANGO_BLOQUEO,
            atajos = listOf(1, 5, 15, 30, 60, 120),
            alGuardar = {
                ajustes.duracionBloqueoMin = it
                duracion = it
                editando = null
            },
            alCerrar = { editando = null },
        )
        null -> Unit
    }
}

@Composable
fun TituloPantalla(texto: String) = Text(
    texto,
    Modifier.semantics { heading() }.padding(start = 4.dp, bottom = 16.dp),
    style = MaterialTheme.typography.displaySmallEmphasized,
)

@Composable
private fun TarjetaEstado(
    titulo: String,
    detalle: String,
    alerta: Boolean = false,
    accion: String? = null,
    alPulsar: () -> Unit = {},
) {
    val colores = MaterialTheme.colorScheme
    val fondo = if (alerta) colores.errorContainer else colores.primaryContainer
    val texto = if (alerta) colores.onErrorContainer else colores.onPrimaryContainer
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = fondo,
        contentColor = texto,
    ) {
        Column(Modifier.padding(24.dp)) {
            IconoConForma(
                R.drawable.ic_escudo,
                forma = if (alerta) MaterialShapes.SoftBurst else MaterialShapes.Cookie9Sided,
                tamano = 72.dp,
                fondo = texto,
                color = fondo,
            )
            Text(titulo, Modifier.padding(top = 20.dp), style = MaterialTheme.typography.headlineMediumEmphasized)
            Text(detalle, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
            if (accion != null) {
                Button(
                    onClick = alPulsar,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.padding(top = 20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = texto, contentColor = fondo),
                ) { Text(accion) }
            }
        }
    }
}

@Composable
private fun TarjetaXiaomi(alAbrir: () -> Unit, alTerminar: () -> Unit) {
    Tarjeta(Modifier.padding(top = 12.dp)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)) {
            Text(stringResource(R.string.xiaomi_titulo), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                stringResource(R.string.xiaomi_detalle),
                Modifier.padding(top = 4.dp, bottom = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = alAbrir, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.xiaomi_boton))
                }
                TextButton(onClick = alTerminar, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.xiaomi_listo))
                }
            }
        }
    }
}

@Composable
private fun FilaRegla(
    indice: Int,
    @DrawableRes icono: Int,
    forma: RoundedPolygon,
    titulo: String,
    detalle: String,
    valor: String,
    alPulsar: () -> Unit,
) {
    Tarjeta(forma = formaDeGrupo(indice, Regla.entries.size), alPulsar = alPulsar) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            IconoConForma(
                icono,
                forma,
                fondo = MaterialTheme.colorScheme.tertiaryContainer,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(
                    detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                valor,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                painterResource(R.drawable.ic_flecha),
                contentDescription = null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Reloj monótono que avanza cada segundo solo mientras la pantalla está al frente. */
@Composable
private fun relojVisible(): Long {
    val ciclo = (LocalContext.current as LifecycleOwner).lifecycle
    var ahora by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                ahora = SystemClock.elapsedRealtime()
                delay(1000)
            }
        }
    }
    return ahora
}
