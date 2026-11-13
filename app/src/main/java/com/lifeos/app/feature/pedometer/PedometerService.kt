package com.lifeos.app.feature.pedometer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import com.lifeos.app.R
import com.lifeos.app.feature.pedometer.data.StepDao
import com.lifeos.app.feature.pedometer.data.StepEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class PedometerService : LifecycleService(), SensorEventListener {

    @Inject
    lateinit var stepDao: StepDao

    @Inject
    lateinit var prefs: com.lifeos.app.core.data.SecurePreferences

    private fun str(resId: Int, vararg args: Any): String =
        com.lifeos.app.core.theme.LocaleUtil.string(this, prefs.appLocale, resId, *args)

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private var baselineSteps: Int = -1
    private var todaySteps: Int = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        const val CHANNEL_ID = "pedometer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.lifeos.app.STOP_PEDOMETER"

        fun start(context: Context) {
            val intent = Intent(context, PedometerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PedometerService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        startForeground(NOTIFICATION_ID, buildNotification(0))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return

        val totalSteps = event.values[0].toInt()
        if (baselineSteps == -1) {
            // Load today's saved steps to account for service restart
            scope.launch {
                val today = LocalDate.now().toString()
                val saved = stepDao.getByDate(today)?.steps ?: 0
                baselineSteps = totalSteps - saved
            }
            return
        }

        todaySteps = (totalSteps - baselineSteps).coerceAtLeast(0)
        updateNotification(todaySteps)

        scope.launch {
            stepDao.upsert(StepEntity(date = LocalDate.now().toString(), steps = todaySteps))
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        scope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                str(R.string.steps_service_notification_title),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(steps: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(str(R.string.steps_service_notification_title))
            .setContentText(str(R.string.steps_service_notification_desc, steps))
            .setSmallIcon(android.R.drawable.ic_menu_directions)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    private fun updateNotification(steps: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(steps))
    }
}
