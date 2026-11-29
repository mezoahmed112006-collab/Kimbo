package com.kimbo.buddy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Display

/** Foreground service that keeps the character alive while other apps are open. */
class FloatingPetService : Service() {

    private lateinit var settings: SettingsManager
    private var overlay: PetOverlay? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> overlay?.pause()
                Intent.ACTION_SCREEN_ON -> overlay?.resume()
            }
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) overlay?.onDisplayChanged()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        settings = SettingsManager(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        // System broadcasts only, so no exported flag is required.
        registerReceiver(screenReceiver, filter)
        getSystemService(DisplayManager::class.java)
            .registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must happen first: Android kills a foreground service that is slow to do this.
        goForeground()

        if (intent?.action == ACTION_STOP || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_SHOW -> settings.visible = true
            ACTION_HIDE -> settings.visible = false
        }

        val pet = overlay ?: PetOverlay(this, settings).also { overlay = it }
        if (settings.visible) {
            if (!pet.show()) {
                stopSelf()
                return START_NOT_STICKY
            }
            if (!getSystemService(PowerManager::class.java).isInteractive) pet.pause()
        } else {
            pet.hide()
        }
        isRunning = true
        goForeground() // refresh the Show/Hide button
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.onDisplayChanged()
    }

    override fun onDestroy() {
        isRunning = false
        overlay?.hide()
        overlay = null
        unregisterReceiver(screenReceiver)
        getSystemService(DisplayManager::class.java).unregisterDisplayListener(displayListener)
        super.onDestroy()
    }

    private fun goForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val toggle = if (settings.visible) {
            action(R.string.hide, ACTION_HIDE, 1)
        } else {
            action(R.string.show, ACTION_SHOW, 2)
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(toggle)
            .addAction(action(R.string.stop, ACTION_STOP, 3))
            .build()
    }

    private fun action(label: Int, name: String, requestCode: Int): Notification.Action {
        val pending = PendingIntent.getService(
            this,
            requestCode,
            Intent(this, FloatingPetService::class.java).setAction(name),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notification), getString(label), pending,
        ).build()
    }

    companion object {
        const val ACTION_SHOW = "com.kimbo.buddy.SHOW"
        const val ACTION_HIDE = "com.kimbo.buddy.HIDE"
        const val ACTION_STOP = "com.kimbo.buddy.STOP"
        private const val CHANNEL_ID = "kimbo_overlay"
        private const val NOTIFICATION_ID = 1

        var isRunning = false
            private set

        fun send(context: Context, action: String) {
            val intent = Intent(context, FloatingPetService::class.java).setAction(action)
            if (action == ACTION_STOP) context.stopService(intent) else context.startForegroundService(intent)
        }
    }
}
