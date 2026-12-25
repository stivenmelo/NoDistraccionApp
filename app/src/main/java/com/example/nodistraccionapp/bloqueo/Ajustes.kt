package com.example.nodistraccionapp.bloqueo

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

enum class Motivo { SCROLL, DIARIO }

data class Bloqueo(val motivo: Motivo, val restanteMs: Long, val totalMs: Long)

/** Configuración y bloqueos vigentes, guardados en el dispositivo. */
class Ajustes(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    var appsVigiladas: Set<String>
        get() = prefs.getStringSet(APPS, emptySet()).orEmpty().toSet()
        set(valor) = prefs.edit { putStringSet(APPS, valor) }

    var limiteScrollMin: Int
        get() = prefs.getInt(LIMITE, 5)
        set(valor) = prefs.edit { putInt(LIMITE, valor.coerceIn(RANGO_LIMITE)) }

    var duracionBloqueoMin: Int
        get() = prefs.getInt(DURACION, 15)
        set(valor) {
            val nueva = valor.coerceIn(RANGO_BLOQUEO)
            val ahora = System.currentTimeMillis()
            // Se leen antes de guardar: las pausas sin inicio anotado lo deducen de la duración anterior.
            val ampliadas = appsVigiladas.mapNotNull { paquete ->
                pausaDe(paquete)?.takeIf { it.restanteMs(ahora) > 0 }?.let { paquete to it.ampliar(nueva * 60_000L) }
            }
            prefs.edit {
                putInt(DURACION, nueva)
                ampliadas.forEach { (paquete, pausa) -> guardar(paquete, pausa) }
            }
        }

    var avisoFabricanteVisto: Boolean
        get() = prefs.getBoolean(AVISO, false)
        set(valor) = prefs.edit { putBoolean(AVISO, valor) }

    fun bloquear(paquete: String) {
        val ahora = System.currentTimeMillis()
        prefs.edit { guardar(paquete, Pausa(ahora, ahora + duracionBloqueoMin * 60_000L)) }
    }

    private fun SharedPreferences.Editor.guardar(paquete: String, pausa: Pausa) {
        putLong(BLOQUEO_INICIO + paquete, pausa.inicio)
        putLong(BLOQUEO + paquete, pausa.fin)
    }

    private fun pausaDe(paquete: String): Pausa? {
        val fin = prefs.getLong(BLOQUEO + paquete, 0)
        if (fin == 0L) return null
        return Pausa(prefs.getLong(BLOQUEO_INICIO + paquete, fin - duracionBloqueoMin * 60_000L), fin)
    }

    fun limiteDiario(paquete: String): LimiteDiario =
        LimiteDiario.leer(prefs.getString(LIMITE_DIARIO + paquete, null))

    fun cambiarLimiteDiario(paquete: String, minutos: Int?) {
        val nuevo = limiteDiario(paquete).cambiar(minutos?.coerceIn(RANGO_DIARIO), Dia.hoy(), Dia.manana())
        prefs.edit { putString(LIMITE_DIARIO + paquete, nuevo.guardar()) }
    }

    fun vigilaScroll(paquete: String): Boolean =
        paquete !in prefs.getStringSet(SIN_SCROLL, emptySet()).orEmpty()

    fun cambiarVigilaScroll(paquete: String, vigilar: Boolean) {
        val actuales = prefs.getStringSet(SIN_SCROLL, emptySet()).orEmpty()
        prefs.edit { putStringSet(SIN_SCROLL, if (vigilar) actuales - paquete else actuales + paquete) }
    }

    /** Bloquea la app hasta mañana. Queda anotado: ningún cambio de ajustes lo deshace. */
    fun marcarAgotada(paquete: String) = prefs.edit { putInt(AGOTADA + paquete, Dia.hoy()) }

    // TODO fase 4: usa el reloj del sistema, así que cambiar la fecha o la hora permite saltarlo.
    fun bloqueoDe(paquete: String): Bloqueo? {
        val ahora = System.currentTimeMillis()
        if (prefs.getInt(AGOTADA + paquete, 0) == Dia.hoy()) {
            return Bloqueo(Motivo.DIARIO, Dia.finMs() - ahora, Dia.finMs() - Dia.inicioMs())
        }
        return pausaDe(paquete)?.takeIf { it.restanteMs(ahora) > 0 }
            ?.let { Bloqueo(Motivo.SCROLL, it.restanteMs(ahora), it.duracionMs) }
    }

    fun observar(oyente: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(oyente)

    fun dejarDeObservar(oyente: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(oyente)

    companion object {
        const val APPS = "apps_vigiladas"
        private const val AVISO = "aviso_fabricante_visto"
        private const val LIMITE = "limite_scroll_min"
        private const val DURACION = "duracion_bloqueo_min"
        private const val BLOQUEO_INICIO = "bloqueo_desde:"
        private const val BLOQUEO = "bloqueo_hasta:"
        private const val LIMITE_DIARIO = "limite_diario:"
        private const val SIN_SCROLL = "apps_sin_scroll"
        private const val AGOTADA = "agotada_dia:"
        val RANGO_DIARIO = 1..720
        val RANGO_LIMITE = 1..60
        val RANGO_BLOQUEO = 1..180
    }
}
