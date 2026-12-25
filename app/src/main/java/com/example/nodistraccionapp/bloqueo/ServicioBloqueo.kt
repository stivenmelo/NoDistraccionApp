package com.example.nodistraccionapp.bloqueo

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.nodistraccionapp.R
import com.example.nodistraccionapp.estadisticas.HistorialUso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Vigila el scroll y el uso diario de las apps elegidas y las bloquea al superar sus límites. */
class ServicioBloqueo : AccessibilityService() {

    private lateinit var ajustes: Ajustes
    private lateinit var pantalla: PantallaBloqueo
    private lateinit var medidor: MedidorUso
    private val tracker = ScrollTracker()
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val vigilancias = mutableMapOf<String, Job>()
    private var ultimoDiaGuardado = 0

    // Referencia fuerte: SharedPreferences solo guarda una débil.
    private val alCambiarAjustes = SharedPreferences.OnSharedPreferenceChangeListener { _, clave ->
        if (clave == Ajustes.APPS) escucharSoloAppsVigiladas()
    }

    override fun onCreate() {
        super.onCreate()
        ajustes = Ajustes(this)
        pantalla = PantallaBloqueo(this)
        medidor = MedidorUso(this)
    }

    override fun onServiceConnected() {
        ajustes.observar(alCambiarAjustes)
        guardarHistorial()
        escucharSoloAppsVigiladas()
    }

    /** Por privacidad, el sistema solo nos envía eventos de las apps elegidas. */
    private fun escucharSoloAppsVigiladas() {
        val info = serviceInfo ?: return
        // Una lista vacía significaría "todas las apps"; en ese caso escuchamos solo la nuestra.
        info.packageNames = ajustes.appsVigiladas.ifEmpty { setOf(packageName) }.toTypedArray()
        serviceInfo = info
    }

    override fun onAccessibilityEvent(evento: AccessibilityEvent) {
        val paquete = evento.packageName?.toString() ?: return
        if (paquete !in ajustes.appsVigiladas) return

        guardarHistorial()
        if (ajustes.bloqueoDe(paquete) != null) {
            aplicarBloqueo(paquete)
            return
        }
        vigilarUsoDiario(paquete)
        if (!ajustes.vigilaScroll(paquete)) return
        if (evento.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED || !huboMovimiento(evento)) return

        val ahora = SystemClock.elapsedRealtime()
        val sesionMs = tracker.registrar(paquete, ahora)
        Diagnostico.registrar(paquete, sesionMs, ahora)
        Log.d(TAG, "scroll $paquete sesion=${sesionMs / 1000}s")
        if (sesionMs >= ajustes.limiteScrollMin * 60_000L) {
            tracker.reiniciar(paquete)
            ajustes.bloquear(paquete)
            Log.i(TAG, "bloqueada $paquete")
            aplicarBloqueo(paquete)
        }
    }

    /** Una vez al día copia el uso de los días terminados, antes de que Android lo borre. */
    private fun guardarHistorial() {
        val hoy = Dia.hoy()
        if (hoy == ultimoDiaGuardado || !medidor.tienePermiso()) return
        ultimoDiaGuardado = hoy
        alcance.launch(Dispatchers.IO) { HistorialUso.de(this@ServicioBloqueo).sincronizar() }
    }

    /**
     * Mientras la app siga abierta, revisa su uso y la bloquea justo al cumplir el límite.
     * Termina al salir de la app y se reanuda con el siguiente evento.
     */
    private fun vigilarUsoDiario(paquete: String) {
        if (vigilancias[paquete]?.isActive == true || limiteDiarioMs(paquete) == null) return
        vigilancias[paquete] = alcance.launch {
            var ausencias = 0
            while (ausencias < AUSENCIAS_MAXIMAS) {
                val limiteMs = limiteDiarioMs(paquete) ?: return@launch
                val uso = withContext(Dispatchers.Default) {
                    if (medidor.tienePermiso()) medidor.hoy()[paquete] else null
                }
                if (uso != null && uso.ms >= limiteMs) {
                    ajustes.marcarAgotada(paquete)
                    Log.i(TAG, "limite diario $paquete uso=${uso.ms / 1000}s")
                    aplicarBloqueo(paquete)
                    return@launch
                }
                if (uso?.enPrimerPlano == true) {
                    ausencias = 0
                    delay((limiteMs - uso.ms).coerceIn(MARGEN_MS, REVISION_MAXIMA_MS))
                } else {
                    // El sistema puede tardar un instante en anotar que la app se abrió.
                    ausencias++
                    delay(1000)
                }
            }
        }
    }

    private fun limiteDiarioMs(paquete: String): Long? =
        ajustes.limiteDiario(paquete).vigente(Dia.hoy())?.let { it * 60_000L }

    /** Al abrirse, las listas emiten un scroll sin desplazamiento que no es del usuario. */
    private fun huboMovimiento(evento: AccessibilityEvent): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.P || evento.scrollDeltaX != 0 || evento.scrollDeltaY != 0

    private fun aplicarBloqueo(paquete: String) {
        val bloqueo = ajustes.bloqueoDe(paquete) ?: return
        val nombre = nombreDe(paquete)
        val (titulo, mensaje) = when (bloqueo.motivo) {
            Motivo.SCROLL -> getString(R.string.bloqueo_titulo, nombre) to getString(R.string.bloqueo_mensaje)
            Motivo.DIARIO -> getString(R.string.diario_titulo) to getString(R.string.diario_mensaje, nombre)
        }
        pantalla.mostrar(
            titulo = titulo,
            mensaje = mensaje,
            icono = runCatching { packageManager.getApplicationIcon(paquete) }.getOrNull(),
            totalMs = bloqueo.totalMs,
        ) { ajustes.bloqueoDe(paquete)?.restanteMs ?: 0 }
        // Siempre, aunque la capa ya se vea: pausa la app de debajo y evita que quede abierta.
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun nombreDe(paquete: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(paquete, 0)).toString()
    }.getOrDefault(paquete)

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        alcance.cancel()
        ajustes.dejarDeObservar(alCambiarAjustes)
        pantalla.ocultar()
        super.onDestroy()
    }

    private companion object {
        const val TAG = "NoDistraccion"
        const val AUSENCIAS_MAXIMAS = 3
        const val MARGEN_MS = 250L
        const val REVISION_MAXIMA_MS = 30_000L
    }
}
