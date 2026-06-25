package com.rudrapatel67.netspeedmonitor

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SpeedTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var collectJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        
        // Listen to service running state and update Tile UI accordingly
        collectJob = serviceScope.launch {
            SpeedMonitorService.isRunning.collect { running ->
                updateTile(running)
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        collectJob?.cancel()
        collectJob = null
    }

    override fun onClick() {
        super.onClick()
        
        val running = SpeedMonitorService.isRunning.value
        val intent = Intent(this, SpeedMonitorService::class.java)
        
        if (running) {
            stopService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
    }

    private fun updateTile(running: Boolean) {
        val tile = qsTile ?: return
        
        tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Net Speed"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (running) "Monitoring" else "Off"
        }
        
        tile.updateTile()
    }
}
