package com.phishai.detector

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.phishai.detector.ui.navigation.PhishAINavigation
import com.phishai.detector.ui.theme.PhishAITheme
import com.phishai.detector.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    
    private val viewModel: MainViewModel by viewModels()
    
    private val gmailSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.result
                android.util.Log.d("PhishAI", "Gmail sign-in successful: ${account.email}")
                viewModel.gmailService.initializeService(account)
                // Automatically fetch all inbox emails after successful sign-in
                viewModel.fetchEmails(fetchAll = true)
            } catch (e: Exception) {
                android.util.Log.e("PhishAI", "Gmail sign-in error", e)
                viewModel.voiceAssistant.speak("Failed to sign in to Gmail: ${e.message}")
            }
        } else {
            android.util.Log.w("PhishAI", "Gmail sign-in cancelled or failed: $result")
            viewModel.voiceAssistant.speak("Gmail sign-in was cancelled")
        }
    }
    
    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            PhishAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val permissionsState = rememberMultiplePermissionsState(
                        permissions = buildList {
                            add(Manifest.permission.READ_SMS)
                            add(Manifest.permission.RECEIVE_SMS)
                            add(Manifest.permission.RECORD_AUDIO)
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.P) {
                                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            }
                        }
                    )
                    
                    LaunchedEffect(Unit) {
                        if (!permissionsState.allPermissionsGranted) {
                            permissionsState.launchMultiplePermissionRequest()
                        }
                    }
                    
                    LaunchedEffect(Unit) {
                        // Start background scanning service
                        viewModel.startBackgroundScanning()
                    }
                    
                    PhishAINavigation(
                        viewModel = viewModel,
                        onRequestSmsPermission = {
                            permissionsState.launchMultiplePermissionRequest()
                        },
                        onRequestGmailAccess = {
                            val signInIntent = GoogleSignIn.getClient(
                                this@MainActivity,
                                viewModel.gmailService.getSignInOptions()
                            ).signInIntent
                            gmailSignInLauncher.launch(signInIntent)
                        },
                        onRequestStoragePermission = {
                            permissionsState.launchMultiplePermissionRequest()
                        }
                    )
                }
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        viewModel.voiceAssistant.shutdown()
    }
}
