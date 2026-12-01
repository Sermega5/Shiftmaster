package com.shiftmaster.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Punto de entrada de las alarmas del sistema.
 *
 * `AlarmManager` entrega la alarma aquí (incluso con la app cerrada o el dispositivo en Doze) y
 * este receiver arranca [AlarmService], que se encarga de sonar, vibrar y mostrar la notificación.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_ALARM) return
        val payload = AlarmPayload.fromIntent(intent) ?: return

        val serviceIntent = AlarmService.newIntent(context, payload)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (throwable: Throwable) {
            // Si el sistema no permite arrancar el servicio en primer plano (restricciones
            // agresivas de algunos fabricantes), al menos se muestra el aviso con pantalla completa.
            AlarmNotifications.showRingingNotification(context, payload)
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.shiftmaster.app.action.TRIGGER_ALARM"

        const val EXTRA_ASSIGNMENT_ID = "extra_assignment_id"
        const val EXTRA_SHIFT_TYPE_ID = "extra_shift_type_id"
        const val EXTRA_SHIFT_NAME = "extra_shift_name"
        const val EXTRA_START_MINUTE = "extra_start_minute"
        const val EXTRA_END_MINUTE = "extra_end_minute"
        const val EXTRA_COLOR = "extra_color"
        const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
        const val EXTRA_RINGTONE = "extra_ringtone"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_TRIGGER_AT = "extra_trigger_at"
    }
}
