package com.example.nodistraccionapp.bloqueo

/**
 * Mide cuánto tiempo seguido se lleva haciendo scroll en cada app.
 * Una pausa de hasta [pausaMaximaMs] no corta la sesión: ver un video corto entre
 * dos deslizamientos sigue siendo scroll continuo.
 */
class ScrollTracker(private val pausaMaximaMs: Long = PAUSA_MAXIMA_MS) {

    private class Sesion(val inicio: Long, var ultimo: Long)

    private val sesiones = mutableMapOf<String, Sesion>()

    /** Registra un scroll y devuelve la duración de la sesión actual. [ahora] debe ser monótono. */
    fun registrar(paquete: String, ahora: Long): Long {
        val actual = sesiones[paquete]
        if (actual == null || ahora - actual.ultimo > pausaMaximaMs) {
            sesiones[paquete] = Sesion(inicio = ahora, ultimo = ahora)
            return 0
        }
        actual.ultimo = ahora
        return ahora - actual.inicio
    }

    fun reiniciar(paquete: String) {
        sesiones.remove(paquete)
    }

    companion object {
        const val PAUSA_MAXIMA_MS = 60_000L
    }
}
