package com.shiftmaster.app.alarm

import android.content.Intent

/**
 * Datos que viajan del [AlarmScheduler] al [AlarmReceiver] y de ahí al [AlarmService].
 *
 * Se serializan como extras porque un `BroadcastReceiver` no puede acceder a la base de datos
 * de forma fiable mientras el proceso está arrancándose tras un modo Doze.
 */
data class AlarmPayload(
    val assignmentId: Long,
    val shiftTypeId: Long,
    val shiftName: String,
    val startMinute: Int,
    val endMinute: Int,
    val colorArgb: Int,
    val soundEnabled: Boolean,
    val ringtoneUri: String?,
    val vibrate: Boolean,
    val snoozeMinutes: Int,
) {
    val notificationId: Int get() = (assignmentId % 100_000L).toInt() + 1_000

    fun writeTo(intent: Intent) {
        intent.putExtra(AlarmReceiver.EXTRA_ASSIGNMENT_ID, assignmentId)
        intent.putExtra(AlarmReceiver.EXTRA_SHIFT_TYPE_ID, shiftTypeId)
        intent.putExtra(AlarmReceiver.EXTRA_SHIFT_NAME, shiftName)
        intent.putExtra(AlarmReceiver.EXTRA_START_MINUTE, startMinute)
        intent.putExtra(AlarmReceiver.EXTRA_END_MINUTE, endMinute)
        intent.putExtra(AlarmReceiver.EXTRA_COLOR, colorArgb)
        intent.putExtra(AlarmReceiver.EXTRA_SOUND_ENABLED, soundEnabled)
        intent.putExtra(AlarmReceiver.EXTRA_RINGTONE, ringtoneUri)
        intent.putExtra(AlarmReceiver.EXTRA_VIBRATE, vibrate)
        intent.putExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
    }

    companion object {
        fun fromIntent(intent: Intent): AlarmPayload? {
            if (!intent.hasExtra(AlarmReceiver.EXTRA_SHIFT_NAME)) return null
            return AlarmPayload(
                assignmentId = intent.getLongExtra(AlarmReceiver.EXTRA_ASSIGNMENT_ID, 0L),
                shiftTypeId = intent.getLongExtra(AlarmReceiver.EXTRA_SHIFT_TYPE_ID, 0L),
                shiftName = intent.getStringExtra(AlarmReceiver.EXTRA_SHIFT_NAME) ?: "",
                startMinute = intent.getIntExtra(AlarmReceiver.EXTRA_START_MINUTE, 0),
                endMinute = intent.getIntExtra(AlarmReceiver.EXTRA_END_MINUTE, 0),
                colorArgb = intent.getIntExtra(AlarmReceiver.EXTRA_COLOR, 0xFF4F46E5.toInt()),
                soundEnabled = intent.getBooleanExtra(AlarmReceiver.EXTRA_SOUND_ENABLED, true),
                ringtoneUri = intent.getStringExtra(AlarmReceiver.EXTRA_RINGTONE),
                vibrate = intent.getBooleanExtra(AlarmReceiver.EXTRA_VIBRATE, true),
                snoozeMinutes = intent.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5),
            )
        }
    }
}
