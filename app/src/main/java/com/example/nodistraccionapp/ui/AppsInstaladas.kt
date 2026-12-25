package com.example.nodistraccionapp.ui

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

@Immutable
data class AppInstalada(
    val paquete: String,
    val nombre: String,
    val icono: ImageBitmap,
    /** Falso en nuestra app y en Ajustes: bloquearlas dejaría el celular inservible. */
    val vigilable: Boolean,
)

private const val ICONO_PX = 128
private const val AJUSTES = "com.android.settings"

/** Pantallas de inicio: no son apps que se elija usar, así que no cuentan en ningún sitio. */
fun paquetesDeInicio(context: Context): Set<String> =
    context.packageManager
        .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
        .map { it.activityInfo.packageName }
        .toSet() - AJUSTES

/** Apps con icono en el inicio, por orden alfabético. */
fun appsInstaladas(context: Context): List<AppInstalada> {
    val pm = context.packageManager
    val excluidas = paquetesDeInicio(context)
    val noVigilables = setOf(context.packageName, AJUSTES)
    return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .filter { it.activityInfo.packageName !in excluidas }
        .distinctBy { it.activityInfo.packageName }
        .map {
            AppInstalada(
                paquete = it.activityInfo.packageName,
                nombre = it.loadLabel(pm).toString(),
                icono = it.loadIcon(pm).toBitmap(ICONO_PX, ICONO_PX).asImageBitmap(),
                vigilable = it.activityInfo.packageName !in noVigilables,
            )
        }
        .sortedBy { it.nombre.lowercase() }
}
