package com.phishai.detector.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.phishai.detector.data.model.MessageStatistics
import com.phishai.detector.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    statistics: MessageStatistics,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistics & Trends") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overall Summary
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Overall Summary",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBox("Total", statistics.totalMessages, MaterialTheme.colorScheme.primary)
                            StatBox("Safe", statistics.safeCount, SafeGreen)
                            StatBox("Suspicious", statistics.suspiciousCount, SuspiciousOrange)
                            StatBox("Phishing", statistics.phishingCount, PhishingRed)
                        }
                    }
                }
            }
            
            // Weekly Trend
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Weekly Trend",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        statistics.weeklyTrend.forEach { week ->
                            WeeklyTrendItem(week)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
            
            // Top Threats
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = PhishingRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Most Common Threats",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        statistics.topThreats.take(10).forEach { threat ->
                            ThreatPatternItem(threat)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
            
            // Risk by Type
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Risk Distribution by Type",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        statistics.riskByType.forEach { (type, distribution) ->
                            RiskDistributionItem(type.name, distribution)
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
fun WeeklyTrendItem(week: com.phishai.detector.data.model.WeeklyData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            week.weekLabel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = SuspiciousOrange,
                    modifier = Modifier.size(12.dp)
                ) {}
                Spacer(modifier = Modifier.width(4.dp))
                Text("${week.suspiciousCount}", style = MaterialTheme.typography.bodySmall)
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = PhishingRed,
                    modifier = Modifier.size(12.dp)
                ) {}
                Spacer(modifier = Modifier.width(4.dp))
                Text("${week.phishingCount}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun ThreatPatternItem(threat: com.phishai.detector.data.model.ThreatPattern) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PhishingRedLight
            ) {
                Text(
                    threat.keyword,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = PhishingRed
                )
            }
        }
        
        Text(
            "${threat.count} times",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun RiskDistributionItem(
    typeName: String,
    distribution: com.phishai.detector.data.model.RiskDistribution
) {
    Column {
        Text(
            typeName,
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        val total = distribution.safe + distribution.suspicious + distribution.phishing
        if (total > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            ) {
                if (distribution.safe > 0) {
                    Surface(
                        modifier = Modifier
                            .weight(distribution.safe.toFloat())
                            .fillMaxHeight(),
                        color = SafeGreen
                    ) {}
                }
                if (distribution.suspicious > 0) {
                    Surface(
                        modifier = Modifier
                            .weight(distribution.suspicious.toFloat())
                            .fillMaxHeight(),
                        color = SuspiciousOrange
                    ) {}
                }
                if (distribution.phishing > 0) {
                    Surface(
                        modifier = Modifier
                            .weight(distribution.phishing.toFloat())
                            .fillMaxHeight(),
                        color = PhishingRed
                    ) {}
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    "Safe: ${distribution.safe}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Suspicious: ${distribution.suspicious}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Phishing: ${distribution.phishing}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
