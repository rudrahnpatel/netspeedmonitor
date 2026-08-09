package com.rudrapatel67.netspeedmonitor.ui.main

import android.Manifest
import android.app.StatusBarManager
import com.rudrapatel67.netspeedmonitor.R
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudrapatel67.netspeedmonitor.DownloadSize
import com.rudrapatel67.netspeedmonitor.SpeedMonitorService
import com.rudrapatel67.netspeedmonitor.SpeedTileService
import com.rudrapatel67.netspeedmonitor.SpeedTestManager
import com.rudrapatel67.netspeedmonitor.SpeedTestState
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val preferenceManager = remember { com.rudrapatel67.netspeedmonitor.data.PreferenceManager.getInstance(context) }
    val globalSpeedUnit by preferenceManager.globalSpeedUnit.collectAsStateWithLifecycle()

    // Collect service states reactively
    val isRunning by SpeedMonitorService.isRunning.collectAsStateWithLifecycle()
    val downloadSpeed by SpeedMonitorService.downloadSpeed.collectAsStateWithLifecycle()
    val uploadSpeed by SpeedMonitorService.uploadSpeed.collectAsStateWithLifecycle()
    val currentSpeed by SpeedMonitorService.currentSpeed.collectAsStateWithLifecycle()
    val maxSpeed by SpeedMonitorService.maxSpeed.collectAsStateWithLifecycle()

    // Collect speed test states
    val testState by SpeedTestManager.state.collectAsStateWithLifecycle()
    val testSpeed by SpeedTestManager.currentTestSpeed.collectAsStateWithLifecycle()
    val testMaxSpeed by SpeedTestManager.maxTestSpeed.collectAsStateWithLifecycle()

    val isTesting = testState is SpeedTestState.Running || testState is SpeedTestState.Done
    val effectiveIsActive = isRunning || isTesting
    val effectiveCurrentSpeed = if (isTesting && !isRunning) testSpeed else if (isTesting && isRunning) maxOf(currentSpeed, testSpeed) else currentSpeed
    val effectiveMaxSpeed = if (isTesting && !isRunning) testMaxSpeed else maxSpeed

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

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar with Settings Icon in top left
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "NetSpeed Monitor",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Dynamic Circular Speed Gauge
            SpeedGauge(
                downloadSpeed = downloadSpeed,
                uploadSpeed = uploadSpeed,
                currentSpeed = effectiveCurrentSpeed,
                maxSpeed = effectiveMaxSpeed,
                isRunning = effectiveIsActive,
                isTesting = isTesting,
                globalSpeedUnit = globalSpeedUnit
            )

            // Speed Test Button Row
            SpeedTestButtonRow(
                isServiceRunning = isRunning,
                onNavigateToHistory = onNavigateToHistory
            )

            // Real-time Status Card
            StatusControlCard(
                isRunning = isRunning,
                downloadSpeedFormatted = SpeedMonitorService.formatSpeed(downloadSpeed, globalSpeedUnit),
                uploadSpeedFormatted = SpeedMonitorService.formatSpeed(uploadSpeed, globalSpeedUnit),
                currentSpeedFormatted = SpeedMonitorService.formatSpeed(currentSpeed, globalSpeedUnit),
                maxSpeedFormatted = SpeedMonitorService.formatSpeed(maxSpeed, globalSpeedUnit),
                onToggleService = {
                    val intent = Intent(context, SpeedMonitorService::class.java)
                    if (isRunning) {
                        context.stopService(intent)
                    } else {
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
    downloadSpeed: Long,
    uploadSpeed: Long,
    currentSpeed: Long,
    maxSpeed: Long,
    isRunning: Boolean,
    isTesting: Boolean = false,
    globalSpeedUnit: com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit = com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit.BYTES,
    modifier: Modifier = Modifier
) {
    // Calculate animated speed pointer position
    val targetRatio = if (isRunning && maxSpeed > 0L) {
        (currentSpeed.toFloat() / maxSpeed.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
        label = "gaugeRatioAnimation"
    )

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val activeSecondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .size(240.dp)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Draw Arc Gauge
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

            // Foreground Active Arc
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
                text = when {
                    isTesting -> "TEST SPEED"
                    isRunning -> "CURRENT SPEED"
                    else -> "MONITOR SERVICE"
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )

            Text(
                text = if (isRunning) SpeedMonitorService.formatSpeed(currentSpeed, globalSpeedUnit) else "INACTIVE",
                color = if (isRunning) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Text(
                text = if (isRunning) "Max: ${SpeedMonitorService.formatSpeed(maxSpeed, globalSpeedUnit)}" else "Toggle switch to begin",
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
    downloadSpeedFormatted: String,
    uploadSpeedFormatted: String,
    currentSpeedFormatted: String,
    maxSpeedFormatted: String,
    onToggleService: () -> Unit
) {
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
                        text = "Download",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isRunning) downloadSpeedFormatted else "0.0 KB/s",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Upload",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isRunning) uploadSpeedFormatted else "0.0 KB/s",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Session Max",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = if (isRunning) maxSpeedFormatted else "0.0 KB/s",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestButtonRow(
    isServiceRunning: Boolean,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val testState by SpeedTestManager.state.collectAsStateWithLifecycle()
    var selectedSize by remember { mutableStateOf(DownloadSize.MB_25) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        SpeedTestManager.startTest(context, selectedSize)
    }

    // Auto-reset Done/Error states back to Idle after 3 seconds
    LaunchedEffect(testState) {
        if (testState is SpeedTestState.Done || testState is SpeedTestState.Error) {
            delay(3000)
            SpeedTestManager.resetToIdle()
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Size Dropdown
        ExposedDropdownMenuBox(
            expanded = dropdownExpanded,
            onExpandedChange = {
                if (testState is SpeedTestState.Idle) {
                    dropdownExpanded = !dropdownExpanded
                }
            },
            modifier = Modifier.width(100.dp)
        ) {
            OutlinedButton(
                onClick = { },
                enabled = testState is SpeedTestState.Idle,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(44.dp)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = selectedSize.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false }
            ) {
                DownloadSize.entries.forEach { size ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = size.label,
                                fontWeight = if (size == selectedSize) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            selectedSize = size
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Main Speed Test Button
        Button(
            onClick = {
                if (testState is SpeedTestState.Running) {
                    SpeedTestManager.cancel()
                } else if (testState is SpeedTestState.Idle) {
                    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                    val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                    val hasLocationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

                    if (isWifi && !hasLocationPermission) {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    } else {
                        SpeedTestManager.startTest(context, selectedSize)
                    }
                }
            },
            enabled = true,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            colors = when (testState) {
                is SpeedTestState.Done -> ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2E7D32),
                    contentColor = Color.White
                )
                is SpeedTestState.Error -> ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
                else -> ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            },
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
        ) {
            when (val state = testState) {
                is SpeedTestState.Idle -> {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Test Speed",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is SpeedTestState.Running -> {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Testing...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "Cancel test",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                is SpeedTestState.Done -> {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Peak: ${state.peakSpeedFormatted}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is SpeedTestState.Error -> {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.message,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // History Icon Button
        IconButton(
            onClick = onNavigateToHistory,
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = "Speed Test History",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

