package com.example.nodistraccionapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.bloqueo.Ajustes
import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.LimiteDiario
import com.example.nodistraccionapp.bloqueo.MedidorUso

private val ATAJOS = listOf(15, 30, 45, 60, 90, 120)
private const val LIMITE_INICIAL = 30

/** Muestra y guarda las reglas de [app]. Si aún no estaba vigilada y se le pone alguna, la añade. */
@Composable
fun ReglasDeApp(app: AppInstalada, ajustes: Ajustes, alGuardar: () -> Unit, alCerrar: () -> Unit) {
    val context = LocalContext.current
    val medidor = remember { MedidorUso(context) }
    val usos by datosEnVivo(app.paquete, cadaMs = 10_000) { if (medidor.tienePermiso()) medidor.hoy() else null }
    val vigilada = app.paquete in ajustes.appsVigiladas
    HojaApp(
        app = app,
        limite = ajustes.limiteDiario(app.paquete),
        hoy = Dia.hoy(),
        usoMs = usos?.let { it[app.paquete]?.ms ?: 0 },
        vigilaScroll = vigilada && ajustes.vigilaScroll(app.paquete),
        scrollEditable = ajustes.bloqueoDe(app.paquete) == null,
        alGuardar = { minutos, vigilaScroll ->
            ajustes.cambiarLimiteDiario(app.paquete, minutos)
            ajustes.cambiarVigilaScroll(app.paquete, vigilaScroll)
            if (minutos != null || vigilaScroll) ajustes.appsVigiladas += app.paquete
            alGuardar()
        },
        alCerrar = alCerrar,
    )
}

/** Reglas de una app: límite diario y freno de scroll. Solo guarda al pulsar "Listo". */
@Composable
private fun HojaApp(
    app: AppInstalada,
    limite: LimiteDiario,
    hoy: Int,
    usoMs: Long?,
    vigilaScroll: Boolean,
    scrollEditable: Boolean,
    alGuardar: (minutos: Int?, vigilaScroll: Boolean) -> Unit,
    alCerrar: () -> Unit,
) {
    val elegido = limite.elegido(hoy)
    var conLimite by rememberSaveable { mutableStateOf(elegido != null) }
    var minutos by rememberSaveable { mutableIntStateOf(elegido ?: LIMITE_INICIAL) }
    var scroll by rememberSaveable { mutableStateOf(vigilaScroll) }
    val nuevo = minutos.takeIf { conLimite }

    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = estadoHoja(),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(app.icono, contentDescription = null, Modifier.size(48.dp))
                Column {
                    Text(app.nombre, style = MaterialTheme.typography.headlineSmallEmphasized)
                    if (usoMs != null) {
                        Text(
                            stringResource(R.string.app_uso, textoUsado(usoMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Interruptor(
                titulo = stringResource(R.string.limite_diario),
                detalle = stringResource(R.string.limite_diario_detalle),
                activo = conLimite,
                alCambiar = { conLimite = it },
            )
            if (conLimite) {
                ControlMinutos(
                    minutos = minutos,
                    rango = Ajustes.RANGO_DIARIO,
                    atajos = ATAJOS,
                    alCambiar = { minutos = it },
                )
            }
            when {
                limite.afloja(nuevo, hoy) -> Aviso(stringResource(R.string.aviso_manana), grave = false)
                nuevo != null && nuevo != limite.vigente(hoy) && usoMs != null && usoMs >= nuevo * 60_000L ->
                    Aviso(stringResource(R.string.aviso_superado), grave = true)
            }
            HorizontalDivider()
            Interruptor(
                titulo = stringResource(R.string.frenar_scroll),
                detalle = stringResource(R.string.frenar_scroll_detalle),
                activo = scroll,
                editable = scrollEditable,
                alCambiar = { scroll = it },
            )
            BotonGrande(stringResource(R.string.listo), alPulsar = { alGuardar(nuevo, scroll) })
        }
    }
}

@Composable
private fun Interruptor(
    titulo: String,
    detalle: String,
    activo: Boolean,
    editable: Boolean = true,
    alCambiar: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(activo, enabled = editable, role = Role.Switch, onValueChange = alCambiar)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = activo, onCheckedChange = null, enabled = editable)
    }
}

@Composable
private fun Aviso(texto: String, grave: Boolean) {
    val colores = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = if (grave) colores.errorContainer else colores.primaryContainer,
    ) { Text(texto, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
}
