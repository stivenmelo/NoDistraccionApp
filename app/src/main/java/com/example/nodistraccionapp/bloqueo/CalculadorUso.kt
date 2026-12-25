package com.example.nodistraccionapp.bloqueo

data class Tramo(val paquete: String, val desde: Long, val hasta: Long)

data class Uso(val ms: Long, val enPrimerPlano: Boolean)

/** Suma el tiempo en primer plano de cada app a partir de los eventos de uso, en orden. */
class CalculadorUso(private val inicioMs: Long) {

    private class Estado(val paquete: String) {
        val abiertas = mutableSetOf<String>()
        val porDetener = mutableMapOf<String, Int>()
        var desde = 0L
        var total = 0L
    }

    private val apps = mutableMapOf<String, Estado>()
    private val cerrados = mutableListOf<Tramo>()

    fun abrir(paquete: String, actividad: String, momento: Long) {
        val app = apps.getOrPut(paquete) { Estado(paquete) }
        if (app.abiertas.isEmpty()) app.desde = momento
        app.abiertas += actividad
    }

    fun pausar(paquete: String, actividad: String, momento: Long) {
        val app = apps[paquete] ?: return
        app.porDetener[actividad] = (app.porDetener[actividad] ?: 0) + 1
        cerrar(app, actividad, momento)
    }

    /**
     * Normalmente llega después de [pausar], cuando otra pantalla igual puede estar ya abierta,
     * y no cuenta. Sin pausa previa indica que la app se cerró de golpe.
     */
    fun detener(paquete: String, actividad: String, momento: Long) {
        val app = apps[paquete] ?: return
        val pausadas = app.porDetener[actividad] ?: 0
        if (pausadas > 0) app.porDetener[actividad] = pausadas - 1 else cerrar(app, actividad, momento)
    }

    /** Pantalla apagada o dispositivo reiniciado: nadie está usando nada. */
    fun cerrarTodo(momento: Long) = apps.values.forEach { app ->
        sumar(app, momento)
        app.abiertas.clear()
    }

    fun resultado(ahora: Long): Map<String, Uso> = apps.mapValues { (_, app) ->
        val enCurso = if (app.abiertas.isEmpty()) 0 else tramo(app.desde, ahora)
        Uso(app.total + enCurso, enPrimerPlano = app.abiertas.isNotEmpty())
    }

    /** Todos los ratos de uso, incluidos los que siguen en curso. */
    fun tramos(ahora: Long): List<Tramo> = cerrados + apps.values
        .filter { it.abiertas.isNotEmpty() && ahora > maxOf(it.desde, inicioMs) }
        .map { Tramo(it.paquete, maxOf(it.desde, inicioMs), ahora) }

    private fun cerrar(app: Estado, actividad: String, momento: Long) {
        if (actividad !in app.abiertas) return
        if (app.abiertas.size == 1) sumar(app, momento)
        app.abiertas -= actividad
    }

    private fun sumar(app: Estado, momento: Long) {
        if (app.abiertas.isEmpty()) return
        val ms = tramo(app.desde, momento)
        app.total += ms
        if (ms > 0) cerrados += Tramo(app.paquete, momento - ms, momento)
    }

    private fun tramo(desde: Long, hasta: Long) = (hasta - maxOf(desde, inicioMs)).coerceAtLeast(0)
}
