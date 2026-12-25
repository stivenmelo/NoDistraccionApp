package com.example.nodistraccionapp.estadisticas

import com.example.nodistraccionapp.bloqueo.Dia
import java.util.Calendar

enum class Escala { DIA, SEMANA, MES }

/** Un día, una semana de lunes a domingo o un mes de calendario. */
data class Periodo(val escala: Escala, val inicio: Int, val fin: Int) {

    val dias: List<Int> get() = generateSequence(inicio) { Dia.sumar(it, 1) }.takeWhile { it <= fin }.toList()

    fun contiene(dia: Int) = dia in inicio..fin

    fun anterior() = de(escala, Dia.sumar(inicio, -1))

    fun siguiente() = de(escala, Dia.sumar(fin, 1))

    companion object {
        fun de(escala: Escala, dia: Int): Periodo = when (escala) {
            Escala.DIA -> Periodo(escala, dia, dia)
            Escala.SEMANA -> {
                val desdeLunes = (Dia.calendario(dia).get(Calendar.DAY_OF_WEEK) + 5) % 7
                val lunes = Dia.sumar(dia, -desdeLunes)
                Periodo(escala, lunes, Dia.sumar(lunes, 6))
            }
            Escala.MES -> {
                val ultimo = Dia.calendario(dia).getActualMaximum(Calendar.DAY_OF_MONTH)
                Periodo(escala, dia / 100 * 100 + 1, dia / 100 * 100 + ultimo)
            }
        }
    }
}
