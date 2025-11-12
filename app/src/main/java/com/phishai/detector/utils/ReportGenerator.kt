package com.phishai.detector.utils

import android.content.Context
import android.os.Environment
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ReportGenerator(private val context: Context) {
    
    suspend fun generateCSVReport(messages: List<MessageEntity>): File? = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    .format(Date())
                val fileName = "PhishAI_Report_$timestamp.csv"
                
                val downloadsDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                val file = File(downloadsDir, fileName)
                
                file.bufferedWriter().use { writer ->
                    // CSV Header
                    writer.write("Timestamp,Sender,Subject,Risk Level,Confidence,Type,Flagged Keywords,Suspicious Links\n")
                    
                    // Data rows
                    messages.forEach { message ->
                        val row = buildString {
                            append("\"${formatTimestamp(message.timestamp)}\",")
                            append("\"${escapeCsv(message.sender)}\",")
                            append("\"${escapeCsv(message.subject ?: "N/A")}\",")
                            append("\"${message.riskLevel}\",")
                            append("\"${(message.confidence * 100).toInt()}%\",")
                            append("\"${message.messageType}\",")
                            append("\"${escapeCsv(message.flaggedKeywords ?: "")}\",")
                            append("\"${escapeCsv(message.suspiciousLinks ?: "")}\"")
                            append("\n")
                        }
                        writer.write(row)
                    }
                }
                
                file
            } catch (e: Exception) {
                null
            }
        }
    
    suspend fun generateTextReport(messages: List<MessageEntity>): File? = 
        withContext(Dispatchers.IO) {
            try {
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                    .format(Date())
                val fileName = "PhishAI_Report_$timestamp.txt"
                
                val downloadsDir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS
                )
                val file = File(downloadsDir, fileName)
                
                file.bufferedWriter().use { writer ->
                    writer.write("=" .repeat(60) + "\n")
                    writer.write("PhishAI Threat Report\n")
                    writer.write("Generated: ${formatTimestamp(System.currentTimeMillis())}\n")
                    writer.write("=" .repeat(60) + "\n\n")
                    
                    // Summary
                    val phishingCount = messages.count { it.riskLevel == RiskLevel.PHISHING }
                    val suspiciousCount = messages.count { it.riskLevel == RiskLevel.SUSPICIOUS }
                    val safeCount = messages.count { it.riskLevel == RiskLevel.SAFE }
                    
                    writer.write("SUMMARY\n")
                    writer.write("-" .repeat(60) + "\n")
                    writer.write("Total Messages Analyzed: ${messages.size}\n")
                    writer.write("Phishing Attempts: $phishingCount\n")
                    writer.write("Suspicious Messages: $suspiciousCount\n")
                    writer.write("Safe Messages: $safeCount\n\n")
                    
                    // Detailed threats
                    val threats = messages.filter { 
                        it.riskLevel == RiskLevel.PHISHING || it.riskLevel == RiskLevel.SUSPICIOUS 
                    }
                    
                    if (threats.isNotEmpty()) {
                        writer.write("DETECTED THREATS\n")
                        writer.write("=" .repeat(60) + "\n\n")
                        
                        threats.forEachIndexed { index, message ->
                            writer.write("${index + 1}. ${message.riskLevel} - ${(message.confidence * 100).toInt()}% Confidence\n")
                            writer.write("   Date: ${formatTimestamp(message.timestamp)}\n")
                            writer.write("   From: ${message.sender}\n")
                            if (message.subject != null) {
                                writer.write("   Subject: ${message.subject}\n")
                            }
                            writer.write("   Type: ${message.messageType}\n")
                            if (!message.flaggedKeywords.isNullOrEmpty()) {
                                writer.write("   Flagged Keywords: ${message.flaggedKeywords}\n")
                            }
                            if (!message.suspiciousLinks.isNullOrEmpty()) {
                                writer.write("   Suspicious Links: ${message.suspiciousLinks}\n")
                            }
                            writer.write("   Analysis: ${message.aiExplanation}\n")
                            writer.write("\n" + "-" .repeat(60) + "\n\n")
                        }
                    }
                    
                    writer.write("\nEnd of Report\n")
                }
                
                file
            } catch (e: Exception) {
                null
            }
        }
    
    private fun escapeCsv(value: String): String {
        return value.replace("\"", "\"\"")
    }
    
    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}
