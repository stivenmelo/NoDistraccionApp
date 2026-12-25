package com.example.nodistraccionapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.nodistraccionapp.R

/** Lista con buscador. Las ya elegidas al entrar salen primero y no saltan de sitio al tocarlas. */
@Composable
fun SelectorApps(
    apps: List<AppInstalada>?,
    vigiladas: Set<String>,
    motivoFija: (String) -> Int?,
    alCambiar: (String, Boolean) -> Unit,
    alVolver: () -> Unit,
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    val elegidasAlEntrar = remember { vigiladas }
    val visibles = remember(apps, busqueda) {
        apps.orEmpty()
            .filter { it.nombre.contains(busqueda.trim(), ignoreCase = true) }
            .sortedByDescending { it.paquete in elegidasAlEntrar }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.selector_titulo)) },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(painterResource(R.drawable.ic_atras), stringResource(R.string.volver))
                    }
                },
            )
        },
    ) { bordes ->
        Column(Modifier.fillMaxSize().padding(top = bordes.calculateTopPadding()).imePadding()) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.buscar)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_buscar), contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            when {
                apps == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
                visibles.isEmpty() -> Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                    Text(
                        stringResource(R.string.sin_resultados),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = bordes.calculateBottomPadding() + 16.dp),
                ) {
                    items(visibles, key = { it.paquete }) { app ->
                        val elegida = app.paquete in vigiladas
                        // Quitar una app en pausa o con límite diario sería una forma de saltárselo.
                        val motivo = if (elegida) motivoFija(app.paquete) else null
                        val editable = motivo == null
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .toggleable(elegida, enabled = editable, role = Role.Switch) {
                                    alCambiar(app.paquete, it)
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Image(app.icono, contentDescription = null, Modifier.size(44.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.nombre, style = MaterialTheme.typography.bodyLarge)
                                motivo?.let {
                                    Text(
                                        stringResource(it),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(checked = elegida, onCheckedChange = null, enabled = editable)
                        }
                    }
                }
            }
        }
    }
}
