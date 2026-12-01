package com.shiftmaster.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tipo de turno configurable por el usuario (p. ej. «Mañana», «Tarde», «Noche»).
 *
 * Las horas se guardan como minutos transcurridos desde la medianoche (0..1439) para
 * evitar depender de zonas horarias y facilitar los cálculos de duración y de alarmas.
 */
@Entity(tableName = "shift_types")
data class ShiftType(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    /** Hora de inicio en minutos desde medianoche. */
    val startMinuteOfDay: Int,
    /** Hora de fin en minutos desde medianoche. Si es menor o igual que el inicio, el turno cruza medianoche. */
    val endMinuteOfDay: Int,
    /** Color ARGB distintivo usado en el calendario. */
    val colorArgb: Int,
    /** Si la alarma está activada para este turno. */
    val alarmEnabled: Boolean = false,
    /** Minutos de aviso previo al inicio del turno (modo relativo). */
    val alarmOffsetMinutes: Int = 30,
    /** Si es `true` la alarma se dispara a una hora fija en lugar de forma relativa al inicio. */
    val alarmAtFixedTime: Boolean = false,
    /** Hora fija de la alarma en minutos desde medianoche (solo si [alarmAtFixedTime]). */
    val alarmMinuteOfDay: Int = 6 * 60,
    /** Si se reproduce sonido; si es `false` la alarma solo vibra. */
    val soundEnabled: Boolean = true,
    /** URI del tono de alerta. `null` significa tono de alarma predeterminado del sistema. */
    val ringtoneUri: String? = null,
    val vibrate: Boolean = true,
    /** Minutos que se pospone la alarma al pulsar «Posponer». */
    val snoozeMinutes: Int = 5,
) {
    /** `true` cuando el turno termina al día siguiente (p. ej. 22:00 → 06:00). */
    val crossesMidnight: Boolean get() = endMinuteOfDay <= startMinuteOfDay

    /** Duración total del turno en minutos. */
    val durationMinutes: Int
        get() = if (crossesMidnight) {
            endMinuteOfDay + MINUTES_PER_DAY - startMinuteOfDay
        } else {
            endMinuteOfDay - startMinuteOfDay
        }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}
