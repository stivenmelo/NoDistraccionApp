package com.example.nodistraccionapp.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val ESQUINA_EXTERIOR = 28.dp
private val ESQUINA_INTERIOR = 6.dp

/** Forma de un elemento dentro de un grupo: redondo por fuera y casi recto entre vecinos. */
fun formaDeGrupo(indice: Int, total: Int): Shape {
    val arriba = if (indice == 0) ESQUINA_EXTERIOR else ESQUINA_INTERIOR
    val abajo = if (indice == total - 1) ESQUINA_EXTERIOR else ESQUINA_INTERIOR
    return RoundedCornerShape(topStart = arriba, topEnd = arriba, bottomStart = abajo, bottomEnd = abajo)
}

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    forma: Shape = formaDeGrupo(0, 1),
    alPulsar: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val color = MaterialTheme.colorScheme.surfaceContainer
    if (alPulsar == null) {
        Surface(modifier.fillMaxWidth(), shape = forma, color = color) { Column(content = contenido) }
    } else {
        Surface(alPulsar, modifier.fillMaxWidth(), shape = forma, color = color) { Column(content = contenido) }
    }
}

@Composable
fun Seccion(titulo: String, accion: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp).heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            titulo,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
        accion()
    }
}

/** Icono sobre una de las formas orgánicas de Expressive. */
@Composable
fun IconoConForma(
    @DrawableRes icono: Int,
    forma: RoundedPolygon = MaterialShapes.Cookie9Sided,
    tamano: Dp = 48.dp,
    fondo: Color = MaterialTheme.colorScheme.primaryContainer,
    color: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(Modifier.size(tamano).background(fondo, forma.toShape()), contentAlignment = Alignment.Center) {
        Icon(painterResource(icono), contentDescription = null, Modifier.size(tamano / 2), tint = color)
    }
}

/** Botón principal, grande y con la forma que cambia al pulsarlo. */
@Composable
fun BotonGrande(texto: String, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    val alto = ButtonDefaults.MediumContainerHeight
    Button(
        onClick = alPulsar,
        shapes = ButtonDefaults.shapesFor(alto),
        modifier = modifier.fillMaxWidth().heightIn(min = alto),
        contentPadding = ButtonDefaults.contentPaddingFor(alto),
    ) { Text(texto, style = ButtonDefaults.textStyleFor(alto)) }
}

/** Ejecuta [accion] cada vez que la pantalla vuelve al frente, p. ej. al regresar de Ajustes. */
@Composable
fun AlVolver(accion: () -> Unit) {
    val ciclo = (LocalContext.current as LifecycleOwner).lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) accion()
        }
        ciclo.addObserver(observador)
        onDispose { ciclo.removeObserver(observador) }
    }
}

/**
 * Valor leído en segundo plano que se renueva cada [cadaMs] mientras la pantalla está al frente.
 * Al cambiar las [claves] conserva el anterior hasta tener el nuevo.
 */
@Composable
fun <T : Any> datosEnVivo(vararg claves: Any?, cadaMs: Long, leer: () -> T?): State<T?> {
    val ciclo = (LocalContext.current as LifecycleOwner).lifecycle
    return produceState<T?>(null, *claves) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = withContext(Dispatchers.IO) { leer() }
                delay(cadaMs)
            }
        }
    }
}
