package com.example.nodistraccionapp.ui.estadisticas

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import com.example.nodistraccionapp.estadisticas.asignarColores

/** Apps con color propio; con más, los colores dejan de distinguirse. El resto va a "Otras". */
const val APPS_CON_COLOR = 6

// Tonos ordenados para que los vecinos se distingan también con daltonismo.
private val CLAROS = listOf(
    0xFF257DE0, 0xFFF47230, 0xFF00B894, 0xFFF2A600, 0xFFEE7FAC, 0xFF008A17, 0xFF6A4CE2, 0xFFEC4647,
).map { Color(it) }
private val OSCUROS = listOf(
    0xFF338CED, 0xFFE76624, 0xFF00A888, 0xFFD28E05, 0xFFE24D8B, 0xFF0AAC23, 0xFF9887EF, 0xFFEB6263,
).map { Color(it) }

fun colorOtras(oscuro: Boolean) = if (oscuro) Color(0xFF6E7F76) else Color(0xFFA3B2AA)

/** Una app en las gráficas, o "Otras" si [paquete] es null. */
@Immutable
data class Serie(val paquete: String?, val nombre: String, val color: Color)

/** Recuerda el color de cada app para que sea el mismo en cualquier fecha y filtro. */
class ColoresApps(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("colores_apps", Context.MODE_PRIVATE)

    /** @param apps de más a menos usada, hasta [APPS_CON_COLOR]. */
    fun de(apps: List<String>, oscuro: Boolean): Map<String, Color> {
        val guardados = prefs.all.mapNotNull { (app, color) -> (color as? Int)?.let { app to it } }.toMap()
        val asignados = asignarColores(apps, guardados, CLAROS.size)
        val nuevos = asignados - guardados.keys
        if (nuevos.isNotEmpty()) prefs.edit { nuevos.forEach { (app, color) -> putInt(app, color) } }
        return asignados.mapValues { (if (oscuro) OSCUROS else CLAROS)[it.value] }
    }
}
