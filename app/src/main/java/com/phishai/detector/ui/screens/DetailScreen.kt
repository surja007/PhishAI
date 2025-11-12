package com.phishai.detector.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel
import com.phishai.detector.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    message: MessageEntity,
    onBack: () -> Unit,
    onExplainThreat: () -> Unit,
    onVoiceQuery: () -> Unit,
    onAddToWhitelist: () -> Unit = {},
    onAddToBlacklist: () -> Unit = {}
) {
    val context = LocalContext.current
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Message Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onVoiceQuery) {
                        Icon(Icons.Default.Mic, "Voice Query")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Risk Level Banner
            RiskBanner(message.riskLevel, message.confidence)
            
            // Sender Info
            InfoCard(
                title = "Sender",
                content = message.sender,
                icon = Icons.Default.Person
            )
            
            // Subject (if email)
            if (message.subject != null) {
                InfoCard(
                    title = "Subject",
                    content = message.subject,
                    icon = Icons.Default.Subject
                )
            }
            
            // Message Content
            InfoCard(
                title = "Content",
                content = message.content,
                icon = Icons.Default.Message
            )
            
            // AI Analysis
            if (message.aiExplanation != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "AI Analysis",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            message.aiExplanation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            
            // Flagged Keywords
            if (!message.flaggedKeywords.isNullOrEmpty()) {
                KeywordChips(message.flaggedKeywords.split(","))
            }
            
            // Suspicious Links
            if (!message.suspiciousLinks.isNullOrEmpty()) {
                val links = message.suspiciousLinks.split(",")
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Link,
                                contentDescription = null,
                                tint = PhishingRed
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Suspicious Links",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        links.forEach { link ->
                            TextButton(
                                onClick = {
                                    // Open in Chrome Custom Tab
                                    val builder = CustomTabsIntent.Builder()
                                    val customTabsIntent = builder.build()
                                    customTabsIntent.launchUrl(context, Uri.parse(link))
                                }
                            ) {
                                Text(link, color = PhishingRed)
                            }
                        }
                    }
                }
            }
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddToWhitelist,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Whitelist")
                }
                OutlinedButton(
                    onClick = onAddToBlacklist,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Blacklist")
                }
            }
            
            if (message.riskLevel != RiskLevel.SAFE) {
                Button(
                    onClick = onExplainThreat,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Info, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Explain Why This is Dangerous")
                }
            }
        }
    }
}

@Composable
fun RiskBanner(riskLevel: RiskLevel, confidence: Float) {
    val (color, icon, text) = when (riskLevel) {
        RiskLevel.SAFE -> Triple(SafeGreen, Icons.Default.CheckCircle, "✅ Safe")
        RiskLevel.SUSPICIOUS -> Triple(SuspiciousOrange, Icons.Default.Warning, "⚠️ Suspicious")
        RiskLevel.PHISHING -> Triple(PhishingRed, Icons.Default.Dangerous, "❌ Phishing")
    }
    
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = color
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }
            Text(
                "${(confidence * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
    }
}

@Composable
fun InfoCard(title: String, content: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                content,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun KeywordChips(keywords: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Flagged Keywords",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                keywords.take(6).forEach { keyword ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PhishingRedLight
                    ) {
                        Text(
                            keyword,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = PhishingRed
                        )
                    }
                }
            }
        }
    }
}
