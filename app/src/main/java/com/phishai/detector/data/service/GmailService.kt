package com.phishai.detector.data.service

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.gmail.Gmail
import com.google.api.services.gmail.GmailScopes
import com.google.api.services.gmail.model.Message
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Base64

class GmailService(private val context: Context) {
    
    private var gmailService: Gmail? = null
    
    fun getSignInOptions(): GoogleSignInOptions {
        return GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(com.google.android.gms.common.api.Scope(GmailScopes.GMAIL_READONLY))
            .build()
    }
    
    fun initializeService(account: GoogleSignInAccount) {
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            listOf(GmailScopes.GMAIL_READONLY)
        )
        credential.selectedAccount = account.account
        
        gmailService = Gmail.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        )
            .setApplicationName("PhishAI")
            .build()
    }
    
    suspend fun fetchRecentEmails(maxResults: Long = 100): List<EmailData> = 
        withContext(Dispatchers.IO) {
            try {
                val service = gmailService ?: run {
                    android.util.Log.e("PhishAI", "Gmail service not initialized")
                    return@withContext emptyList()
                }
                
                android.util.Log.d("PhishAI", "Fetching recent emails, max: $maxResults")
                
                // Fetch emails from INBOX only
                val listResponse = service.users().messages()
                    .list("me")
                    .setQ("in:inbox") // Only fetch from inbox
                    .setMaxResults(maxResults)
                    .execute()
                
                val messages = listResponse.messages ?: run {
                    android.util.Log.w("PhishAI", "No messages found in inbox")
                    return@withContext emptyList()
                }
                
                android.util.Log.d("PhishAI", "Found ${messages.size} messages")
                
                messages.mapNotNull { messageRef ->
                    try {
                        val message = service.users().messages()
                            .get("me", messageRef.id)
                            .setFormat("full")
                            .execute()
                        
                        parseEmailData(message)
                    } catch (e: Exception) {
                        android.util.Log.e("PhishAI", "Error fetching message ${messageRef.id}", e)
                        null
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PhishAI", "Error fetching emails", e)
                emptyList()
            }
        }
    
    suspend fun fetchAllInboxEmails(): List<EmailData> = 
        withContext(Dispatchers.IO) {
            try {
                val service = gmailService ?: run {
                    android.util.Log.e("PhishAI", "Gmail service not initialized")
                    return@withContext emptyList()
                }
                
                android.util.Log.d("PhishAI", "Fetching all inbox emails")
                val allEmails = mutableListOf<EmailData>()
                var pageToken: String? = null
                var pageCount = 0
                
                do {
                    pageCount++
                    android.util.Log.d("PhishAI", "Fetching page $pageCount")
                    
                    val listRequest = service.users().messages()
                        .list("me")
                        .setQ("in:inbox") // Only inbox emails
                        .setMaxResults(100) // Reduced from 500 for better reliability
                    
                    if (pageToken != null) {
                        listRequest.pageToken = pageToken
                    }
                    
                    val listResponse = listRequest.execute()
                    val messages = listResponse.messages ?: break
                    
                    android.util.Log.d("PhishAI", "Page $pageCount has ${messages.size} messages")
                    
                    // Fetch email details in batches
                    messages.forEach { messageRef ->
                        try {
                            val message = service.users().messages()
                                .get("me", messageRef.id)
                                .setFormat("full")
                                .execute()
                            
                            parseEmailData(message).let { allEmails.add(it) }
                        } catch (e: Exception) {
                            android.util.Log.e("PhishAI", "Error fetching message ${messageRef.id}", e)
                        }
                    }
                    
                    pageToken = listResponse.nextPageToken
                    
                    // Limit to prevent excessive API calls (max 1000 emails)
                    if (allEmails.size >= 1000) {
                        android.util.Log.d("PhishAI", "Reached 1000 email limit")
                        break
                    }
                    
                } while (pageToken != null)
                
                android.util.Log.d("PhishAI", "Total emails fetched: ${allEmails.size}")
                allEmails
            } catch (e: Exception) {
                android.util.Log.e("PhishAI", "Error fetching all emails", e)
                emptyList()
            }
        }
    
    private fun parseEmailData(message: Message): EmailData {
        val headers = message.payload.headers
        val from = headers.find { it.name.equals("From", ignoreCase = true) }?.value ?: "Unknown"
        val subject = headers.find { it.name.equals("Subject", ignoreCase = true) }?.value ?: "No Subject"
        
        val body = extractBody(message)
        
        return EmailData(
            id = message.id,
            from = from,
            subject = subject,
            body = body,
            timestamp = message.internalDate ?: System.currentTimeMillis()
        )
    }
    
    private fun extractBody(message: Message): String {
        return try {
            val parts = message.payload.parts
            if (parts != null && parts.isNotEmpty()) {
                val textPart = parts.find { it.mimeType == "text/plain" }
                    ?: parts.find { it.mimeType == "text/html" }
                    ?: parts[0]
                
                val data = textPart.body.data
                if (data != null) {
                    String(Base64.getDecoder().decode(data))
                } else {
                    ""
                }
            } else {
                val data = message.payload.body.data
                if (data != null) {
                    String(Base64.getDecoder().decode(data))
                } else {
                    ""
                }
            }
        } catch (e: Exception) {
            ""
        }
    }
}

data class EmailData(
    val id: String,
    val from: String,
    val subject: String,
    val body: String,
    val timestamp: Long
)
