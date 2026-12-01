package com.shiftmaster.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Reprograma las alarmas cuando el sistema pierde el estado en memoria:
 * reinicio del dispositivo, cambio de hora o de zona horaria y actualización de la app.
 *
 * [AlarmManager] elimina todas las alarmas tras un reinicio, por lo que sin este receiver las
 * alarmas dejarían de funcionar hasta que el usuario volviera a abrir la aplicación.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            QUICKBOOT_POWERON,
            -> AlarmRescheduleWorker.enqueueNow(context)
        }
    }

    companion object {
        /** Algunos fabricantes (HTC, Xiaomi) emiten este evento en lugar de BOOT_COMPLETED. */
        private const val QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
