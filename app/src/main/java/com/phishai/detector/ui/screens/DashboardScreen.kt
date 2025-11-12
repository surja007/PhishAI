package com.phishai.detector.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel
import com.phishai.detector.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    messages: List<MessageEntity>,
    onMessageClick: (MessageEntity) -> Unit,
    onScanSms: () -> Unit,
    onScanEmail: () -> Unit,
    onVoiceCommand: () -> Unit,
    scanProgress: com.phishai.detector.ui.viewmodel.ScanProgress? = null,
    filterType: com.phishai.detector.ui.viewmodel.FilterType = com.phishai.detector.ui.viewmodel.FilterType.ALL,
    onFilterChange: (com.phishai.detector.ui.viewmodel.FilterType) -> Unit = {},
    onExportReport: () -> Unit = {},
    onManageWhitelist: () -> Unit = {},
    onSearch: () -> Unit = {},
    onStatistics: () -> Unit = {},
    onManualInput: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PhishAI Dashboard") },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, "Search")
                    }
                    IconButton(onClick = onStatistics) {
                        Icon(Icons.Default.BarChart, "Statistics")
                    }
                    IconButton(onClick = onExportReport) {
                        Icon(Icons.Default.Download, "Export Report")
                    }
                    IconButton(onClick = onManageWhitelist) {
                        Icon(Icons.Default.Shield, "Manage Lists")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = onManualInput,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Icon(Icons.Default.Edit, "Manual Input")
                }
                SmallFloatingActionButton(
                    onClick = onVoiceCommand,
                    containerColor = MaterialTheme.colorScheme.secondary
                ) {
                    Icon(Icons.Default.Mic, "Voice Command")
                }
                SmallFloatingActionButton(
                    onClick = onScanSms,
                    containerColor = MaterialTheme.colorScheme.tertiary
                ) {
                    Icon(Icons.Default.Message, "Scan SMS")
                }
                FloatingActionButton(
                    onClick = onScanEmail
                ) {
                    Icon(Icons.Default.Email, "Scan Email")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Scan Progress
            scanProgress?.let {
                ScanProgressBar(it)
            }
            
            // Stats Summary
            StatsCard(messages)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Filter Tabs
            FilterTabs(filterType, onFilterChange)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Messages List
            if (messages.isEmpty()) {
                EmptyState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { message ->
                        MessageCard(
                            message = message,
                            onClick = { onMessageClick(message) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatsCard(messages: List<MessageEntity>) {
    val safeCount = messages.count { it.riskLevel == RiskLevel.SAFE }
    val suspiciousCount = messages.count { it.riskLevel == RiskLevel.SUSPICIOUS }
    val phishingCount = messages.count { it.riskLevel == RiskLevel.PHISHING }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem("Safe", safeCount, SafeGreen)
            StatItem("Suspicious", suspiciousCount, SuspiciousOrange)
            StatItem("Phishing", phishingCount, PhishingRed)
        }
    }
}

@Composable
fun StatItem(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun MessageCard(message: MessageEntity, onClick: () -> Unit) {
    val (backgroundColor, iconColor) = when (message.riskLevel) {
        RiskLevel.SAFE -> SafeGreenLight to SafeGreen
        RiskLevel.SUSPICIOUS -> SuspiciousOrangeLight to SuspiciousOrange
        RiskLevel.PHISHING -> PhishingRedLight to PhishingRed
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Risk Indicator
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(iconColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (message.riskLevel) {
                        RiskLevel.SAFE -> Icons.Default.CheckCircle
                        RiskLevel.SUSPICIOUS -> Icons.Default.Warning
                        RiskLevel.PHISHING -> Icons.Default.Dangerous
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Message Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = message.sender,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                if (message.subject != null) {
                    Text(
                        text = message.subject,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = formatTimestamp(message.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Confidence Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconColor.copy(alpha = 0.2f)
            ) {
                Text(
                    text = "${(message.confidence * 100).toInt()}%",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = iconColor
                )
            }
        }
    }
}

@Composable
fun EmptyState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No messages scanned yet",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Tap the buttons below to scan SMS or Email",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}


@Composable
fun ScanProgressBar(progress: com.phishai.detector.ui.viewmodel.ScanProgress) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Scanning...",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "${progress.current}/${progress.total}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = progress.current.toFloat() / progress.total.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                progress.currentItem,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FilterTabs(
    selectedFilter: com.phishai.detector.ui.viewmodel.FilterType,
    onFilterChange: (com.phishai.detector.ui.viewmodel.FilterType) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = selectedFilter.ordinal,
        modifier = Modifier.fillMaxWidth(),
        edgePadding = 16.dp
    ) {
        com.phishai.detector.ui.viewmodel.FilterType.values().forEach { filter ->
            Tab(
                selected = selectedFilter == filter,
                onClick = { onFilterChange(filter) },
                text = {
                    Text(
                        when (filter) {
                            com.phishai.detector.ui.viewmodel.FilterType.ALL -> "All"
                            com.phishai.detector.ui.viewmodel.FilterType.SAFE -> "✅ Safe"
                            com.phishai.detector.ui.viewmodel.FilterType.SUSPICIOUS -> "⚠️ Suspicious"
                            com.phishai.detector.ui.viewmodel.FilterType.PHISHING -> "❌ Phishing"
                        }
                    )
                }
            )
        }
    }
}
