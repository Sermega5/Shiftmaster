package com.shiftmaster.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Programa, cancela y pospone alarmas exactas en [AlarmManager].
 *
 * Las alarmas se registran con `setExactAndAllowWhileIdle`, de modo que se disparan a la hora
 * exacta incluso en modo Doze. Si el usuario no ha concedido el permiso de alarmas exactas
 * (Android 14+ lo exige) se degrada a `setAndAllowWhileIdle`, que puede retrasarse unos minutos.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

    /** Programa la alarma de [event]. */
    fun schedule(event: AlarmEvent) {
        setExactOrInexact(event.triggerAtMillis, pendingIntent(KIND_ALARM, event.assignmentId, event))
    }

    /** Cancela la alarma asociada a una ocurrencia. No hace nada si no existía. */
    fun cancel(assignmentId: Long) {
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode(KIND_ALARM, assignmentId),
            baseIntent(KIND_ALARM, assignmentId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        existing?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    /** Vuelve a programar la alarma de [event] dentro de [minutes] minutos (función «Posponer»). */
    fun scheduleSnooze(event: AlarmEvent, minutes: Int) {
        val triggerAt = System.currentTimeMillis() + minutes.coerceIn(1, 120) * 60_000L
        setExactOrInexact(triggerAt, pendingIntent(KIND_SNOOZE, event.assignmentId, event))
    }

    /**
     * Programa una alarma de prueba que suena en [delaySeconds] segundos replicando la
     * configuración de sonido y vibración del turno.
     */
    fun scheduleTest(event: AlarmEvent, delaySeconds: Long = 3L) {
        setExactOrInexact(
            System.currentTimeMillis() + delaySeconds * 1_000L,
            pendingIntent(KIND_TEST, TEST_ASSIGNMENT_ID, event),
        )
    }

    private fun setExactOrInexact(triggerAtMillis: Long, operation: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
    }

    /**
     * Crea (o recupera) el [PendingIntent] que despierta a [AlarmReceiver].
     *
     * El `data` del Intent identifica de forma única cada alarma, por lo que dos alarmas de
     * días distintos nunca se sobrescriben entre sí.
     */
    private fun pendingIntent(kind: Int, assignmentId: Long, event: AlarmEvent): PendingIntent {
        val intent = baseIntent(kind, assignmentId).apply {
            putExtra(AlarmReceiver.EXTRA_ASSIGNMENT_ID, event.assignmentId)
            putExtra(AlarmReceiver.EXTRA_SHIFT_TYPE_ID, event.shiftTypeId)
            putExtra(AlarmReceiver.EXTRA_SHIFT_NAME, event.shiftName)
            putExtra(AlarmReceiver.EXTRA_START_MINUTE, event.shiftStartMinute)
            putExtra(AlarmReceiver.EXTRA_END_MINUTE, event.shiftEndMinute)
            putExtra(AlarmReceiver.EXTRA_COLOR, event.colorArgb)
            putExtra(AlarmReceiver.EXTRA_SOUND_ENABLED, event.soundEnabled)
            putExtra(AlarmReceiver.EXTRA_RINGTONE, event.ringtoneUri)
            putExtra(AlarmReceiver.EXTRA_VIBRATE, event.vibrate)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, event.snoozeMinutes)
            putExtra(AlarmReceiver.EXTRA_TRIGGER_AT, event.triggerAtMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(kind, assignmentId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Intent sin extras: solo acción + data + component, suficiente para localizar un PendingIntent. */
    private fun baseIntent(kind: Int, assignmentId: Long): Intent =
        Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            data = Uri.parse("shiftmaster://alarm/$kind/$assignmentId")
        }

    private fun requestCode(kind: Int, assignmentId: Long): Int =
        ((assignmentId % 500_000L).toInt() * 4) + kind

    companion object {
        const val KIND_ALARM = 0
        const val KIND_SNOOZE = 1
        const val KIND_TEST = 2
        const val TEST_ASSIGNMENT_ID = 0L
    }
}
