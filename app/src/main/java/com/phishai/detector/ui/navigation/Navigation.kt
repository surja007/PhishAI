package com.phishai.detector.ui.navigation

import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.phishai.detector.ui.screens.DashboardScreen
import com.phishai.detector.ui.screens.DetailScreen
import com.phishai.detector.ui.viewmodel.MainViewModel

@Composable
fun PhishAINavigation(
    viewModel: MainViewModel,
    onRequestSmsPermission: () -> Unit,
    onRequestGmailAccess: () -> Unit,
    onRequestStoragePermission: () -> Unit
) {
    val navController = rememberNavController()
    val messages by viewModel.filteredMessages.collectAsState()
    val selectedMessage by viewModel.selectedMessage.collectAsState()
    val isListening by viewModel.voiceAssistant.isListening.collectAsState()
    val recognizedText by viewModel.voiceAssistant.recognizedText.collectAsState()
    val scanProgress by viewModel.scanProgress.collectAsState()
    val filterType by viewModel.filterType.collectAsState()
    val trustedSenders by viewModel.trustedSenders.collectAsState()
    
    // Process voice commands
    LaunchedEffect(recognizedText) {
        if (recognizedText.isNotEmpty()) {
            viewModel.processVoiceCommand(recognizedText)
        }
    }
    
    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            DashboardScreen(
                messages = messages,
                onMessageClick = { message ->
                    viewModel.selectMessage(message)
                    navController.navigate("detail")
                },
                onScanSms = {
                    onRequestSmsPermission()
                    viewModel.fetchSmsMessages()
                },
                onScanEmail = {
                    onRequestGmailAccess()
                },
                onVoiceCommand = {
                    if (isListening) {
                        viewModel.voiceAssistant.stopListening()
                    } else {
                        viewModel.voiceAssistant.startListening()
                    }
                },
                scanProgress = scanProgress,
                filterType = filterType,
                onFilterChange = { viewModel.setFilter(it) },
                onExportReport = {
                    onRequestStoragePermission()
                    viewModel.exportReport(com.phishai.detector.ui.viewmodel.ReportFormat.TEXT)
                },
                onManageWhitelist = {
                    navController.navigate("whitelist")
                },
                onSearch = {
                    navController.navigate("search")
                },
                onStatistics = {
                    navController.navigate("statistics")
                },
                onManualInput = {
                    navController.navigate("manual_input")
                }
            )
        }
        
        composable("detail") {
            selectedMessage?.let { message ->
                DetailScreen(
                    message = message,
                    onBack = { navController.popBackStack() },
                    onExplainThreat = {
                        viewModel.explainThreat(message)
                    },
                    onVoiceQuery = {
                        if (isListening) {
                            viewModel.voiceAssistant.stopListening()
                        } else {
                            viewModel.voiceAssistant.startListening()
                        }
                    },
                    onAddToWhitelist = {
                        viewModel.addToWhitelist(message.sender, message.sender)
                    },
                    onAddToBlacklist = {
                        viewModel.addToBlacklist(message.sender, message.sender)
                    }
                )
            }
        }
        
        composable("whitelist") {
            com.phishai.detector.ui.screens.WhitelistScreen(
                trustedSenders = trustedSenders,
                onBack = { navController.popBackStack() },
                onAddWhitelist = { id, name ->
                    viewModel.addToWhitelist(id, name)
                },
                onAddBlacklist = { id, name ->
                    viewModel.addToBlacklist(id, name)
                },
                onRemove = { sender ->
                    viewModel.removeTrustedSender(sender)
                }
            )
        }
        
        composable("search") {
            val searchQuery by viewModel.searchQuery.collectAsState()
            val searchResults by viewModel.searchResults.collectAsState()
            
            com.phishai.detector.ui.screens.SearchScreen(
                searchQuery = searchQuery,
                searchResults = searchResults,
                onSearchQueryChange = { viewModel.setSearchQuery(it) },
                onMessageClick = { message ->
                    viewModel.selectMessage(message)
                    navController.navigate("detail")
                },
                onBack = { navController.popBackStack() }
            )
        }
        
        composable("statistics") {
            val stats by viewModel.statistics.collectAsState()
            
            com.phishai.detector.ui.screens.StatisticsScreen(
                statistics = stats,
                onBack = { navController.popBackStack() }
            )
        }
        
        composable("manual_input") {
            com.phishai.detector.ui.screens.ManualInputScreen(
                onBack = { navController.popBackStack() },
                onAnalyze = { sender, subject, content ->
                    viewModel.analyzeManualInput(sender, subject, content)
                    navController.popBackStack()
                }
            )
        }
    }
}
