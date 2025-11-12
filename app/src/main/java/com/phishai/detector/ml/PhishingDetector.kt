package com.phishai.detector.ml

import android.content.Context
import com.phishai.detector.data.model.AnalysisResult
import com.phishai.detector.data.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.regex.Pattern

class PhishingDetector(private val context: Context) {
    
    private val linkAnalyzer = EnhancedLinkAnalyzer()
    
    private val phishingKeywords = listOf(
        "urgent", "verify", "suspended", "confirm", "account", "password",
        "click here", "act now", "limited time", "winner", "prize",
        "congratulations", "claim", "refund", "tax", "irs", "bank",
        "paypal", "amazon", "apple", "microsoft", "security alert",
        "unusual activity", "locked", "expire", "update payment"
    )
    
    private val urlPattern = Pattern.compile(
        "(?:(?:https?|ftp)://)?[\\w/\\-?=%.]+\\.[\\w/\\-&?=%.]+"
    )
    
    suspend fun analyzeMessage(
        sender: String,
        subject: String?,
        content: String
    ): AnalysisResult = withContext(Dispatchers.Default) {
        
        val text = "${subject ?: ""} $content".lowercase()
        
        // Keyword analysis
        val flaggedKeywords = phishingKeywords.filter { text.contains(it) }
        
        // Link extraction and enhanced analysis
        val links = extractLinks(content)
        val linkAnalysisResults = links.map { link ->
            try {
                linkAnalyzer.analyzeLink(link)
            } catch (e: Exception) {
                null
            }
        }.filterNotNull()
        
        val suspiciousLinks = linkAnalysisResults.filter { !it.isSafe }.map { it.url }
        
        // Sender analysis
        val suspiciousSender = analyzeSender(sender)
        
        // Calculate risk score with enhanced link analysis
        val linkRiskScore = linkAnalysisResults.maxOfOrNull { it.riskScore } ?: 0f
        
        val riskScore = calculateRiskScore(
            flaggedKeywords.size,
            suspiciousLinks.size,
            suspiciousSender,
            text,
            linkRiskScore
        )
        
        val riskLevel = when {
            riskScore >= 0.7f -> RiskLevel.PHISHING
            riskScore >= 0.4f -> RiskLevel.SUSPICIOUS
            else -> RiskLevel.SAFE
        }
        
        val explanation = buildExplanation(
            riskLevel,
            flaggedKeywords,
            suspiciousLinks,
            suspiciousSender
        )
        
        AnalysisResult(
            riskLevel = riskLevel,
            confidence = riskScore,
            flaggedKeywords = flaggedKeywords,
            suspiciousLinks = suspiciousLinks,
            explanation = explanation
        )
    }
    
    private fun extractLinks(text: String): List<String> {
        val matcher = urlPattern.matcher(text)
        val links = mutableListOf<String>()
        while (matcher.find()) {
            links.add(matcher.group())
        }
        return links
    }
    
    private fun isSuspiciousLink(url: String): Boolean {
        val suspicious = listOf(
            "bit.ly", "tinyurl", "goo.gl", "ow.ly", // URL shorteners
            ".tk", ".ml", ".ga", ".cf", ".gq", // Free domains
            "login", "verify", "secure", "account", "update"
        )
        
        val lowerUrl = url.lowercase()
        return suspicious.any { lowerUrl.contains(it) } ||
                lowerUrl.count { it == '.' } > 3 || // Too many subdomains
                lowerUrl.contains("@") || // Username in URL
                lowerUrl.matches(Regex(".*\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}.*")) // IP address
    }
    
    private fun analyzeSender(sender: String): Boolean {
        val lowerSender = sender.lowercase()
        return lowerSender.contains("noreply") ||
                lowerSender.contains("no-reply") ||
                !lowerSender.contains("@") ||
                lowerSender.matches(Regex(".*\\d{5,}.*")) // Many numbers
    }
    
    private fun calculateRiskScore(
        keywordCount: Int,
        suspiciousLinkCount: Int,
        suspiciousSender: Boolean,
        text: String,
        linkRiskScore: Float
    ): Float {
        var score = 0f
        
        // Keyword weight
        score += (keywordCount * 0.1f).coerceAtMost(0.4f)
        
        // Enhanced link analysis weight
        score += linkRiskScore * 0.4f
        
        // Basic link count weight
        score += (suspiciousLinkCount * 0.1f).coerceAtMost(0.2f)
        
        // Sender weight
        if (suspiciousSender) score += 0.2f
        
        // Urgency patterns
        if (text.contains("urgent") || text.contains("immediately")) score += 0.1f
        if (text.contains("click") && text.contains("now")) score += 0.1f
        
        return score.coerceIn(0f, 1f)
    }
    
    private fun buildExplanation(
        riskLevel: RiskLevel,
        keywords: List<String>,
        links: List<String>,
        suspiciousSender: Boolean
    ): String {
        return buildString {
            when (riskLevel) {
                RiskLevel.SAFE -> append("✅ This message appears safe. ")
                RiskLevel.SUSPICIOUS -> append("⚠️ This message shows suspicious patterns. ")
                RiskLevel.PHISHING -> append("❌ This message is likely a phishing attempt. ")
            }
            
            if (keywords.isNotEmpty()) {
                append("Flagged keywords: ${keywords.take(5).joinToString(", ")}. ")
            }
            
            if (links.isNotEmpty()) {
                append("${links.size} suspicious link(s) detected. ")
            }
            
            if (suspiciousSender) {
                append("Sender appears suspicious. ")
            }
            
            append("Always verify sender identity before taking action.")
        }
    }
}
