package com.shiftmaster.app.util

/** Paleta de colores distintivos disponibles para los turnos. */
object ShiftPalette {

    val COLORS: List<Int> = listOf(
        0xFF4F46E5L, // índigo
        0xFF2563EBL, // azul
        0xFF0EA5E9L, // celeste
        0xFF14B8A6L, // turquesa
        0xFF22C55EL, // verde
        0xFF84CC16L, // lima
        0xFFEAB308L, // amarillo
        0xFFF97316L, // naranja
        0xFFEF4444L, // rojo
        0xFFEC4899L, // rosa
        0xFFA855F7L, // violeta
        0xFF64748BL, // gris pizarra
    ).map { it.toInt() }

    /** Devuelve el color por defecto para un turno nuevo según cuántos existan ya. */
    fun nextColor(existingCount: Int): Int = COLORS[existingCount % COLORS.size]
}
