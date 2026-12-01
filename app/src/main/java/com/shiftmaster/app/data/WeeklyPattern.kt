package com.shiftmaster.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Patrón de repetición semanal: asigna un turno a un día de la semana de forma recurrente.
 *
 * [anchorEpochDay] es el primer día desde el que el patrón genera asignaciones (la fecha en la
 * que se creó o el lunes de la semana en la que se activó), de modo que activar un patrón no
 * rellena semanas anteriores del calendario.
 */
@Entity(
    tableName = "weekly_patterns",
    foreignKeys = [
        ForeignKey(
            entity = ShiftType::class,
            parentColumns = ["id"],
            childColumns = ["shiftTypeId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("shiftTypeId"), Index(value = ["dayOfWeek"])],
)
data class WeeklyPattern(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val shiftTypeId: Long,
    /** 1 = lunes … 7 = domingo ([DayOfWeek.getValue]). */
    val dayOfWeek: Int,
    val anchorEpochDay: Long,
    val enabled: Boolean = true,
) {
    /** Indica si [date] debe recibir una ocurrencia de este patrón. */
    fun matches(date: LocalDate): Boolean =
        enabled &&
            date.dayOfWeek.value == dayOfWeek &&
            !date.isBefore(LocalDate.ofEpochDay(anchorEpochDay))
}
