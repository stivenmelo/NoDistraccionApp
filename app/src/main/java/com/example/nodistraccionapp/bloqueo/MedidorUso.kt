package com.example.nodistraccionapp.bloqueo

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/** Lee del sistema cuánto se ha usado hoy cada app. Requiere el permiso "Acceso a datos de uso". */
class MedidorUso(private val context: Context) {

    private val estadisticas = context.getSystemService(UsageStatsManager::class.java)

    fun tienePermiso(): Boolean {
        @Suppress("DEPRECATION") // La alternativa exige API 29.
        val modo = context.getSystemService(AppOpsManager::class.java)
            .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return modo == AppOpsManager.MODE_ALLOWED
    }

    /** Uso de hoy por paquete. Puede tardar unos milisegundos: llamar fuera del hilo principal. */
    fun hoy(): Map<String, Uso> {
        val ahora = System.currentTimeMillis()
        return leer(Dia.inicioMs(), ahora).calculo.resultado(ahora)
    }

    /** Eventos entre [inicio] y [fin]. Android solo los conserva unos días. */
    fun leer(inicio: Long, fin: Long): Lectura {
        val calculo = CalculadorUso(inicio)
        var primero: Long? = null
        // Se empieza antes para saber qué app seguía abierta al llegar a [inicio].
        val eventos = estadisticas.queryEvents(inicio - MARGEN_MS, fin) ?: return Lectura(calculo, null)
        val evento = UsageEvents.Event()
        while (eventos.getNextEvent(evento)) {
            if (primero == null) primero = evento.timeStamp
            val paquete = evento.packageName ?: continue
            val actividad = evento.className.orEmpty()
            when (evento.eventType) {
                ABIERTA -> calculo.abrir(paquete, actividad, evento.timeStamp)
                PAUSADA -> calculo.pausar(paquete, actividad, evento.timeStamp)
                DETENIDA -> calculo.detener(paquete, actividad, evento.timeStamp)
                PANTALLA_APAGADA, APAGADO, ENCENDIDO -> calculo.cerrarTodo(evento.timeStamp)
            }
        }
        return Lectura(calculo, primero)
    }

    class Lectura(val calculo: CalculadorUso, val primerEvento: Long?)

    // Valores de UsageEvents.Event; algunos nombres solo existen en API recientes.
    private companion object {
        const val MARGEN_MS = 6 * 60 * 60_000L
        const val ABIERTA = 1
        const val PAUSADA = 2
        const val PANTALLA_APAGADA = 16
        const val DETENIDA = 23
        const val APAGADO = 26
        const val ENCENDIDO = 27
    }
}
