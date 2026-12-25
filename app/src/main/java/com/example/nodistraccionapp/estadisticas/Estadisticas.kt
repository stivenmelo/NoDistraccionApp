package com.example.nodistraccionapp.estadisticas

import com.example.nodistraccionapp.bloqueo.Dia
import com.example.nodistraccionapp.bloqueo.Tramo
import java.util.Calendar

/** Tiempo de uso de una app durante una hora concreta de un día. */
data class FilaUso(val dia: Int, val hora: Int, val paquete: String, val ms: Long)

private const val HORA_MS = 3_600_000L

/** Reparte los ratos de uso entre las horas y los días que atraviesan. */
fun repartirPorHora(tramos: List<Tramo>): List<FilaUso> {
    val sumas = LinkedHashMap<Triple<Int, Int, String>, Long>()
    val reloj = Calendar.getInstance()
    for (tramo in tramos) {
        var desde = tramo.desde
        while (desde < tramo.hasta) {
            reloj.timeInMillis = desde
            val dentroDeLaHora = reloj.get(Calendar.MINUTE) * 60_000L +
                reloj.get(Calendar.SECOND) * 1000L + reloj.get(Calendar.MILLISECOND)
            val hasta = minOf(desde - dentroDeLaHora + HORA_MS, tramo.hasta)
            val clave = Triple(Dia.clave(reloj), reloj.get(Calendar.HOUR_OF_DAY), tramo.paquete)
            sumas[clave] = (sumas[clave] ?: 0) + (hasta - desde)
            desde = hasta
        }
    }
    return sumas.map { (clave, ms) -> FilaUso(clave.first, clave.second, clave.third, ms) }
}

data class UsoApp(val paquete: String, val ms: Long)

data class Estadisticas(
    val totalMs: Long,
    /** Media de los días terminados con datos; hoy solo cuenta si es el único. */
    val promedioMs: Long,
    /** Diferencia con el período anterior, comparando cosas equivalentes. Null si no hay con qué comparar. */
    val cambioMs: Long?,
    /** Uso de cada app por hora (día) o por día (semana y mes). Null donde no hay datos. */
    val barras: List<Map<String, Long>?>,
    /** Media de cada app en cada hora del día, en los días con datos. */
    val porHora: List<Map<String, Long>>,
    /** De más a menos usada. */
    val apps: List<UsoApp>,
)

/**
 * @param filas uso del período y también del anterior.
 * @param diasConDatos días registrados, aunque su uso sea cero.
 * @param ahora minuto actual del día, para comparar hoy con ayer a la misma hora.
 */
fun calcularEstadisticas(
    periodo: Periodo,
    filas: List<FilaUso>,
    diasConDatos: Set<Int>,
    hoy: Int,
    ahora: Int,
): Estadisticas {
    val previo = periodo.anterior()
    val propias = filas.filter { periodo.contiene(it.dia) }
    val porDia = filas.groupBy { it.dia }.mapValues { (_, f) -> f.sumOf { it.ms } }
    val dias = periodo.dias.filter { it in diasConDatos }

    fun media(candidatos: List<Int>): Long? =
        candidatos.takeIf { it.isNotEmpty() }?.let { d -> d.sumOf { porDia[it] ?: 0 } / d.size }

    val terminados = dias.filter { it != hoy }
    val mediaPrevia = media(previo.dias.filter { it in diasConDatos })
    val cambio = when {
        mediaPrevia == null || dias.isEmpty() -> null
        periodo.escala == Escala.DIA && periodo.inicio == hoy ->
            propias.sumOf { it.ms } - filas.filter { it.dia == previo.inicio }.sumOf { hastaMinuto(it, ahora) }
        else -> media(terminados)?.minus(mediaPrevia)
    }
    val horas = List(24) { hora -> propias.filter { it.hora == hora }.porApp() }
    val usoPorDia = propias.groupBy { it.dia }.mapValues { (_, f) -> f.porApp() }

    return Estadisticas(
        totalMs = propias.sumOf { it.ms },
        promedioMs = media(terminados) ?: media(dias) ?: 0,
        cambioMs = cambio,
        barras = if (periodo.escala == Escala.DIA) {
            List(24) { hora -> horas[hora].takeIf { dias.isNotEmpty() && (periodo.inicio < hoy || hora <= ahora / 60) } }
        } else {
            periodo.dias.map { dia -> if (dia in diasConDatos) usoPorDia[dia].orEmpty() else null }
        },
        porHora = horas.map { hora -> hora.mapValues { it.value / dias.size.coerceAtLeast(1) } },
        apps = propias.porApp().map { (paquete, ms) -> UsoApp(paquete, ms) }
            .sortedByDescending { it.ms },
    )
}

private fun List<FilaUso>.porApp(): Map<String, Long> =
    groupBy { it.paquete }.mapValues { (_, f) -> f.sumOf { it.ms } }

/** Parte de la fila anterior a [minuto]; dentro de la hora en curso se reparte en proporción. */
private fun hastaMinuto(fila: FilaUso, minuto: Int): Long = when {
    fila.hora < minuto / 60 -> fila.ms
    fila.hora == minuto / 60 -> fila.ms * (minuto % 60) / 60
    else -> 0
}
