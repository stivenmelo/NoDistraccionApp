package com.example.nodistraccionapp.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.example.nodistraccionapp.R

/** Explica para qué se usa el permiso antes de enviar a los ajustes del sistema. */
@Composable
fun PantallaPermiso(alActivar: () -> Unit, alPosponer: () -> Unit) {
    Scaffold(
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.permiso_ayuda),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                BotonGrande(stringResource(R.string.permiso_activar), alActivar)
                TextButton(onClick = alPosponer) { Text(stringResource(R.string.permiso_despues)) }
            }
        },
    ) { bordes ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(bordes)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            IconoConForma(R.drawable.ic_escudo, tamano = 128.dp)
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.permiso_titulo),
                style = MaterialTheme.typography.displayMediumEmphasized,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.permiso_detalle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Punto(R.drawable.ic_scroll, MaterialShapes.Clover4Leaf, R.string.permiso_mide, R.string.permiso_mide_detalle)
                Punto(R.drawable.ic_candado, MaterialShapes.Cookie6Sided, R.string.permiso_bloquea, R.string.permiso_bloquea_detalle)
                Punto(R.drawable.ic_ojo_no, MaterialShapes.Sunny, R.string.permiso_privado, R.string.permiso_privado_detalle)
            }
        }
    }
}

@Composable
private fun Punto(@DrawableRes icono: Int, forma: RoundedPolygon, titulo: Int, detalle: Int) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconoConForma(icono, forma)
        Column {
            Text(stringResource(titulo), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                stringResource(detalle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
