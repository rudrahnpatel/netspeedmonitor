package com.rudrapatel67.netspeedmonitor.ui.settings

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudrapatel67.netspeedmonitor.NotificationPainter
import com.rudrapatel67.netspeedmonitor.SpeedMonitorService
import com.rudrapatel67.netspeedmonitor.data.GlobalSpeedUnit
import com.rudrapatel67.netspeedmonitor.data.NotificationStyle
import com.rudrapatel67.netspeedmonitor.data.PreferenceManager
import com.rudrapatel67.netspeedmonitor.data.SpeedDisplayMode
import java.util.LinkedList

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferenceManager = remember { PreferenceManager.getInstance(context) }

    val notificationStyle by preferenceManager.notificationStyle.collectAsStateWithLifecycle()
    val speedDisplayMode by preferenceManager.speedDisplayMode.collectAsStateWithLifecycle()
    val selectedSpeedUnit by preferenceManager.globalSpeedUnit.collectAsStateWithLifecycle()
    val isAmoled by preferenceManager.isAmoled.collectAsStateWithLifecycle()

    val isRunning by SpeedMonitorService.isRunning.collectAsStateWithLifecycle()
    val downloadSpeed by SpeedMonitorService.downloadSpeed.collectAsStateWithLifecycle()
    val uploadSpeed by SpeedMonitorService.uploadSpeed.collectAsStateWithLifecycle()
    val maxDownloadSpeed by SpeedMonitorService.maxDownloadSpeed.collectAsStateWithLifecycle()
    val maxUploadSpeed by SpeedMonitorService.maxUploadSpeed.collectAsStateWithLifecycle()

    val previewDownHistory = remember {
        LinkedList<Long>().apply {
            repeat(30) { add((Math.random() * (maxDownloadSpeed.coerceAtLeast(102400L))).toLong()) }
        }
    }
    val previewUpHistory = remember {
        LinkedList<Long>().apply {
            repeat(30) { add((Math.random() * (maxUploadSpeed.coerceAtLeast(102400L))).toLong()) }
        }
    }

    LaunchedEffect(downloadSpeed, uploadSpeed) {
        if (isRunning) {
            previewDownHistory.add(downloadSpeed)
            if (previewDownHistory.size > 30) previewDownHistory.removeFirst()

            previewUpHistory.add(uploadSpeed)
            if (previewUpHistory.size > 30) previewUpHistory.removeFirst()
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header with Back Button (Title: Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Settings",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 2. Speed Units Section
            GlobalSpeedUnitSection(
                selectedUnit = selectedSpeedUnit,
                onUnitSelected = { preferenceManager.setGlobalSpeedUnit(it) }
            )

            // 3. Style & Preview Section
            NotificationPreviewCard(
                isRunning = isRunning,
                downloadSpeed = downloadSpeed,
                uploadSpeed = uploadSpeed,
                maxDownloadSpeed = maxDownloadSpeed,
                maxUploadSpeed = maxUploadSpeed,
                downHistory = previewDownHistory,
                upHistory = previewUpHistory,
                selectedStyle = notificationStyle,
                selectedDisplayMode = speedDisplayMode,
                selectedSpeedUnit = selectedSpeedUnit,
                onStyleSelected = { preferenceManager.setNotificationStyle(it) },
                onDisplayModeSelected = { preferenceManager.setSpeedDisplayMode(it) }
            )

            // 4. AMOLED Dark Theme Section
            AmoledThemeSection(
                isAmoled = isAmoled,
                onAmoledToggled = { preferenceManager.setIsAmoled(it) }
            )
        }
    }
}

@Composable
fun GlobalSpeedUnitSection(
    selectedUnit: GlobalSpeedUnit,
    onUnitSelected: (GlobalSpeedUnit) -> Unit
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
            Column {
                Text(
                    text = "Speed Units",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select speed unit for notification drawer and main screen gauge",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlobalSpeedUnit.entries.forEach { unit ->
                    val isSelected = unit == selectedUnit
                    val containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

                    Surface(
                        onClick = { onUnitSelected(unit) },
                        shape = CircleShape,
                        color = containerColor,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = unit.displayName,
                                color = contentColor,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AmoledThemeSection(
    isAmoled: Boolean,
    onAmoledToggled: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "AMOLED Dark Theme",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pure pitch black background for OLED screens",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            Switch(
                checked = isAmoled,
                onCheckedChange = onAmoledToggled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

@Composable
fun NotificationPreviewCard(
    isRunning: Boolean,
    downloadSpeed: Long,
    uploadSpeed: Long,
    maxDownloadSpeed: Long,
    maxUploadSpeed: Long,
    downHistory: List<Long>,
    upHistory: List<Long>,
    selectedStyle: NotificationStyle,
    selectedDisplayMode: SpeedDisplayMode,
    selectedSpeedUnit: GlobalSpeedUnit,
    onStyleSelected: (NotificationStyle) -> Unit,
    onDisplayModeSelected: (SpeedDisplayMode) -> Unit
) {
    val context = LocalContext.current
    val preferenceManager = remember { PreferenceManager.getInstance(context) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Style & Preview",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            // Style section
            Text(
                text = "Style",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            PillSegmentedSelector(
                selectedStyle = selectedStyle,
                onStyleSelected = onStyleSelected
            )

            // Speed section
            Text(
                text = "Speed",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            SpeedDisplayModeSelector(
                selectedMode = selectedDisplayMode,
                onModeSelected = onDisplayModeSelected
            )

            // Live rendered bitmap
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF101216))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                val previewBitmap = remember(selectedStyle, selectedDisplayMode, selectedSpeedUnit, downloadSpeed, uploadSpeed, isRunning, downHistory, upHistory, preferenceManager.themeColor.value, preferenceManager.themeStyle.value) {
                    val dSpeed = if (isRunning) downloadSpeed else 73728L
                    val uSpeed = if (isRunning) uploadSpeed else 262144L
                    val mDSpeed = if (isRunning && maxDownloadSpeed > 0L) maxDownloadSpeed else 1048576L
                    val mUSpeed = if (isRunning && maxUploadSpeed > 0L) maxUploadSpeed else 524288L

                    val accentArgb = preferenceManager.getNotificationAccentArgb()

                    NotificationPainter.createNotificationBitmap(
                        style = selectedStyle,
                        speedDisplayMode = selectedDisplayMode,
                        globalSpeedUnit = selectedSpeedUnit,
                        downSpeed = dSpeed,
                        upSpeed = uSpeed,
                        maxDownSpeed = mDSpeed,
                        maxUpSpeed = mUSpeed,
                        downHistory = if (isRunning && downHistory.isNotEmpty()) downHistory else listOf(20000L, 50000L, 73728L, 40000L, 60000L, 73728L),
                        upHistory = if (isRunning && upHistory.isNotEmpty()) upHistory else listOf(100000L, 150000L, 262144L, 200000L, 240000L, 262144L),
                        width = 800,
                        height = 180,
                        accentArgb = accentArgb,
                        isExpanded = true
                    )
                }

                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Notification Preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(800f / 180f),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            }
        }
    }
}

@Composable
fun PillSegmentedSelector(
    selectedStyle: NotificationStyle,
    onStyleSelected: (NotificationStyle) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NotificationStyle.entries.forEach { style ->
            val isSelected = style == selectedStyle
            val containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                Color.Transparent
            }
            val contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                onClick = { onStyleSelected(style) },
                shape = CircleShape,
                color = containerColor,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = style.displayName,
                        color = contentColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedDisplayModeSelector(
    selectedMode: SpeedDisplayMode,
    onModeSelected: (SpeedDisplayMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SpeedDisplayMode.entries.forEach { mode ->
            val isSelected = mode == selectedMode
            val containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                Color.Transparent
            }
            val contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                onClick = { onModeSelected(mode) },
                shape = CircleShape,
                color = containerColor,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = mode.displayName,
                        color = contentColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
