package com.example.nodistraccionapp.bloqueo

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.nodistraccionapp.R

/**
 * Pantalla de bloqueo dibujada como capa de accesibilidad: no necesita el permiso de
 * "mostrar sobre otras apps" ni el de ventanas emergentes de Xiaomi.
 */
class PantallaBloqueo(private val servicio: AccessibilityService) {

    private val ventanas = servicio.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var vista: View? = null

    private val visible get() = vista != null

    fun mostrar(titulo: String, mensaje: String, icono: Drawable?, totalMs: Long, restanteMs: () -> Long) {
        if (visible) return

        val cuenta = texto(if (restanteMs() < 3_600_000) 44f else 36f, Color.WHITE).apply { typeface = MEDIA }
        val anillo = Anillo(servicio, grosor = dp(14).toFloat())
        val reloj = FrameLayout(servicio).apply {
            addView(anillo, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(cuenta, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        }
        val columna = LinearLayout(servicio).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(48), dp(32), dp(48))
            icono?.let {
                addView(ImageView(servicio).apply { setImageDrawable(it) }, medidas(dp(56), dp(56)))
            }
            addView(
                texto(28f, Color.WHITE).apply {
                    text = titulo
                    typeface = MEDIA
                },
                medidas(MATCH_PARENT, WRAP_CONTENT, arriba = dp(16)),
            )
            addView(reloj, medidas(dp(220), dp(220), arriba = dp(32)))
            addView(
                texto(16f, TEXTO_SUAVE).apply {
                    text = mensaje
                    setLineSpacing(dp(4).toFloat(), 1f)
                },
                medidas(MATCH_PARENT, WRAP_CONTENT, arriba = dp(32)),
            )
            addView(botonSalir(), medidas(MATCH_PARENT, dp(64), arriba = dp(40)))
        }
        // Con scroll propio para que el botón sea alcanzable en horizontal o con letra grande.
        val contenido = ScrollView(servicio).apply {
            isFillViewport = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(FONDO_ARRIBA, FONDO_ABAJO)
            )
            addView(columna)
        }
        val parametros = WindowManager.LayoutParams(
            MATCH_PARENT,
            MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE,
        )
        ventanas.addView(contenido, parametros)
        vista = contenido

        val total = maxOf(totalMs, restanteMs(), 1)
        handler.post(object : Runnable {
            override fun run() {
                if (vista !== contenido) return
                val restante = restanteMs()
                if (restante <= 0) return ocultar()
                val segundos = (restante + 999) / 1000
                val minutos = segundos / 60
                cuenta.text = if (minutos < 60) {
                    servicio.getString(R.string.bloqueo_cuenta, minutos, segundos % 60)
                } else {
                    servicio.getString(R.string.bloqueo_cuenta_horas, minutos / 60, minutos % 60, segundos % 60)
                }
                anillo.fraccion = restante.toFloat() / total
                handler.postDelayed(this, 1000)
            }
        })
    }

    fun ocultar() {
        handler.removeCallbacksAndMessages(null)
        vista?.let(ventanas::removeView)
        vista = null
    }

    private fun botonSalir() = Button(servicio).apply {
        setText(R.string.bloqueo_salir)
        isAllCaps = false
        textSize = 16f
        typeface = MEDIA
        setTextColor(FONDO_ABAJO)
        stateListAnimator = null
        background = GradientDrawable().apply {
            cornerRadius = dp(32).toFloat()
            setColor(ACENTO)
        }
        setOnClickListener {
            servicio.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            ocultar()
        }
    }

    private fun texto(tamano: Float, color: Int) = TextView(servicio).apply {
        textSize = tamano
        setTextColor(color)
        gravity = Gravity.CENTER
    }

    private fun medidas(ancho: Int, alto: Int, arriba: Int = 0) =
        LinearLayout.LayoutParams(ancho, alto).apply { topMargin = arriba }

    private fun dp(valor: Int) = (valor * servicio.resources.displayMetrics.density).toInt()

    /** Anillo que se vacía a medida que termina la pausa. */
    private class Anillo(context: Context, private val grosor: Float) : View(context) {
        private val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = grosor
            strokeCap = Paint.Cap.ROUND
        }
        var fraccion = 1f
            set(valor) {
                field = valor
                invalidate()
            }

        override fun onDraw(canvas: Canvas) {
            val borde = grosor / 2
            pincel.color = PISTA
            canvas.drawArc(borde, borde, width - borde, height - borde, 0f, 360f, false, pincel)
            pincel.color = ACENTO
            canvas.drawArc(borde, borde, width - borde, height - borde, -90f, 360f * fraccion, false, pincel)
        }
    }

    private companion object {
        val MEDIA: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
        val FONDO_ARRIBA = Color.rgb(0, 82, 57)
        val FONDO_ABAJO = Color.rgb(4, 26, 18)
        val ACENTO = Color.rgb(125, 248, 195)
        val PISTA = Color.argb(40, 255, 255, 255)
        val TEXTO_SUAVE = Color.rgb(196, 219, 211)
    }
}
