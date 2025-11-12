package com.phishai.detector.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualInputScreen(
    onBack: () -> Unit,
    onAnalyze: (String, String?, String) -> Unit
) {
    var sender by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manual Analysis") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Paste any message to analyze for phishing",
                style = MaterialTheme.typography.bodyLarge
            )
            
            OutlinedTextField(
                value = sender,
                onValueChange = { sender = it },
                label = { Text("Sender (Email/Phone)") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Person, null) }
            )
            
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Subject, null) }
            )
            
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Message Content") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                minLines = 10,
                maxLines = 20
            )
            
            Button(
                onClick = {
                    if (sender.isNotBlank() && content.isNotBlank()) {
                        onAnalyze(
                            sender,
                            subject.ifBlank { null },
                            content
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = sender.isNotBlank() && content.isNotBlank()
            ) {
                Icon(Icons.Default.Search, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze Message")
            }
        }
    }
}
