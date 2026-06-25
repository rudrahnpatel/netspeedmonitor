package com.rudrapatel67.netspeedmonitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.os.Build
import android.os.IBinder
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class SpeedMonitorService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastTimestamp = 0L

    private lateinit var notificationManager: NotificationManager
    private lateinit var notificationBuilder: NotificationCompat.Builder

    companion object {
        private const val CHANNEL_ID = "netspeed_monitor_channel"
        private const val NOTIFICATION_ID = 1001

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        private val _currentSpeed = MutableStateFlow(0L) // in bytes/sec
        val currentSpeed = _currentSpeed.asStateFlow()

        private val _maxSpeed = MutableStateFlow(0L) // in bytes/sec
        val maxSpeed = _maxSpeed.asStateFlow()

        fun formatSpeed(bytesPerSecond: Long): String {
            val kb = bytesPerSecond / 1024.0
            val mb = kb / 1024.0
            return when {
                mb >= 1.0 -> String.format("%.1f MB/s", mb)
                kb >= 0.1 -> String.format("%.1f KB/s", kb)
                else -> String.format("%d B/s", bytesPerSecond)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()

        // Reset tracking variables on service startup
        _currentSpeed.value = 0L
        _maxSpeed.value = 0L
        lastRxBytes = TrafficStats.getTotalRxBytes()
        lastTxBytes = TrafficStats.getTotalTxBytes()
        lastTimestamp = System.currentTimeMillis()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        _isRunning.value = true

        val notification = buildInitialNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, 
                notification, 
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        // Start periodic tracking loop
        serviceScope.launch {
            while (isActive) {
                delay(1000)
                updateSpeedMetrics()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
        _isRunning.value = false
        _currentSpeed.value = 0L
        _maxSpeed.value = 0L
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Internet Speed Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays live internet speed and maximum speed reached in current session."
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildInitialNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 
            0, 
            intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val collapsedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setTextViewText(R.id.txt_current_speed, "0.0 KB/s")
            setTextViewText(R.id.txt_max_speed, "0.0 KB/s")
            setProgressBar(R.id.speed_progress, 100, 0, false)
            setViewVisibility(R.id.layout_labels, View.GONE)
        }

        val expandedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setTextViewText(R.id.txt_current_speed, "0.0 KB/s")
            setTextViewText(R.id.txt_max_speed, "0.0 KB/s")
            setProgressBar(R.id.speed_progress, 100, 0, false)
            setViewVisibility(R.id.layout_labels, View.VISIBLE)
        }

        notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_speed)
            .setCustomContentView(collapsedRemoteViews)
            .setCustomBigContentView(expandedRemoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        return notificationBuilder.build()
    }

    private fun updateSpeedMetrics() {
        val currentRx = TrafficStats.getTotalRxBytes()
        val currentTx = TrafficStats.getTotalTxBytes()
        val currentTimestamp = System.currentTimeMillis()

        val rxDiff = currentRx - lastRxBytes
        val txDiff = currentTx - lastTxBytes
        val timeDiffMs = currentTimestamp - lastTimestamp

        if (rxDiff < 0 || txDiff < 0 || timeDiffMs <= 0) {
            // Stats wrapped around or timestamps invalid; reset anchors without recording a speed spike
            lastRxBytes = currentRx
            lastTxBytes = currentTx
            lastTimestamp = currentTimestamp
            return
        }

        // Calculate speed in bytes per second
        val bytesTransferred = rxDiff + txDiff
        val speedBytesPerSec = (bytesTransferred * 1000) / timeDiffMs

        // Update anchors for next iteration
        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastTimestamp = currentTimestamp

        // Track max speed and current speed
        val currentMax = max(_maxSpeed.value, speedBytesPerSec)
        _currentSpeed.value = speedBytesPerSec
        _maxSpeed.value = currentMax

        // Calculate percentage progress of progress bar
        val progress = if (currentMax > 0L) {
            ((speedBytesPerSec.toDouble() / currentMax.toDouble()) * 100).toInt()
        } else {
            0
        }

        updateNotificationUI(speedBytesPerSec, currentMax, progress)
    }

    private fun updateNotificationUI(currentSpeed: Long, maxSpeed: Long, progress: Int) {
        val collapsedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setTextViewText(R.id.txt_current_speed, formatSpeed(currentSpeed))
            setTextViewText(R.id.txt_max_speed, formatSpeed(maxSpeed))
            setProgressBar(R.id.speed_progress, 100, progress, false)
            setViewVisibility(R.id.layout_labels, View.GONE)
        }

        val expandedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setTextViewText(R.id.txt_current_speed, formatSpeed(currentSpeed))
            setTextViewText(R.id.txt_max_speed, formatSpeed(maxSpeed))
            setProgressBar(R.id.speed_progress, 100, progress, false)
            setViewVisibility(R.id.layout_labels, View.VISIBLE)
        }

        notificationBuilder.setCustomContentView(collapsedRemoteViews)
        notificationBuilder.setCustomBigContentView(expandedRemoteViews)
        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
    }
}
