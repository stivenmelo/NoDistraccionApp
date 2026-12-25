package com.example.nodistraccionapp.estadisticas

/**
 * Reparte [total] colores entre las apps visibles sin repetir ninguno. Cada app conserva su color
 * de [guardados] salvo que ya lo lleve otra más usada; las nuevas prefieren uno sin dueño.
 *
 * @param apps de más a menos usada, no más de [total].
 */
fun asignarColores(apps: List<String>, guardados: Map<String, Int>, total: Int): Map<String, Int> {
    val asignados = LinkedHashMap<String, Int>()
    for (app in apps) {
        guardados[app]?.takeIf { it in 0 until total && it !in asignados.values }?.let { asignados[app] = it }
    }
    for (app in apps - asignados.keys) {
        val libres = (0 until total) - asignados.values.toSet()
        asignados[app] = libres.firstOrNull { it !in guardados.values } ?: libres.first()
    }
    return asignados
}
