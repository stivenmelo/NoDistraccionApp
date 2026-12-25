package com.example.nodistraccionapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.bloqueo.Bloqueo
import com.example.nodistraccionapp.bloqueo.LimiteDiario
import com.example.nodistraccionapp.bloqueo.Motivo

/** Estado de una app en el inicio. [usoMs] es null si falta el permiso para medirlo. */
@Composable
fun TarjetaApp(
    app: AppInstalada,
    forma: Shape,
    bloqueo: Bloqueo?,
    limiteMin: Int?,
    cambioPendiente: Int?,
    usoMs: Long?,
    sesionScrollMs: Long?,
    limiteScrollMs: Long,
    alPulsar: () -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val cumplido = bloqueo?.motivo == Motivo.DIARIO ||
        (limiteMin != null && usoMs != null && usoMs >= limiteMin * 60_000L)
    Tarjeta(forma = forma, alPulsar = alPulsar) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(app.icono, contentDescription = null, Modifier.size(44.dp))
            Column(Modifier.weight(1f)) {
                Text(app.nombre, style = MaterialTheme.typography.titleMediumEmphasized)
                when {
                    cumplido -> Detalle(stringResource(R.string.app_cumplida), color = colores.error)
                    bloqueo != null -> Detalle(
                        stringResource(R.string.app_bloqueada, textoRestante(bloqueo.restanteMs)), color = colores.error
                    )
                    limiteMin != null && usoMs != null -> {
                        Detalle(stringResource(R.string.app_uso_limite, textoUsado(usoMs), textoMinutos(limiteMin)))
                        Barra(usoMs.toFloat() / (limiteMin * 60_000L))
                    }
                    limiteMin != null -> Detalle(stringResource(R.string.app_limite, textoMinutos(limiteMin)))
                    usoMs != null -> Detalle(stringResource(R.string.app_uso, textoUsado(usoMs)))
                    else -> Detalle(stringResource(R.string.app_sin_limite))
                }
                if (bloqueo == null && !cumplido && sesionScrollMs != null) {
                    Detalle(
                        stringResource(
                            R.string.app_sesion, textoRestante(sesionScrollMs), textoRestante(limiteScrollMs)
                        ),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Barra(sesionScrollMs.toFloat() / limiteScrollMs)
                }
                if (cambioPendiente != null) {
                    Detalle(
                        if (cambioPendiente == LimiteDiario.SIN_LIMITE) stringResource(R.string.app_manana_sin_limite)
                        else stringResource(R.string.app_manana, textoMinutos(cambioPendiente)),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            val bloqueada = cumplido || bloqueo != null
            Icon(
                painterResource(if (bloqueada) R.drawable.ic_candado else R.drawable.ic_flecha),
                contentDescription = null,
                Modifier.size(if (bloqueada) 24.dp else 20.dp),
                tint = if (bloqueada) colores.error else colores.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Detalle(
    texto: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) = Text(texto, modifier, style = MaterialTheme.typography.bodyMedium, color = color)

@Composable
private fun Barra(fraccion: Float) = LinearWavyProgressIndicator(
    progress = { fraccion.coerceIn(0f, 1f) },
    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
)
