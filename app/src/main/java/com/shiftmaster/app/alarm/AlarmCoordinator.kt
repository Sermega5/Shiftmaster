package com.shiftmaster.app.alarm

import android.content.Context
import com.shiftmaster.app.data.ShiftRepository
import com.shiftmaster.app.data.ShiftType
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Orquesta el ciclo de vida de las alarmas: materializa los patrones, calcula el plan y lo
 * entrega al [AlarmScheduler]. Es el único punto de entrada que usan la UI y los workers, de
 * modo que la lógica de «qué alarmas deben existir» vive en un solo lugar.
 */
class AlarmCoordinator(
    private val context: Context,
    private val repository: ShiftRepository,
    private val scheduler: AlarmScheduler,
) {

    fun canScheduleExactAlarms(): Boolean = scheduler.canScheduleExactAlarms()

    /**
     * Regenera las asignaciones de los próximos [AlarmPlanner.HORIZON_DAYS] días y reprograma
     * todas las alarmas desde cero. Devuelve cuántas alarmas han quedado programadas.
     */
    suspend fun rescheduleAll(): Int {
        val today = LocalDate.now()
        repository.materializePatterns(today.minusDays(1), today.plusDays(AlarmPlanner.HORIZON_DAYS.toLong()))

        val assignments = repository.assignmentsBetween(
            today.minusDays(2),
            today.plusDays(AlarmPlanner.HORIZON_DAYS.toLong()),
        )
        val shifts = repository.shiftTypes().associateBy { it.id }

        // Cancelar las alarmas previamente programadas para no dejar PendingIntents huérfanos.
        assignments.forEach { scheduler.cancel(it.id) }

        val plan = AlarmPlanner.buildPlan(
            assignments = assignments,
            shifts = shifts,
            from = today,
            now = LocalDateTime.now(),
        )
        plan.forEach(scheduler::schedule)
        return plan.size
    }

    /** Próximas alarmas que van a sonar, ordenadas por hora. */
    suspend fun upcoming(limit: Int = 30): List<AlarmEvent> {
        val today = LocalDate.now()
        val assignments = repository.assignmentsBetween(
            today.minusDays(1),
            today.plusDays(AlarmPlanner.HORIZON_DAYS.toLong()),
        )
        if (assignments.isEmpty()) return emptyList()
        val shifts = repository.shiftTypes().associateBy { it.id }
        return AlarmPlanner.buildPlan(
            assignments = assignments,
            shifts = shifts,
            from = today,
            now = LocalDateTime.now(),
            limit = limit,
        )
    }

    /** Lanza una alarma de prueba con la configuración del turno indicado. */
    fun testAlarm(shift: ShiftType, delaySeconds: Long = 3L) {
        val now = System.currentTimeMillis()
        val event = AlarmEvent(
            assignmentId = AlarmScheduler.TEST_ASSIGNMENT_ID,
            shiftTypeId = shift.id,
            shiftName = shift.name,
            date = LocalDate.now(),
            triggerAtMillis = now + delaySeconds * 1_000L,
            shiftStartMinute = shift.startMinuteOfDay,
            shiftEndMinute = shift.endMinuteOfDay,
            colorArgb = shift.colorArgb,
            soundEnabled = shift.soundEnabled,
            ringtoneUri = shift.ringtoneUri,
            vibrate = shift.vibrate,
            snoozeMinutes = shift.snoozeMinutes,
        )
        scheduler.scheduleTest(event, delaySeconds)
    }

    /** Detiene el sonido y retira la notificación de una alarma que está sonando. */
    fun stopAlarm() {
        val intent = android.content.Intent(context, AlarmService::class.java)
            .setAction(AlarmService.ACTION_STOP)
        runCatching { context.startService(intent) }
    }
}
