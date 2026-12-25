package com.example.nodistraccionapp.ui.estadisticas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.ui.textoMinutos
import com.example.nodistraccionapp.ui.textoUsado

/** Topes de la escala, en minutos: siempre con una mitad redonda. */
private val TOPES = listOf(2, 4, 10, 20, 30, 60, 120, 240, 360, 480, 720, 960, 1440)

private val ALTO = 160.dp
private val ANCHO_ESCALA = 52.dp

/**
 * Barras de una sola serie. La línea superior muestra el valor de la barra tocada o, si no hay
 * ninguna, la más alta. Cada columna entera es pulsable y legible por TalkBack.
 *
 * @param valores null donde no hay datos.
 * @param nombre nombre completo de cada barra, p. ej. "14:00 – 15:00".
 * @param marca etiqueta del eje, o null para dejar el hueco.
 */
@Composable
fun GraficaBarras(
    valores: List<Long?>,
    nombre: (Int) -> String,
    marca: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val colores = MaterialTheme.colorScheme
    val maximo = valores.maxOfOrNull { it ?: 0 } ?: 0
    val tope = TOPES.firstOrNull { it * 60_000L >= maximo } ?: TOPES.last()
    var elegida by rememberSaveable(valores.size) { mutableStateOf<Int?>(null) }
    val sinDatos = stringResource(R.string.grafica_sin_datos)
    val sinUso = stringResource(R.string.grafica_sin_uso)

    Column(modifier) {
        val destacada = elegida ?: valores.indexOf(maximo).takeIf { maximo > 0 }
        Text(
            when {
                destacada == null -> sinUso
                elegida == null -> stringResource(R.string.grafica_pico)
                else -> nombre(destacada)
            },
            style = MaterialTheme.typography.labelLarge,
            color = colores.onSurfaceVariant,
        )
        Text(
            when {
                destacada == null -> "—"
                elegida == null -> stringResource(
                    R.string.grafica_pico_valor, nombre(destacada), textoUsado(maximo)
                )
                else -> valores[destacada]?.let { textoUsado(it) } ?: sinDatos
            },
            Modifier.padding(bottom = 16.dp),
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
        Row(Modifier.height(ALTO)) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind {
                        listOf(0f, 0.5f, 1f).forEach { f ->
                            val y = size.height * f
                            drawLine(colores.outlineVariant, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                    },
                verticalAlignment = Alignment.Bottom,
            ) {
                valores.forEachIndexed { i, valor ->
                    val lectura = valor?.let { textoUsado(it) } ?: sinDatos
                    val fraccion by animateFloatAsState(
                        ((valor ?: 0) / (tope * 60_000f)).coerceIn(0f, 1f),
                        MaterialTheme.motionScheme.defaultSpatialSpec(),
                        label = "barra",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = i == elegida,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { elegida = if (elegida == i) null else i }
                            .semantics { contentDescription = "${nombre(i)}: $lectura" }
                            .padding(horizontal = 1.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        if (valor != null && valor > 0) {
                            Box(
                                Modifier
                                    .widthIn(max = 24.dp)
                                    .fillMaxWidth()
                                    .fillMaxHeight(fraccion.coerceIn(0.012f, 1f))
                                    .background(
                                        if (elegida == null || elegida == i) colores.primary
                                        else colores.primary.copy(alpha = 0.35f),
                                        RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                                    )
                            )
                        }
                    }
                }
            }
            Column(
                Modifier.width(ANCHO_ESCALA).fillMaxHeight().padding(start = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(tope, tope / 2, 0).forEach {
                    Text(
                        if (it == 0) "0" else textoMinutos(it),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.onSurfaceVariant,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, end = ANCHO_ESCALA)) {
            valores.indices.forEach { i ->
                Text(
                    marca(i).orEmpty(),
                    Modifier.weight(1f).wrapContentWidth(unbounded = true),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores.onSurfaceVariant,
                    softWrap = false,
                )
            }
        }
    }
}
