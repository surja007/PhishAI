package com.phishai.detector.ml

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GeminiAnalyzer(private val apiKey: String) {
    
    private val model = GenerativeModel(
        modelName = "gemini-2.5-pro-latest",
        apiKey = apiKey,
        generationConfig = generationConfig {
            temperature = 0.3f
            topK = 40
            topP = 0.95f
            maxOutputTokens = 2048
        }
    )
    
    suspend fun analyzeIntent(
        sender: String,
        subject: String?,
        content: String
    ): String = withContext(Dispatchers.IO) {
        try {
            val prompt = buildPrompt(sender, subject, content)
            val response = model.generateContent(prompt)
            response.text ?: "Unable to analyze intent."
        } catch (e: Exception) {
            "Error analyzing with Gemini: ${e.message}"
        }
    }
    
    suspend fun explainThreat(
        message: String,
        detectedIssues: String
    ): String = withContext(Dispatchers.IO) {
        try {
            val prompt = """
                As a cybersecurity expert, explain why this message is dangerous:
                
                Message: $message
                
                Detected Issues: $detectedIssues
                
                Provide a clear, concise explanation (2-3 sentences) that a non-technical user can understand.
                Focus on the specific threats and what could happen if they interact with this message.
            """.trimIndent()
            
            val response = model.generateContent(prompt)
            response.text ?: "Unable to explain threat."
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }
    
    suspend fun suggestAction(riskLevel: String, context: String): String = 
        withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    A message has been classified as: $riskLevel
                    Context: $context
                    
                    Provide 2-3 specific, actionable recommendations for the user.
                    Be concise and practical.
                """.trimIndent()
                
                val response = model.generateContent(prompt)
                response.text ?: "Delete the message and do not click any links."
            } catch (e: Exception) {
                "Error: ${e.message}"
            }
        }
    
    private fun buildPrompt(sender: String, subject: String?, content: String): String {
        return """
            Analyze this message for phishing indicators and intent:
            
            From: $sender
            Subject: ${subject ?: "N/A"}
            Content: $content
            
            Provide:
            1. Primary intent (1 sentence)
            2. Credibility assessment (1 sentence)
            3. Key red flags if any (bullet points)
            4. Overall risk assessment (Safe/Suspicious/Phishing)
            
            Be concise and direct.
        """.trimIndent()
    }
}
