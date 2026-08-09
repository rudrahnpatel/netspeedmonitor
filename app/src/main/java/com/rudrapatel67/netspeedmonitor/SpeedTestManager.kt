package com.rudrapatel67.netspeedmonitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import com.rudrapatel67.netspeedmonitor.data.NetworkType
import com.rudrapatel67.netspeedmonitor.data.SpeedTestHistoryRepository
import com.rudrapatel67.netspeedmonitor.data.SpeedTestRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

enum class DownloadSize(val label: String, val bytes: Long) {
    MB_10("10 MB", 10_000_000L),
    MB_25("25 MB", 25_000_000L),
    MB_50("50 MB", 50_000_000L),
    MB_100("100 MB", 100_000_000L),
    MB_250("250 MB", 250_000_000L)
}

sealed class SpeedTestState {
    object Idle : SpeedTestState()
    object Running : SpeedTestState()
    data class Done(val peakSpeedFormatted: String) : SpeedTestState()
    data class Error(val message: String) : SpeedTestState()
}

object SpeedTestManager {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var activeJob: Job? = null

    private val _state = MutableStateFlow<SpeedTestState>(SpeedTestState.Idle)
    val state: StateFlow<SpeedTestState> = _state.asStateFlow()

    private val _currentTestSpeed = MutableStateFlow(0L)
    val currentTestSpeed: StateFlow<Long> = _currentTestSpeed.asStateFlow()

    private val _maxTestSpeed = MutableStateFlow(0L)
    val maxTestSpeed: StateFlow<Long> = _maxTestSpeed.asStateFlow()

    private const val MAX_SINGLE_CHUNK_BYTES = 50_000_000L

    fun startTest(context: Context, downloadSize: DownloadSize) {
        if (_state.value is SpeedTestState.Running) return

        activeJob = scope.launch {
            _state.value = SpeedTestState.Running
            _currentTestSpeed.value = 0L
            _maxTestSpeed.value = 0L

            var testPeakSpeed = 0L
            val collectorJob = scope.launch {
                SpeedMonitorService.downloadSpeed.collect { speed ->
                    if (speed > testPeakSpeed) {
                        testPeakSpeed = speed
                    }
                }
            }

            val startTime = System.currentTimeMillis()
            var totalBytesDownloaded = 0L

            try {
                var bytesRemaining = downloadSize.bytes
                val buffer = ByteArray(131_072) // 128 KB buffer

                while (bytesRemaining > 0) {
                    val requestBytes = minOf(bytesRemaining, MAX_SINGLE_CHUNK_BYTES)
                    val url = URL("https://speed.cloudflare.com/__down?bytes=$requestBytes")
                    val connection = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 10_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "NetSpeedMonitor/1.0")
                    }
                    connection.connect()

                    if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                        connection.disconnect()
                        throw Exception("Server returned HTTP ${connection.responseCode}")
                    }

                    val inputStream: InputStream = connection.inputStream
                    try {
                        var bytesRead: Int
                        var sampleBytes = 0L
                        var lastSampleTime = System.currentTimeMillis()

                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            totalBytesDownloaded += bytesRead
                            sampleBytes += bytesRead
                            val now = System.currentTimeMillis()
                            val elapsed = now - lastSampleTime
                            if (elapsed >= 250) {
                                val sampleSpeed = (sampleBytes * 1000) / elapsed
                                _currentTestSpeed.value = sampleSpeed
                                if (sampleSpeed > testPeakSpeed) {
                                    testPeakSpeed = sampleSpeed
                                    _maxTestSpeed.value = testPeakSpeed
                                }
                                sampleBytes = 0L
                                lastSampleTime = now
                            }
                        }
                    } finally {
                        inputStream.close()
                        connection.disconnect()
                    }

                    bytesRemaining -= requestBytes
                }

                // Allow final SpeedMonitorService 1-second polling cycle to complete
                delay(1200)
                collectorJob.cancel()

                val totalTimeMs = maxOf(System.currentTimeMillis() - startTime, 1L)
                val averageSpeed = (totalBytesDownloaded * 1000) / totalTimeMs
                val finalPeak = maxOf(testPeakSpeed, averageSpeed)
                _currentTestSpeed.value = 0L
                _maxTestSpeed.value = finalPeak

                val peakFormatted = SpeedMonitorService.formatSpeed(finalPeak)

                // Save record with exact test peak speed
                val record = SpeedTestRecord(
                    id = UUID.randomUUID().toString(),
                    timestamp = System.currentTimeMillis(),
                    networkType = getNetworkType(context),
                    networkName = getNetworkName(context),
                    peakSpeedBytesPerSec = finalPeak,
                    downloadSizeMb = (downloadSize.bytes / 1_000_000).toInt()
                )
                SpeedTestHistoryRepository.getInstance(context).addRecord(record)

                withContext(Dispatchers.Main) {
                    _state.value = SpeedTestState.Done(peakFormatted)
                }

            } catch (e: CancellationException) {
                collectorJob.cancel()
                _currentTestSpeed.value = 0L
                _maxTestSpeed.value = 0L
                withContext(Dispatchers.Main) {
                    _state.value = SpeedTestState.Idle
                }
            } catch (e: Exception) {
                collectorJob.cancel()
                _currentTestSpeed.value = 0L
                _maxTestSpeed.value = 0L
                val msg = when {
                    e.message?.contains("timeout", ignoreCase = true) == true -> "Connection timed out"
                    e.message?.contains("Unable to resolve", ignoreCase = true) == true -> "No internet connection"
                    else -> e.message ?: "Network error"
                }
                withContext(Dispatchers.Main) {
                    _state.value = SpeedTestState.Error(msg)
                }
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
        _state.value = SpeedTestState.Idle
        _currentTestSpeed.value = 0L
        _maxTestSpeed.value = 0L
    }

    fun resetToIdle() {
        _state.value = SpeedTestState.Idle
        _currentTestSpeed.value = 0L
        _maxTestSpeed.value = 0L
    }

    private fun getNetworkType(context: Context): NetworkType {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return NetworkType.UNKNOWN
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkType.UNKNOWN
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkType.CELLULAR
            else -> NetworkType.UNKNOWN
        }
    }

    @Suppress("DEPRECATION")
    private fun getNetworkName(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return "Unknown Network"
        val caps = cm.getNetworkCapabilities(network) ?: return "Unknown Network"

        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                try {
                    var ssid: String? = null
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val wifiInfo = caps.transportInfo as? WifiInfo
                        ssid = wifiInfo?.ssid?.removeSurrounding("\"")
                    }
                    if (ssid.isNullOrBlank() || ssid == "<unknown ssid>") {
                        val wifiManager =
                            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                        ssid = wifiManager.connectionInfo?.ssid?.removeSurrounding("\"")
                    }
                    ssid?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "WiFi Network"
                } catch (e: Exception) {
                    "WiFi Network"
                }
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                try {
                    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                    tm.networkOperatorName.takeIf { it.isNotBlank() } ?: "Cellular"
                } catch (e: Exception) {
                    "Cellular"
                }
            }
            else -> "Unknown Network"
        }
    }
}
