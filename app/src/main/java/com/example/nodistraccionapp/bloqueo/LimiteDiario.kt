package com.example.nodistraccionapp.bloqueo

/**
 * Minutos de uso permitidos al día para una app. Endurecer el límite vale al instante;
 * subirlo o quitarlo espera a mañana, para que no sirva como prórroga.
 */
data class LimiteDiario(
    private val actual: Int = SIN_LIMITE,
    private val pendiente: Int? = null,
    private val desdeDia: Int = 0,
) {
    /** Límite en vigor, o null si la app no tiene. */
    fun vigente(hoy: Int): Int? =
        (if (pendiente != null && hoy >= desdeDia) pendiente else actual).takeIf { it > 0 }

    /** Cambio que aún no se aplica ([SIN_LIMITE] si es quitarlo), o null si no hay ninguno. */
    fun cambioPendiente(hoy: Int): Int? = pendiente?.takeIf { hoy < desdeDia }

    /** Límite que el usuario eligió por última vez, esté o no en vigor. */
    fun elegido(hoy: Int): Int? = (cambioPendiente(hoy) ?: vigente(hoy))?.takeIf { it > 0 }

    fun afloja(nuevo: Int?, hoy: Int): Boolean {
        val vigente = vigente(hoy) ?: return false
        return nuevo == null || nuevo > vigente
    }

    fun cambiar(nuevo: Int?, hoy: Int, manana: Int): LimiteDiario =
        if (afloja(nuevo, hoy)) LimiteDiario(vigente(hoy) ?: SIN_LIMITE, nuevo ?: SIN_LIMITE, manana)
        else LimiteDiario(nuevo ?: SIN_LIMITE)

    fun guardar(): String = "$actual;${pendiente ?: ""};$desdeDia"

    companion object {
        const val SIN_LIMITE = 0

        fun leer(texto: String?): LimiteDiario {
            val partes = texto?.split(";")?.takeIf { it.size == 3 } ?: return LimiteDiario()
            return LimiteDiario(
                actual = partes[0].toIntOrNull() ?: SIN_LIMITE,
                pendiente = partes[1].toIntOrNull(),
                desdeDia = partes[2].toIntOrNull() ?: 0,
            )
        }
    }
}
