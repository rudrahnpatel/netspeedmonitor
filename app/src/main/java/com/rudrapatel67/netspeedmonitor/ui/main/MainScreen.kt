package com.rudrapatel67.netspeedmonitor.ui.main

import android.Manifest
import android.app.StatusBarManager
import com.rudrapatel67.netspeedmonitor.R
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.rudrapatel67.netspeedmonitor.SpeedMonitorService
import com.rudrapatel67.netspeedmonitor.SpeedTileService

@Composable
fun MainScreen(
    onItemClick: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    // Collect service states reactively
    val isRunning by SpeedMonitorService.isRunning.collectAsStateWithLifecycle()
    val currentSpeed by SpeedMonitorService.currentSpeed.collectAsStateWithLifecycle()
    val maxSpeed by SpeedMonitorService.maxSpeed.collectAsStateWithLifecycle()

    // Permission tracking
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    // Scroll state for small screens
    val scrollState = rememberScrollState()

    // Material 3 backgrounds: Using native theme background color
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Title
            Text(
                text = "NetSpeed Monitor",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )

            // Dynamic Circular Speed Gauge
            SpeedGauge(
                currentSpeed = currentSpeed,
                maxSpeed = maxSpeed,
                isRunning = isRunning
            )

            // Real-time Status Card
            StatusControlCard(
                isRunning = isRunning,
                currentSpeedFormatted = SpeedMonitorService.formatSpeed(currentSpeed),
                maxSpeedFormatted = SpeedMonitorService.formatSpeed(maxSpeed),
                onToggleService = {
                    val intent = Intent(context, SpeedMonitorService::class.java)
                    if (isRunning) {
                        context.stopService(intent)
                    } else {
                        // Ensure permission is requested before starting foreground
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ContextCompat.startForegroundService(context, intent)
                        }
                    }
                }
            )

            // Permissions Alert Card (if missing permission)
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRequestCard(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
            }

            // Quick Settings Tile Integration Card
            QuickSettingsTileGuide(context = context)
        }
    }
}

@Composable
fun SpeedGauge(
    currentSpeed: Long,
    maxSpeed: Long,
    isRunning: Boolean,
    modifier: Modifier = Modifier
) {
    // Calculate animated speed pointer position
    val targetRatio = if (isRunning && maxSpeed > 0L) {
        (currentSpeed.toFloat() / maxSpeed.toFloat())
    } else {
        0f
    }
    
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "gaugeRatioAnimation"
    )

    // Using Material 3 colorScheme colors
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val activeSecondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .size(240.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Draw the Arc Gauge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 12.dp.toPx()
            
            // Background Arc (Track)
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Foreground Active Arc (Speed)
            if (isRunning) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            activeColor,
                            activeSecondaryColor,
                            activeColor
                        )
                    ),
                    startAngle = 140f,
                    sweepAngle = animatedRatio * 260f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        // Inner Text Content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isRunning) "CURRENT SPEED" else "MONITOR SERVICE",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            
            Text(
                text = if (isRunning) SpeedMonitorService.formatSpeed(currentSpeed) else "INACTIVE",
                color = if (isRunning) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Text(
                text = if (isRunning) "Max: ${SpeedMonitorService.formatSpeed(maxSpeed)}" else "Toggle switch to begin",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatusControlCard(
    isRunning: Boolean,
    currentSpeedFormatted: String,
    maxSpeedFormatted: String,
    onToggleService: () -> Unit
) {
    // Native Card styling
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Running state green dot, stopped red dot
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) Color(0xFF4CAF50) else Color(0xFFE57373))
                    )
                    Text(
                        text = if (isRunning) "Monitoring Active" else "Monitoring Inactive",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Switch(
                    checked = isRunning,
                    onCheckedChange = { onToggleService() }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Current speed",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isRunning) currentSpeedFormatted else "—",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Session maximum",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isRunning) maxSpeedFormatted else "—",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionRequestCard(
    onRequestPermission: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Warning",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Notification Permission Needed",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Android requires notification permission to display real-time speed in your status drawer.",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Grant Permission", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun QuickSettingsTileGuide(
    context: Context
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Quick Settings Integration",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Toggle speed monitoring instantly from your system's quick settings drawer. To add the tile manually:",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 6.dp)
            ) {
                GuideStep(number = 1, text = "Pull down your Quick Settings panel.")
                GuideStep(number = 2, text = "Tap the edit (pencil) button.")
                GuideStep(number = 3, text = "Drag 'Net Speed' to your active tiles.")
            }

            // Placement API helper for Android 13+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        try {
                            val statusBarManager = context.getSystemService(Context.STATUS_BAR_SERVICE) as StatusBarManager
                            statusBarManager.requestAddTileService(
                                ComponentName(context, SpeedTileService::class.java),
                                "Net Speed",
                                Icon.createWithResource(context, R.drawable.ic_tile_speed),
                                context.mainExecutor
                            ) { _ -> }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Tile Automatically", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GuideStep(number: Int, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$number.",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}
