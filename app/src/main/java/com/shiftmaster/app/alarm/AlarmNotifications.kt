package com.shiftmaster.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.shiftmaster.app.R
import com.shiftmaster.app.ui.alarm.AlarmActivity
import com.shiftmaster.app.util.TimeUtils

/** Canales de notificación y construcción de la notificación de alarma. */
object AlarmNotifications {

    const val CHANNEL_ALARMS = "shift_alarms"

    /**
     * Canal de importancia alta y **sin sonido propio**: el tono y la vibración los gestiona
     * [AlarmService], de modo que no se reproducen dos veces.
     */
    fun createChannels(context: Context) {
        val manager = NotificationManagerCompat.from(context)

        val alarms = NotificationChannelCompat.Builder(
            CHANNEL_ALARMS,
            NotificationManagerCompat.IMPORTANCE_HIGH,
        )
            .setName(context.getString(R.string.alarm_channel_name))
            .setDescription(context.getString(R.string.alarm_channel_desc))
            .setVibrationEnabled(false)
            .setSound(null, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            .build()

        manager.createNotificationChannelsCompat(listOf(alarms))
    }

    /** Notificación de alarma con pantalla completa (despierta la pantalla y muestra la UI). */
    fun buildRingingNotification(context: Context, payload: AlarmPayload): Notification {
        val contentIntent = activityPendingIntent(context, payload)
        val builder = NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(payload.shiftName)
            .setContentText(
                context.getString(
                    R.string.alarm_starts_at,
                    payload.shiftName,
                    TimeUtils.formatMinuteOfDay(payload.startMinute),
                    TimeUtils.formatMinuteOfDay(payload.endMinute),
                ),
            )
            .setColor(payload.colorArgb)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setContentIntent(contentIntent)
            .setFullScreenIntent(contentIntent, true)
            .addAction(
                R.drawable.ic_stat_alarm,
                context.getString(R.string.alarm_stop),
                servicePendingIntent(context, payload, AlarmService.ACTION_STOP, 1),
            )

        if (payload.snoozeMinutes > 0) {
            builder.addAction(
                R.drawable.ic_stat_alarm,
                context.getString(R.string.alarm_snooze, payload.snoozeMinutes),
                servicePendingIntent(context, payload, AlarmService.ACTION_SNOOZE, 2),
            )
        }
        return builder.build()
    }

    /**
     * Publica la notificación sin servicio en primer plano. Se usa como último recurso cuando
     * el sistema impide arrancar el servicio (por ejemplo, al recuperar el proceso tras Doze).
     */
    fun showRingingNotification(context: Context, payload: AlarmPayload) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        runCatching {
            manager.notify(payload.notificationId, buildRingingNotification(context, payload))
        }
    }

    private fun activityPendingIntent(context: Context, payload: AlarmPayload): PendingIntent {
        val intent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            payload.writeTo(this)
        }
        return PendingIntent.getActivity(
            context,
            payload.notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun servicePendingIntent(
        context: Context,
        payload: AlarmPayload,
        action: String,
        offset: Int,
    ): PendingIntent {
        val intent = AlarmService.newIntent(context, payload).apply { this.action = action }
        return PendingIntent.getService(
            context,
            payload.notificationId + offset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** `true` si la app puede publicar notificaciones (Android 13+ requiere permiso explícito). */
    fun canPostNotifications(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Indica si la versión de Android exige permiso explícito de notificaciones. */
    val requiresNotificationPermission: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}
