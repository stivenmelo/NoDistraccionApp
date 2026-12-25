package com.example.nodistraccionapp.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.bloqueo.Ajustes
import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.ui.estadisticas.PantallaEstadisticas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Pestana(@param:StringRes val nombre: Int, @param:DrawableRes val icono: Int) {
    INICIO(R.string.pestana_inicio, R.drawable.ic_inicio),
    ESTADISTICAS(R.string.pestana_estadisticas, R.drawable.ic_grafica),
}

/** Última lista cargada: evita el parpadeo al recrear la pantalla mientras se vuelve a leer. */
private var ultimasApps: List<AppInstalada>? = null

/** Decide qué se ve: petición de permiso, selector de apps o las pestañas. */
@Composable
fun PantallaPrincipal() {
    val context = LocalContext.current
    val ajustes = remember { Ajustes(context) }
    val apps by produceState(ultimasApps) {
        value = withContext(Dispatchers.IO) { appsInstaladas(context) }.also { ultimasApps = it }
    }
    var vigiladas by remember { mutableStateOf(ajustes.appsVigiladas) }
    var servicioActivo by remember { mutableStateOf(servicioActivo(context)) }
    var pedirPermiso by remember { mutableStateOf(!servicioActivo) }
    var eligiendoApps by rememberSaveable { mutableStateOf(false) }
    var pestana by rememberSaveable { mutableStateOf(Pestana.INICIO) }
    AlVolver {
        servicioActivo = servicioActivo(context)
        pedirPermiso = !servicioActivo
    }

    when {
        pedirPermiso -> {
            BackHandler { pedirPermiso = false }
            PantallaPermiso(
                alActivar = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                alPosponer = { pedirPermiso = false },
            )
        }
        eligiendoApps -> {
            BackHandler { eligiendoApps = false }
            SelectorApps(
                apps = apps?.filter { it.vigilable },
                vigiladas = vigiladas,
                motivoFija = {
                    when {
                        ajustes.limiteDiario(it).vigente(Dia.hoy()) != null -> R.string.fija_limite
                        ajustes.bloqueoDe(it) != null -> R.string.fija_pausa
                        else -> null
                    }
                },
                alCambiar = { paquete, elegida ->
                    vigiladas = if (elegida) vigiladas + paquete else vigiladas - paquete
                    ajustes.appsVigiladas = vigiladas
                },
                alVolver = { eligiendoApps = false },
            )
        }
        else -> {
            BackHandler(enabled = pestana != Pestana.INICIO) { pestana = Pestana.INICIO }
            val estados = rememberSaveableStateHolder()
            Scaffold(
                bottomBar = {
                    ShortNavigationBar {
                        Pestana.entries.forEach {
                            ShortNavigationBarItem(
                                selected = it == pestana,
                                onClick = { pestana = it },
                                icon = { Icon(painterResource(it.icono), contentDescription = null) },
                                label = { Text(stringResource(it.nombre)) },
                            )
                        }
                    }
                },
            ) { bordes ->
                estados.SaveableStateProvider(pestana) {
                    when (pestana) {
                        Pestana.INICIO -> Inicio(
                            bordes = bordes,
                            ajustes = ajustes,
                            servicioActivo = servicioActivo,
                            appsVigiladas = apps.orEmpty().filter { it.paquete in vigiladas },
                            hayApps = vigiladas.isNotEmpty(),
                            alPedirPermiso = { pedirPermiso = true },
                            alElegirApps = { eligiendoApps = true },
                        )
                        Pestana.ESTADISTICAS -> PantallaEstadisticas(
                            bordes = bordes,
                            ajustes = ajustes,
                            apps = apps,
                            vigiladas = vigiladas,
                            alCambiarReglas = { vigiladas = ajustes.appsVigiladas },
                        )
                    }
                }
            }
        }
    }
}

private fun servicioActivo(context: Context): Boolean =
    context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
