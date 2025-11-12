package com.phishai.detector.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.phishai.detector.data.model.SenderType
import com.phishai.detector.data.model.TrustedSender

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhitelistScreen(
    trustedSenders: List<TrustedSender>,
    onBack: () -> Unit,
    onAddWhitelist: (String, String) -> Unit,
    onAddBlacklist: (String, String) -> Unit,
    onRemove: (TrustedSender) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trusted Senders") },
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
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, "Add Sender")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("✅ Whitelist") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("❌ Blacklist") }
                )
            }
            
            val filteredSenders = trustedSenders.filter {
                when (selectedTab) {
                    0 -> it.type == SenderType.WHITELIST
                    else -> it.type == SenderType.BLACKLIST
                }
            }
            
            if (filteredSenders.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            if (selectedTab == 0) "No whitelisted senders" else "No blacklisted senders",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSenders) { sender ->
                        TrustedSenderCard(sender, onRemove)
                    }
                }
            }
        }
    }
    
    if (showAddDialog) {
        AddSenderDialog(
            onDismiss = { showAddDialog = false },
            onAddWhitelist = { id, name ->
                onAddWhitelist(id, name)
                showAddDialog = false
            },
            onAddBlacklist = { id, name ->
                onAddBlacklist(id, name)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TrustedSenderCard(sender: TrustedSender, onRemove: (TrustedSender) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (sender.type == SenderType.WHITELIST)
                com.phishai.detector.ui.theme.SafeGreenLight
            else
                com.phishai.detector.ui.theme.PhishingRedLight
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    sender.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    sender.identifier,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { onRemove(sender) }) {
                Icon(Icons.Default.Delete, "Remove")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSenderDialog(
    onDismiss: () -> Unit,
    onAddWhitelist: (String, String) -> Unit,
    onAddBlacklist: (String, String) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Trusted Sender") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("Email or Phone") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        if (identifier.isNotBlank() && name.isNotBlank()) {
                            onAddWhitelist(identifier, name)
                        }
                    }
                ) {
                    Text("✅ Whitelist")
                }
                TextButton(
                    onClick = {
                        if (identifier.isNotBlank() && name.isNotBlank()) {
                            onAddBlacklist(identifier, name)
                        }
                    }
                ) {
                    Text("❌ Blacklist")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
