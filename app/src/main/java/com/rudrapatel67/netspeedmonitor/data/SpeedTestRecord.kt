package com.rudrapatel67.netspeedmonitor.data

import kotlinx.serialization.Serializable

enum class NetworkType(val displayName: String) {
    WIFI("WiFi"),
    CELLULAR("Cellular"),
    UNKNOWN("Unknown")
}

@Serializable
data class SpeedTestRecord(
    val id: String,
    val timestamp: Long,
    val networkType: NetworkType,
    val networkName: String,
    val peakSpeedBytesPerSec: Long,
    val downloadSizeMb: Int
)
