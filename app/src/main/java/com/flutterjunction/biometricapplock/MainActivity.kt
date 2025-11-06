package com.flutterjunction.biometricapplock


import android.os.Bundle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private lateinit var prefs: AppLockPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = AppLockPrefs(this)

        setContent {
            AppLockTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppLockScreen(prefs)
                }
            }
        }
    }
}



@Composable
fun AppLockScreen(prefs: AppLockPrefs) {
    val context = LocalActivity.current as FragmentActivity
    val isAppLockEnabled by prefs.isAppLockEnabled.collectAsState(initial = false)
    var isAuthenticated by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, isAppLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (isAppLockEnabled && !isAuthenticated && BiometricUtil.canAuthenticate(
                            context
                        )
                    ) {
                        BiometricUtil.showPrompt(
                            context,
                            onSuccess = { isAuthenticated = true },
                            onFailure = { isAuthenticated = false }
                        )
                    }
                }

                Lifecycle.Event.ON_PAUSE -> {
                    // Reset auth every time leaving app
                    isAuthenticated = false
                }

                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!isAuthenticated && isAppLockEnabled) {
        LockedScreen()
    } else {
        UnlockedScreen(isAppLockEnabled = isAppLockEnabled, prefs = prefs)
    }
}


@Composable
fun LockedScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(80.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "App Locked",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text("Authenticate to continue", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun UnlockedScreen(isAppLockEnabled: Boolean, prefs: AppLockPrefs) {
    val context = LocalActivity.current as FragmentActivity
    val scope = rememberCoroutineScope()
    var toggleState by remember { mutableStateOf(isAppLockEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (toggleState) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(20.dp))
        Text(
            "App Lock",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (toggleState)
                "Your app is protected by biometric/PIN unlock."
            else
                "Enable App Lock to add biometric protection.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(20.dp))
        Switch(
            checked = toggleState,
            onCheckedChange = { newValue ->

                if (!newValue) {
                    if (BiometricUtil.canAuthenticate(context)) {
                        BiometricUtil.showPrompt(
                            context,
                            title = "Confirm to disable App Lock",
                            subtitle = "Authenticate to turn off App Lock",
                            onSuccess = {
                                toggleState = false
                                scope.launch { prefs.setAppLockEnabled(false) }
                            },
                            onFailure = { /* Leave ON */ }
                        )
                    } else {
                        toggleState = false
                        scope.launch { prefs.setAppLockEnabled(false) }
                    }
                } else {

                    if (BiometricUtil.canAuthenticate(context)) {
                        BiometricUtil.showPrompt(
                            context,
                            title = "Confirm to Lock App ",
                            subtitle = "Authenticate to turn on App Lock",
                            onSuccess = {
                                toggleState = true
                                scope.launch { prefs.setAppLockEnabled(true) }
                            },
                            onFailure = { /* Leave ON */ }
                        )
                    } else {
                        toggleState = false
                        scope.launch { prefs.setAppLockEnabled(false) }
                    }
                }
            }
        )

    }
}

