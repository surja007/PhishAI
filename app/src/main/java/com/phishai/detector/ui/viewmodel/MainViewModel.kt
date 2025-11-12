package com.phishai.detector.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.phishai.detector.data.database.PhishAIDatabase
import com.phishai.detector.data.model.AnalysisResult
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.MessageType
import com.phishai.detector.data.model.RiskLevel
import com.phishai.detector.data.repository.MessageRepository
import com.phishai.detector.data.service.EmailData
import com.phishai.detector.data.service.GmailService
import com.phishai.detector.data.service.SmsData
import com.phishai.detector.data.service.SmsService
import com.phishai.detector.ml.GeminiAnalyzer
import com.phishai.detector.ml.PhishingDetector
import com.phishai.detector.voice.VoiceAssistant
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = PhishAIDatabase.getDatabase(application)
    private val repository = MessageRepository(database.messageDao())
    private val trustedSenderRepository = com.phishai.detector.data.repository.TrustedSenderRepository(database.trustedSenderDao())
    private val detector = PhishingDetector(application)
    private val smsService = SmsService(application)
    val gmailService = GmailService(application)
    val voiceAssistant = VoiceAssistant(application)
    private val reportGenerator = com.phishai.detector.utils.ReportGenerator(application)
    
    private val geminiAnalyzer = GeminiAnalyzer("AIzaSyAIZjHAaozWjHCtv4-pPV2aHvB0y-SJjjo")
    
    private val allMessages = repository.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val messages = allMessages
    
    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing
    
    private val _currentAnalysis = MutableStateFlow<AnalysisResult?>(null)
    val currentAnalysis: StateFlow<AnalysisResult?> = _currentAnalysis
    
    private val _selectedMessage = MutableStateFlow<MessageEntity?>(null)
    val selectedMessage: StateFlow<MessageEntity?> = _selectedMessage
    
    private val _scanProgress = MutableStateFlow<ScanProgress?>(null)
    val scanProgress: StateFlow<ScanProgress?> = _scanProgress
    
    private val _filterType = MutableStateFlow<FilterType>(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType
    
    val filteredMessages = combine(allMessages, _filterType) { messages, filter ->
        when (filter) {
            FilterType.ALL -> messages
            FilterType.SAFE -> messages.filter { it.riskLevel == RiskLevel.SAFE }
            FilterType.SUSPICIOUS -> messages.filter { it.riskLevel == RiskLevel.SUSPICIOUS }
            FilterType.PHISHING -> messages.filter { it.riskLevel == RiskLevel.PHISHING }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val trustedSenders = trustedSenderRepository.getAllTrustedSenders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    fun analyzeMessage(sender: String, subject: String?, content: String, type: MessageType) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            
            try {
                // Check whitelist/blacklist
                val isWhitelisted = trustedSenderRepository.isWhitelisted(sender)
                val isBlacklisted = trustedSenderRepository.isBlacklisted(sender)
                
                // Local ML analysis
                var result = detector.analyzeMessage(sender, subject, content)
                
                // Override based on whitelist/blacklist
                result = when {
                    isWhitelisted -> result.copy(
                        riskLevel = RiskLevel.SAFE,
                        explanation = "✅ Trusted sender (whitelisted). ${result.explanation}"
                    )
                    isBlacklisted -> result.copy(
                        riskLevel = RiskLevel.PHISHING,
                        confidence = 1.0f,
                        explanation = "❌ Known malicious sender (blacklisted). ${result.explanation}"
                    )
                    else -> result
                }
                
                _currentAnalysis.value = result
                
                // Store in database
                val message = MessageEntity(
                    sender = sender,
                    subject = subject,
                    content = content,
                    messageType = type,
                    riskLevel = result.riskLevel,
                    confidence = result.confidence,
                    timestamp = System.currentTimeMillis(),
                    analyzed = true,
                    flaggedKeywords = result.flaggedKeywords.joinToString(","),
                    suspiciousLinks = result.suspiciousLinks.joinToString(","),
                    aiExplanation = result.explanation
                )
                repository.insertMessage(message)
                
                // Voice alert
                if (result.riskLevel != RiskLevel.SAFE) {
                    voiceAssistant.speakAlert(result.riskLevel.name, content)
                }
                
                // Enhanced Gemini analysis (optional)
                enhanceWithGemini(message.id, sender, subject, content)
                
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isAnalyzing.value = false
            }
        }
    }
    
    private fun enhanceWithGemini(messageId: Long, sender: String, subject: String?, content: String) {
        viewModelScope.launch {
            try {
                val intentAnalysis = geminiAnalyzer.analyzeIntent(sender, subject, content)
                
                // Update message with Gemini insights
                val message = repository.getMessageById(messageId)
                message?.let {
                    val updated = it.copy(
                        aiExplanation = "${it.aiExplanation}\n\nGemini Analysis:\n$intentAnalysis"
                    )
                    repository.updateMessage(updated)
                }
            } catch (e: Exception) {
                // Gemini analysis failed, continue with local analysis
            }
        }
    }
    
    fun fetchSmsMessages() {
        viewModelScope.launch {
            try {
                val smsList = smsService.fetchRecentSms(50)
                smsList.forEach { sms ->
                    analyzeMessage(sms.sender, null, sms.body, MessageType.SMS)
                }
            } catch (e: Exception) {
                // Handle permission or other errors
            }
        }
    }
    
    fun fetchEmails(fetchAll: Boolean = true) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                android.util.Log.d("PhishAI", "Starting email fetch, fetchAll: $fetchAll")
                
                val emails = if (fetchAll) {
                    gmailService.fetchAllInboxEmails()
                } else {
                    gmailService.fetchRecentEmails(100)
                }
                
                android.util.Log.d("PhishAI", "Fetched ${emails.size} emails")
                
                if (emails.isEmpty()) {
                    voiceAssistant.speak("No emails found in inbox")
                    return@launch
                }
                
                _scanProgress.value = ScanProgress(0, emails.size, "Starting scan...")
                
                emails.forEachIndexed { index, email ->
                    _scanProgress.value = ScanProgress(
                        index + 1,
                        emails.size,
                        "Analyzing: ${email.from}"
                    )
                    analyzeMessage(email.from, email.subject, email.body, MessageType.EMAIL)
                }
                
                _scanProgress.value = null
                voiceAssistant.speak("Imported and analyzed ${emails.size} emails from inbox")
            } catch (e: Exception) {
                android.util.Log.e("PhishAI", "Error in fetchEmails", e)
                voiceAssistant.speak("Failed to import emails: ${e.message}")
            } finally {
                _isAnalyzing.value = false
                _scanProgress.value = null
            }
        }
    }
    
    fun selectMessage(message: MessageEntity) {
        _selectedMessage.value = message
    }
    
    fun explainThreat(message: MessageEntity) {
        viewModelScope.launch {
            try {
                val explanation = geminiAnalyzer.explainThreat(
                    message.content,
                    message.flaggedKeywords ?: ""
                )
                voiceAssistant.speak(explanation)
            } catch (e: Exception) {
                voiceAssistant.speak("Unable to explain threat at this time.")
            }
        }
    }
    
    fun processVoiceCommand(command: String) {
        val voiceCommand = voiceAssistant.processVoiceCommand(command)
        when (voiceCommand) {
            com.phishai.detector.voice.VoiceCommand.CHECK_SAFETY -> {
                _selectedMessage.value?.let {
                    voiceAssistant.speakAlert(it.riskLevel.name, it.content)
                }
            }
            com.phishai.detector.voice.VoiceCommand.EXPLAIN_THREAT -> {
                _selectedMessage.value?.let { explainThreat(it) }
            }
            else -> {
                voiceAssistant.speak("Command not recognized. Try saying scan, check safety, or explain.")
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        voiceAssistant.shutdown()
    }
    
    fun setFilter(filter: FilterType) {
        _filterType.value = filter
    }
    
    fun startBackgroundScanning() {
        com.phishai.detector.data.service.BackgroundScanService.start(getApplication())
    }
    
    fun stopBackgroundScanning() {
        com.phishai.detector.data.service.BackgroundScanService.stop(getApplication())
    }
    
    fun addToWhitelist(identifier: String, name: String) {
        viewModelScope.launch {
            val sender = com.phishai.detector.data.model.TrustedSender(
                identifier = identifier,
                name = name,
                type = com.phishai.detector.data.model.SenderType.WHITELIST
            )
            trustedSenderRepository.addSender(sender)
            voiceAssistant.speak("$name added to whitelist")
        }
    }
    
    fun addToBlacklist(identifier: String, name: String) {
        viewModelScope.launch {
            val sender = com.phishai.detector.data.model.TrustedSender(
                identifier = identifier,
                name = name,
                type = com.phishai.detector.data.model.SenderType.BLACKLIST
            )
            trustedSenderRepository.addSender(sender)
            voiceAssistant.speak("$name added to blacklist")
        }
    }
    
    fun removeTrustedSender(sender: com.phishai.detector.data.model.TrustedSender) {
        viewModelScope.launch {
            trustedSenderRepository.removeSender(sender)
        }
    }
    
    fun exportReport(format: ReportFormat) {
        viewModelScope.launch {
            try {
                val threats = allMessages.value.filter { 
                    it.riskLevel == RiskLevel.PHISHING || it.riskLevel == RiskLevel.SUSPICIOUS 
                }
                
                val file = when (format) {
                    ReportFormat.CSV -> reportGenerator.generateCSVReport(threats)
                    ReportFormat.TEXT -> reportGenerator.generateTextReport(threats)
                }
                
                if (file != null) {
                    voiceAssistant.speak("Report exported to Downloads folder")
                } else {
                    voiceAssistant.speak("Failed to export report")
                }
            } catch (e: Exception) {
                voiceAssistant.speak("Error exporting report")
            }
        }
    }
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery
    
    private val linkAnalyzer = com.phishai.detector.ml.EnhancedLinkAnalyzer()
    private val notificationHelper = com.phishai.detector.utils.NotificationHelper(application)
    
    val searchResults = combine(allMessages, _searchQuery) { messages, query ->
        if (query.isBlank()) {
            emptyList()
        } else {
            messages.filter { message ->
                message.sender.contains(query, ignoreCase = true) ||
                message.subject?.contains(query, ignoreCase = true) == true ||
                message.content.contains(query, ignoreCase = true) ||
                message.flaggedKeywords?.contains(query, ignoreCase = true) == true
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val statistics = allMessages.map { messages ->
        calculateStatistics(messages)
    }.stateIn(
        viewModelScope,
        SharingStarted.Lazily,
        com.phishai.detector.data.model.MessageStatistics(
            totalMessages = 0,
            safeCount = 0,
            suspiciousCount = 0,
            phishingCount = 0,
            weeklyTrend = emptyList(),
            topThreats = emptyList(),
            riskByType = emptyMap()
        )
    )
    
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    fun analyzeManualInput(sender: String, subject: String?, content: String) {
        analyzeMessage(sender, subject, content, MessageType.EMAIL)
    }
    
    suspend fun analyzeLinkEnhanced(url: String): com.phishai.detector.ml.LinkAnalysisResult {
        return linkAnalyzer.analyzeLink(url)
    }
    
    private fun calculateStatistics(
        messages: List<MessageEntity>
    ): com.phishai.detector.data.model.MessageStatistics {
        val safeCount = messages.count { it.riskLevel == RiskLevel.SAFE }
        val suspiciousCount = messages.count { it.riskLevel == RiskLevel.SUSPICIOUS }
        val phishingCount = messages.count { it.riskLevel == RiskLevel.PHISHING }
        
        // Calculate weekly trend (last 4 weeks)
        val now = System.currentTimeMillis()
        val weekInMillis = 7 * 24 * 60 * 60 * 1000L
        val weeklyTrend = (0..3).map { weekOffset ->
            val weekStart = now - ((weekOffset + 1) * weekInMillis)
            val weekEnd = now - (weekOffset * weekInMillis)
            
            val weekMessages = messages.filter { it.timestamp in weekStart..weekEnd }
            
            com.phishai.detector.data.model.WeeklyData(
                weekLabel = "Week ${4 - weekOffset}",
                phishingCount = weekMessages.count { it.riskLevel == RiskLevel.PHISHING },
                suspiciousCount = weekMessages.count { it.riskLevel == RiskLevel.SUSPICIOUS },
                timestamp = weekStart
            )
        }.reversed()
        
        // Top threat patterns
        val keywordCounts = mutableMapOf<String, Int>()
        messages.filter { it.riskLevel != RiskLevel.SAFE }
            .forEach { message ->
                message.flaggedKeywords?.split(",")?.forEach { keyword ->
                    if (keyword.isNotBlank()) {
                        keywordCounts[keyword.trim()] = keywordCounts.getOrDefault(keyword.trim(), 0) + 1
                    }
                }
            }
        
        val topThreats = keywordCounts.entries
            .sortedByDescending { it.value }
            .take(10)
            .map { (keyword, count) ->
                com.phishai.detector.data.model.ThreatPattern(
                    keyword = keyword,
                    count = count,
                    riskLevel = RiskLevel.PHISHING
                )
            }
        
        // Risk by type
        val riskByType = MessageType.values().associateWith { type ->
            val typeMessages = messages.filter { it.messageType == type }
            com.phishai.detector.data.model.RiskDistribution(
                safe = typeMessages.count { it.riskLevel == RiskLevel.SAFE },
                suspicious = typeMessages.count { it.riskLevel == RiskLevel.SUSPICIOUS },
                phishing = typeMessages.count { it.riskLevel == RiskLevel.PHISHING }
            )
        }
        
        return com.phishai.detector.data.model.MessageStatistics(
            totalMessages = messages.size,
            safeCount = safeCount,
            suspiciousCount = suspiciousCount,
            phishingCount = phishingCount,
            weeklyTrend = weeklyTrend,
            topThreats = topThreats,
            riskByType = riskByType
        )
    }
}

data class ScanProgress(
    val current: Int,
    val total: Int,
    val currentItem: String
)

enum class FilterType {
    ALL, SAFE, SUSPICIOUS, PHISHING
}

enum class ReportFormat {
    CSV, TEXT
}
