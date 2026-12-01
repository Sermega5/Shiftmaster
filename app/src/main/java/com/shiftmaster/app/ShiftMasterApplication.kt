package com.shiftmaster.app

import android.app.Application
import android.content.Context
import com.shiftmaster.app.alarm.AlarmCoordinator
import com.shiftmaster.app.alarm.AlarmNotifications
import com.shiftmaster.app.alarm.AlarmRescheduleWorker
import com.shiftmaster.app.alarm.AlarmScheduler
import com.shiftmaster.app.data.ShiftDatabase
import com.shiftmaster.app.data.ShiftRepository

/**
 * Punto de composición de dependencias de la aplicación (inyección manual, sin frameworks).
 */
class ShiftMasterApplication : Application() {

    val database: ShiftDatabase by lazy { ShiftDatabase.get(this) }

    val repository: ShiftRepository by lazy { ShiftRepository(database.shiftDao()) }

    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(this) }

    val alarmCoordinator: AlarmCoordinator by lazy {
        AlarmCoordinator(this, repository, alarmScheduler)
    }

    override fun onCreate() {
        super.onCreate()
        AlarmNotifications.createChannels(this)
        AlarmRescheduleWorker.enqueuePeriodic(this)
        // Reprograma al abrir la app: cubre también el caso de que el usuario haya cambiado
        // la hora del sistema o haya restaurado una copia de seguridad.
        AlarmRescheduleWorker.enqueueNow(this)
    }
}

/** Acceso rápido al grafo de dependencias desde cualquier `Context`. */
val Context.shiftMaster: ShiftMasterApplication
    get() = applicationContext as ShiftMasterApplication
