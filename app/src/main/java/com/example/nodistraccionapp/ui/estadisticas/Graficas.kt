package com.example.nodistraccionapp.ui.estadisticas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.ui.textoMinutos
import com.example.nodistraccionapp.ui.textoUso
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Topes de la escala, en minutos: siempre con una mitad redonda. */
private val TOPES = listOf(2, 4, 10, 20, 30, 60, 120, 240, 360, 480, 720, 960, 1440)

private val ALTO = 160.dp
private val ANCHO_ESCALA = 52.dp
private val ANCHO_BARRA = 24.dp
private val SEPARACION = 1.5.dp
private val DIAMETRO = 240.dp
private val GROSOR = 12.dp

/** El anillo es fino: se acepta el toque también hacia dentro. */
private val MARGEN_TOQUE = 30.dp
private const val APAGADO = 0.22f

/**
 * Uso repartido por apps, en barras apiladas o en anillo. Tocar una barra muestra su desglose en la
 * leyenda; tocar una app (en la leyenda o en el anillo) la resalta.
 *
 * @param valores uso de cada app en cada barra; null donde no hay datos.
 * @param series apps con color y, si hace falta, "Otras" al final.
 * @param nombre nombre completo de cada barra, p. ej. "14:00 – 15:00".
 * @param marca etiqueta del eje, o null para dejar el hueco.
 */
@Composable
fun GraficaApps(
    valores: List<Map<String, Long>?>,
    series: List<Serie>,
    nombre: (Int) -> String,
    marca: (Int) -> String?,
    conAnillo: Boolean,
    modifier: Modifier = Modifier,
) {
    var enAnillo by rememberSaveable { mutableStateOf(false) }
    var barra by rememberSaveable(valores.size) { mutableStateOf<Int?>(null) }
    var resaltada by rememberSaveable { mutableStateOf<String?>(null) }
    val partes = remember(valores, series) { valores.map { uso -> uso?.let { repartir(it, series) } } }
    val totales = remember(partes) { series.indices.map { s -> partes.sumOf { it?.get(s) ?: 0L } } }
    val total = totales.sum()
    val anillo = conAnillo && enAnillo
    val elegida = series.indexOfFirst { it.clave == resaltada }.takeIf { it >= 0 }
    val alElegir = { s: Int -> resaltada = if (s == elegida) null else series[s].clave }

    Column(modifier) {
        Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (anillo) CabeceraAnillo(series, totales, total)
                else CabeceraBarras(partes, series, totales, barra, elegida, nombre)
            }
            if (conAnillo) SelectorVista(anillo) { enAnillo = it }
        }
        if (anillo) {
            Anillo(series, totales, total, elegida, alElegir, Modifier.align(Alignment.CenterHorizontally))
        } else {
            Barras(partes, series, barra, elegida, nombre, marca) { barra = if (barra == it) null else it }
        }
        if (total > 0) {
            val desglose = if (anillo || barra == null) totales else partes[barra!!]
            Leyenda(series, desglose, elegida, alElegir)
        }
    }
}

private val Serie.clave get() = paquete.orEmpty()

/** Uso de cada serie, en su orden; lo que no tiene color propio se suma en "Otras". */
private fun repartir(uso: Map<String, Long>, series: List<Serie>): List<Long> {
    val propias = series.mapNotNull { it.paquete }
    return series.map { s ->
        if (s.paquete != null) uso[s.paquete] ?: 0 else uso.filterKeys { it !in propias }.values.sum()
    }
}

private fun porcentaje(ms: Long, total: Long) = if (total > 0) (ms * 100f / total).roundToInt() else 0

@Composable
private fun Cabecera(etiqueta: String, valor: String) = Column {
    Text(
        etiqueta,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(valor, style = MaterialTheme.typography.titleMediumEmphasized)
}

@Composable
private fun CabeceraAnillo(series: List<Serie>, totales: List<Long>, total: Long) {
    // "Otras" no es una app: no puede ser la más usada.
    val mayor = series.indices.filter { series[it].paquete != null }.maxByOrNull { totales[it] }
    if (mayor == null || total == 0L) return Cabecera(stringResource(R.string.grafica_sin_uso), "—")
    Cabecera(
        stringResource(R.string.mas_usada),
        stringResource(R.string.grafica_parte, series[mayor].nombre, porcentaje(totales[mayor], total)),
    )
}

@Composable
private fun CabeceraBarras(
    partes: List<List<Long>?>,
    series: List<Serie>,
    totales: List<Long>,
    barra: Int?,
    elegida: Int?,
    nombre: (Int) -> String,
) {
    val sumas = partes.map { it?.sum() ?: 0 }
    val maximo = sumas.maxOrNull() ?: 0
    when {
        barra != null -> Cabecera(
            nombre(barra),
            partes[barra]?.let { textoUso(it.sum()) } ?: stringResource(R.string.grafica_sin_datos),
        )
        elegida != null -> Cabecera(series[elegida].nombre, textoUso(totales[elegida]))
        maximo == 0L -> Cabecera(stringResource(R.string.grafica_sin_uso), "—")
        else -> Cabecera(
            stringResource(R.string.grafica_pico),
            stringResource(R.string.grafica_pico_valor, nombre(sumas.indexOf(maximo)), textoUso(maximo)),
        )
    }
}

@Composable
private fun SelectorVista(anillo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        listOf(false, true).forEach { opcion ->
            ToggleButton(
                checked = anillo == opcion,
                onCheckedChange = { alCambiar(opcion) },
                modifier = Modifier.semantics { role = Role.RadioButton },
                shapes = if (opcion) ButtonGroupDefaults.connectedTrailingButtonShapes()
                else ButtonGroupDefaults.connectedLeadingButtonShapes(),
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            ) {
                Icon(
                    painterResource(if (opcion) R.drawable.ic_anillo else R.drawable.ic_grafica),
                    stringResource(if (opcion) R.string.vista_anillo else R.string.vista_barras),
                    Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun Barras(
    partes: List<List<Long>?>,
    series: List<Serie>,
    barra: Int?,
    elegida: Int?,
    nombre: (Int) -> String,
    marca: (Int) -> String?,
    alPulsar: (Int) -> Unit,
) {
    val colores = MaterialTheme.colorScheme
    val maximo = partes.maxOfOrNull { it?.sum() ?: 0 } ?: 0
    val tope = TOPES.firstOrNull { it * 60_000L >= maximo } ?: TOPES.last()
    val sinDatos = stringResource(R.string.grafica_sin_datos)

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
        ) {
            partes.forEachIndexed { i, uso ->
                val lectura = uso?.let { textoUso(it.sum()) } ?: sinDatos
                val fraccion by animateFloatAsState(
                    ((uso?.sum() ?: 0) / (tope * 60_000f)).coerceIn(0f, 1f),
                    MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "barra",
                )
                Spacer(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = i == barra,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { alPulsar(i) }
                        .semantics { contentDescription = "${nombre(i)}: $lectura" }
                        .drawBehind {
                            if (uso != null && uso.sum() > 0) {
                                apilar(uso, series, fraccion, elegida, apagada = barra != null && barra != i)
                            }
                        }
                )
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
        partes.indices.forEach { i ->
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

/** Dibuja una barra apilada: la app más usada del período, abajo. */
private fun DrawScope.apilar(uso: List<Long>, series: List<Serie>, fraccion: Float, elegida: Int?, apagada: Boolean) {
    val ancho = minOf(ANCHO_BARRA.toPx(), size.width - 2.dp.toPx())
    val alto = (size.height * fraccion).coerceIn(2.dp.toPx(), size.height)
    val izquierda = (size.width - ancho) / 2
    val radio = CornerRadius(4.dp.toPx())
    val contorno = Path().apply {
        addRoundRect(
            RoundRect(
                Rect(izquierda, size.height - alto, izquierda + ancho, size.height),
                topLeft = radio,
                topRight = radio,
            )
        )
    }
    val total = uso.sum().toFloat()
    clipPath(contorno) {
        var base = size.height
        uso.forEachIndexed { s, ms ->
            val tramo = alto * ms / total
            if (tramo <= 0f) return@forEachIndexed
            // El hueco se quita solo si el tramo lo soporta; los mínimos se ven enteros.
            val hueco = SEPARACION.toPx().takeIf { tramo > it * 2 && base - tramo > size.height - alto + 1 } ?: 0f
            drawRect(
                series[s].color,
                topLeft = Offset(izquierda, base - tramo + hueco),
                size = Size(ancho, tramo - hueco),
                alpha = if (apagada || (elegida != null && elegida != s)) APAGADO else 1f,
            )
            base -= tramo
        }
    }
}

@Composable
private fun Anillo(
    series: List<Serie>,
    totales: List<Long>,
    total: Long,
    elegida: Int?,
    alElegir: (Int) -> Unit,
    modifier: Modifier,
) {
    val pista = MaterialTheme.colorScheme.surfaceContainerHighest
    val descripcion = stringResource(R.string.vista_anillo)
    val elegir by rememberUpdatedState(alElegir)
    Box(
        modifier
            .size(DIAMETRO)
            .semantics { contentDescription = descripcion }
            .pointerInput(totales) {
                detectTapGestures { toque -> parteEn(toque, totales, total)?.let { elegir(it) } }
            }
            .drawBehind {
                val grosor = GROSOR.toPx()
                val radio = (size.minDimension - grosor) / 2
                val esquina = Offset(center.x - radio, center.y - radio)
                val medida = Size(radio * 2, radio * 2)
                if (total == 0L) {
                    drawCircle(pista, radio, style = Stroke(grosor))
                    return@drawBehind
                }
                val hueco = Math.toDegrees((SEPARACION.toPx() * 2 / radio).toDouble()).toFloat()
                    .takeIf { totales.count { it > 0 } > 1 } ?: 0f
                var inicio = -90f
                totales.forEachIndexed { s, ms ->
                    val giro = 360f * ms / total
                    if (giro > 0f) {
                        drawArc(
                            series[s].color,
                            startAngle = inicio + hueco / 2,
                            sweepAngle = (giro - hueco).coerceAtLeast(minOf(giro, 0.5f)),
                            useCenter = false,
                            topLeft = esquina,
                            size = medida,
                            alpha = if (elegida != null && elegida != s) APAGADO else 1f,
                            style = Stroke(grosor),
                        )
                    }
                    inicio += giro
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(GROSOR + 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                elegida?.let { series[it].nombre } ?: stringResource(R.string.total),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                textoUso(elegida?.let { totales[it] } ?: total),
                style = MaterialTheme.typography.headlineLargeEmphasized,
                textAlign = TextAlign.Center,
            )
            if (elegida != null) {
                Text(
                    stringResource(R.string.porcentaje, porcentaje(totales[elegida], total)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

/** Parte del anillo bajo el dedo, con algo de margen, o null si se tocó el centro o fuera. */
private fun PointerInputScope.parteEn(
    toque: Offset,
    totales: List<Long>,
    total: Long,
): Int? {
    val desde = toque - size.center.toOffset()
    val distancia = hypot(desde.x, desde.y)
    val exterior = size.width / 2f
    if (total == 0L || distancia > exterior || distancia < exterior - (GROSOR + MARGEN_TOQUE).toPx()) return null
    val angulo = (Math.toDegrees(atan2(desde.y, desde.x).toDouble()) + 450) % 360
    var hasta = 0.0
    totales.forEachIndexed { s, ms ->
        hasta += 360.0 * ms / total
        if (angulo < hasta) return s
    }
    return totales.indexOfLast { it > 0 }
}

/** Color, nombre y tiempo de cada app, en dos columnas. */
@Composable
private fun Leyenda(series: List<Serie>, usos: List<Long>?, elegida: Int?, alElegir: (Int) -> Unit) {
    Column(Modifier.padding(top = 16.dp)) {
        series.indices.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { s ->
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (s == elegida) MaterialTheme.colorScheme.surfaceContainerHighest
                                else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .selectable(selected = s == elegida) { alElegir(s) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Spacer(Modifier.size(12.dp).background(series[s].color, CircleShape))
                        Column {
                            Text(
                                series[s].nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                usos?.let { textoUso(it[s]) } ?: "—",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (fila.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
