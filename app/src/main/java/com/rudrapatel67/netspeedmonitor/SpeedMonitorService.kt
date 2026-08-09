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
import java.util.LinkedList
import com.rudrapatel67.netspeedmonitor.data.PreferenceManager
import com.rudrapatel67.netspeedmonitor.data.NotificationStyle

class SpeedMonitorService : Service() {

    private val serviceJob = Job()
    private val serviceScope = CoroutineScope(Dispatchers.Default + serviceJob)

    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastTimestamp = 0L

    private val downloadHistory = LinkedList<Long>()
    private val uploadHistory = LinkedList<Long>()
    private val speedHistory = LinkedList<Long>()
    private val MAX_HISTORY_SIZE = 30

    private lateinit var notificationManager: NotificationManager
    private lateinit var notificationBuilder: NotificationCompat.Builder

    companion object {
        private const val CHANNEL_ID = "netspeed_monitor_channel"
        private const val NOTIFICATION_ID = 1001

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        private val _downloadSpeed = MutableStateFlow(0L) // in bytes/sec
        val downloadSpeed = _downloadSpeed.asStateFlow()

        private val _uploadSpeed = MutableStateFlow(0L) // in bytes/sec
        val uploadSpeed = _uploadSpeed.asStateFlow()

        private val _currentSpeed = MutableStateFlow(0L) // total in bytes/sec
        val currentSpeed = _currentSpeed.asStateFlow()

        private val _maxDownloadSpeed = MutableStateFlow(0L) // in bytes/sec
        val maxDownloadSpeed = _maxDownloadSpeed.asStateFlow()

        private val _maxUploadSpeed = MutableStateFlow(0L) // in bytes/sec
        val maxUploadSpeed = _maxUploadSpeed.asStateFlow()

        private val _maxSpeed = MutableStateFlow(0L) // total max in bytes/sec
        val maxSpeed = _maxSpeed.asStateFlow()

        fun formatSpeed(
            bytesPerSecond: Long,
            speedUnit: com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit = com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit.BYTES
        ): String {
            return NotificationPainter.formatSpeed(bytesPerSecond, speedUnit)
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()

        // Reset tracking variables on service startup
        _downloadSpeed.value = 0L
        _uploadSpeed.value = 0L
        _currentSpeed.value = 0L
        _maxDownloadSpeed.value = 0L
        _maxUploadSpeed.value = 0L
        _maxSpeed.value = 0L
        downloadHistory.clear()
        uploadHistory.clear()
        speedHistory.clear()
        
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
        _downloadSpeed.value = 0L
        _uploadSpeed.value = 0L
        _currentSpeed.value = 0L
        _maxDownloadSpeed.value = 0L
        _maxUploadSpeed.value = 0L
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
                description = "Displays live internet download and upload speed in your status drawer."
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

        val style = PreferenceManager.getInstance(this).notificationStyle.value
        val speedDisplayMode = PreferenceManager.getInstance(this).speedDisplayMode.value
        val globalSpeedUnit = PreferenceManager.getInstance(this).globalSpeedUnit.value
        val accentArgb = PreferenceManager.getInstance(this).getNotificationAccentArgb()

        val collapsedBitmap = NotificationPainter.createNotificationBitmap(
            style = style,
            speedDisplayMode = speedDisplayMode,
            globalSpeedUnit = globalSpeedUnit,
            downSpeed = 0L,
            upSpeed = 0L,
            maxDownSpeed = 0L,
            maxUpSpeed = 0L,
            downHistory = emptyList(),
            upHistory = emptyList(),
            width = 800,
            height = 100,
            accentArgb = accentArgb,
            isExpanded = false
        )

        val expandedBitmap = NotificationPainter.createNotificationBitmap(
            style = style,
            speedDisplayMode = speedDisplayMode,
            globalSpeedUnit = globalSpeedUnit,
            downSpeed = 0L,
            upSpeed = 0L,
            maxDownSpeed = 0L,
            maxUpSpeed = 0L,
            downHistory = emptyList(),
            upHistory = emptyList(),
            width = 800,
            height = 180,
            accentArgb = accentArgb,
            isExpanded = true
        )

        val collapsedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setImageViewBitmap(R.id.img_notification_style, collapsedBitmap)
        }
        val expandedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setImageViewBitmap(R.id.img_notification_style, expandedBitmap)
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
            // Stats wrapped around or timestamps invalid; reset anchors
            lastRxBytes = currentRx
            lastTxBytes = currentTx
            lastTimestamp = currentTimestamp
            return
        }

        val downSpeed = (rxDiff * 1000) / timeDiffMs
        val upSpeed = (txDiff * 1000) / timeDiffMs
        val totalSpeed = downSpeed + upSpeed

        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastTimestamp = currentTimestamp

        val currentMaxDown = max(_maxDownloadSpeed.value, downSpeed)
        val currentMaxUp = max(_maxUploadSpeed.value, upSpeed)
        val currentMaxTotal = max(_maxSpeed.value, totalSpeed)

        _downloadSpeed.value = downSpeed
        _uploadSpeed.value = upSpeed
        _currentSpeed.value = totalSpeed

        _maxDownloadSpeed.value = currentMaxDown
        _maxUploadSpeed.value = currentMaxUp
        _maxSpeed.value = currentMaxTotal

        downloadHistory.add(downSpeed)
        if (downloadHistory.size > MAX_HISTORY_SIZE) {
            downloadHistory.removeFirst()
        }

        uploadHistory.add(upSpeed)
        if (uploadHistory.size > MAX_HISTORY_SIZE) {
            uploadHistory.removeFirst()
        }

        speedHistory.add(totalSpeed)
        if (speedHistory.size > MAX_HISTORY_SIZE) {
            speedHistory.removeFirst()
        }

        val style = PreferenceManager.getInstance(this).notificationStyle.value
        val speedDisplayMode = PreferenceManager.getInstance(this).speedDisplayMode.value
        val globalSpeedUnit = PreferenceManager.getInstance(this).globalSpeedUnit.value
        updateNotificationUI(downSpeed, upSpeed, currentMaxDown, currentMaxUp, style, speedDisplayMode, globalSpeedUnit)
    }

    private fun updateNotificationUI(
        downSpeed: Long,
        upSpeed: Long,
        maxDownSpeed: Long,
        maxUpSpeed: Long,
        style: NotificationStyle,
        speedDisplayMode: com.rudrapatel67.netspeedmonitor.data.SpeedDisplayMode,
        globalSpeedUnit: com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit
    ) {
        val accentArgb = PreferenceManager.getInstance(this).getNotificationAccentArgb()

        val collapsedBitmap = NotificationPainter.createNotificationBitmap(
            style = style,
            speedDisplayMode = speedDisplayMode,
            globalSpeedUnit = globalSpeedUnit,
            downSpeed = downSpeed,
            upSpeed = upSpeed,
            maxDownSpeed = maxDownSpeed,
            maxUpSpeed = maxUpSpeed,
            downHistory = downloadHistory,
            upHistory = uploadHistory,
            width = 800,
            height = 100,
            accentArgb = accentArgb,
            isExpanded = false
        )

        val expandedBitmap = NotificationPainter.createNotificationBitmap(
            style = style,
            speedDisplayMode = speedDisplayMode,
            globalSpeedUnit = globalSpeedUnit,
            downSpeed = downSpeed,
            upSpeed = upSpeed,
            maxDownSpeed = maxDownSpeed,
            maxUpSpeed = maxUpSpeed,
            downHistory = downloadHistory,
            upHistory = uploadHistory,
            width = 800,
            height = 180,
            accentArgb = accentArgb,
            isExpanded = true
        )

        val collapsedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setImageViewBitmap(R.id.img_notification_style, collapsedBitmap)
        }
        val expandedRemoteViews = RemoteViews(packageName, R.layout.notification_netspeed).apply {
            setImageViewBitmap(R.id.img_notification_style, expandedBitmap)
        }

        notificationBuilder.setCustomContentView(collapsedRemoteViews)
        notificationBuilder.setCustomBigContentView(expandedRemoteViews)
        notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
    }
}
