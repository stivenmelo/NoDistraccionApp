package com.example.nodistraccionapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R

/** Hoja inferior con atajos y ajuste fino. Solo guarda al pulsar "Listo". */
@Composable
fun SelectorTiempo(
    titulo: String,
    detalle: String,
    inicial: Int,
    rango: IntRange,
    atajos: List<Int>,
    alGuardar: (Int) -> Unit,
    alCerrar: () -> Unit,
) {
    var minutos by rememberSaveable { mutableIntStateOf(inicial) }
    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = estadoHoja(),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(titulo, style = MaterialTheme.typography.headlineSmallEmphasized)
                Text(
                    detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            ControlMinutos(minutos, rango, atajos, alCambiar = { minutos = it })
            BotonGrande(stringResource(R.string.listo), alPulsar = { alGuardar(minutos) })
        }
    }
}

/** Botones − y + con atajos. A partir de 5 minutos avanza de 5 en 5 si [rango] es amplio. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlMinutos(minutos: Int, rango: IntRange, atajos: List<Int>, alCambiar: (Int) -> Unit) {
    val amplio = rango.last > 180
    fun mover(direccion: Int) {
        val paso = if (amplio && (minutos > 5 || (minutos == 5 && direccion > 0))) 5 else 1
        alCambiar((minutos + paso * direccion).coerceIn(rango))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = { mover(-1) },
                shapes = IconButtonDefaults.shapes(),
                enabled = minutos > rango.first,
                modifier = Modifier.size(56.dp),
            ) { Icon(painterResource(R.drawable.ic_menos), stringResource(R.string.menos)) }
            Text(
                textoMinutos(minutos),
                Modifier.weight(1f),
                style = MaterialTheme.typography.displayMediumEmphasized,
                textAlign = TextAlign.Center,
            )
            FilledTonalIconButton(
                onClick = { mover(1) },
                shapes = IconButtonDefaults.shapes(),
                enabled = minutos < rango.last,
                modifier = Modifier.size(56.dp),
            ) { Icon(painterResource(R.drawable.ic_mas), stringResource(R.string.mas)) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            atajos.forEach { atajo ->
                FilterChip(
                    selected = minutos == atajo,
                    onClick = { alCambiar(atajo) },
                    label = { Text(textoMinutos(atajo)) },
                )
            }
        }
    }
}

/** Hoja que se abre entera, sin parada intermedia. */
@Composable
fun estadoHoja(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
)
