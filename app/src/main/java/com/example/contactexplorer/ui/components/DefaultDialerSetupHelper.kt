/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.contactexplorer.feature.calling.DefaultDialerDeniedReason
import com.example.contactexplorer.feature.calling.DefaultDialerManager

/**
 * Shared state holder and action coordinator for requesting the Default Phone App role,
 * surviving configuration changes and guiding users through Android 13+ Restricted Settings.
 */
@Stable
class DefaultDialerCoordinator internal constructor(
    val isDefaultDialer: Boolean,
    private val onRequest: () -> Unit,
    private val onOpenAppSettings: () -> Unit,
    private val onOpenDefaultApps: () -> Unit
) {
    fun requestDefaultDialer() = onRequest()
    fun openAppSettings() = onOpenAppSettings()
    fun openDefaultAppsSettings() = onOpenDefaultApps()
}

/**
 * Remembers a [DefaultDialerCoordinator] that handles role requests, lifecycle ON_RESUME sync,
 * Restricted Settings detection, and renders the guided recovery dialog when needed.
 */
@Composable
fun rememberDefaultDialerCoordinator(
    onStatusChanged: (Boolean) -> Unit = {}
): DefaultDialerCoordinator {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDefaultDialer by rememberSaveable {
        mutableStateOf(DefaultDialerManager.isDefaultDialer(context))
    }
    var deniedReasonName by rememberSaveable { mutableStateOf<String?>(null) }
    var returnedFromAppSettings by rememberSaveable { mutableStateOf(false) }
    var showUnavailableDialog by rememberSaveable { mutableStateOf(false) }

    val syncStatus: (Boolean) -> Unit = { showGrantedToast ->
        val nowDefault = DefaultDialerManager.isDefaultDialer(context)
        val becameDefault = !isDefaultDialer && nowDefault
        isDefaultDialer = nowDefault
        if (nowDefault) {
            deniedReasonName = null
            returnedFromAppSettings = false
            showUnavailableDialog = false
            if (showGrantedToast && becameDefault) {
                Toast.makeText(context, "Contact Explorer is now your Default Phone App", Toast.LENGTH_SHORT).show()
            }
        }
        onStatusChanged(nowDefault)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncStatus(true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val nowDefault = DefaultDialerManager.isDefaultDialer(context)
        isDefaultDialer = nowDefault
        onStatusChanged(nowDefault)
        if (nowDefault) {
            deniedReasonName = null
            returnedFromAppSettings = false
            Toast.makeText(context, "Contact Explorer set as Default Phone App", Toast.LENGTH_SHORT).show()
        } else {
            returnedFromAppSettings = false
            deniedReasonName = DefaultDialerManager.resolveDeniedOutcome(context).name
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        syncStatus(true)
    }

    val launchRoleRequest: () -> Unit = {
        if (DefaultDialerManager.isDefaultDialer(context)) {
            syncStatus(false)
        } else {
            val intent = DefaultDialerManager.createDefaultDialerIntent(context)
            if (intent != null) {
                runCatching { roleLauncher.launch(intent) }
                    .onFailure {
                        deniedReasonName = DefaultDialerManager.resolveDeniedOutcome(context).name
                    }
            } else if (!DefaultDialerManager.isDialerRoleAvailable(context)) {
                showUnavailableDialog = true
            } else {
                deniedReasonName = DefaultDialerManager.resolveDeniedOutcome(context).name
            }
        }
    }

    val launchAppSettings: () -> Unit = {
        returnedFromAppSettings = true
        launchSettingsWithFallbacks(
            context = context,
            launcher = settingsLauncher,
            intents = listOf(
                DefaultDialerManager.createAppInfoIntent(context),
                DefaultDialerManager.createDefaultAppsSettingsIntent(),
                DefaultDialerManager.createGeneralSettingsIntent()
            )
        )
    }

    val launchDefaultApps: () -> Unit = {
        launchSettingsWithFallbacks(
            context = context,
            launcher = settingsLauncher,
            intents = listOf(
                DefaultDialerManager.createDefaultAppsSettingsIntent(),
                DefaultDialerManager.createAppInfoIntent(context),
                DefaultDialerManager.createGeneralSettingsIntent()
            )
        )
    }

    val activeDeniedReason = deniedReasonName?.let { name ->
        runCatching { DefaultDialerDeniedReason.valueOf(name) }.getOrNull()
    }

    if (activeDeniedReason != null && !isDefaultDialer) {
        DefaultDialerRecoveryDialog(
            reason = activeDeniedReason,
            returnedFromAppSettings = returnedFromAppSettings,
            onOpenAppSettings = launchAppSettings,
            onOpenDefaultApps = launchDefaultApps,
            onRetryRequest = {
                deniedReasonName = null
                launchRoleRequest()
            },
            onDismiss = {
                deniedReasonName = null
                returnedFromAppSettings = false
            }
        )
    }

    if (showUnavailableDialog) {
        AlertDialog(
            onDismissRequest = { showUnavailableDialog = false },
            icon = { Icon(Icons.Default.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Phone Role Unavailable", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This device or user profile does not allow replacing the system Phone app. " +
                        "You can still record calls anytime using the Quick Settings 'Record Call' tile or the Mic button in Recordings."
                )
            },
            confirmButton = {
                TextButton(onClick = { showUnavailableDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    return remember(isDefaultDialer) {
        DefaultDialerCoordinator(
            isDefaultDialer = isDefaultDialer,
            onRequest = launchRoleRequest,
            onOpenAppSettings = launchAppSettings,
            onOpenDefaultApps = launchDefaultApps
        )
    }
}

private fun launchSettingsWithFallbacks(
    context: Context,
    launcher: ActivityResultLauncher<Intent>,
    intents: List<Intent>
) {
    for (intent in intents) {
        val launched = runCatching {
            launcher.launch(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
    Toast.makeText(context, "Unable to open Android Settings screen", Toast.LENGTH_SHORT).show()
}

@Composable
private fun DefaultDialerRecoveryDialog(
    reason: DefaultDialerDeniedReason,
    returnedFromAppSettings: Boolean,
    onOpenAppSettings: () -> Unit,
    onOpenDefaultApps: () -> Unit,
    onRetryRequest: () -> Unit,
    onDismiss: () -> Unit
) {
    val isRestricted = reason == DefaultDialerDeniedReason.RESTRICTED_SIDELOAD

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isRestricted) Icons.Default.Security else Icons.Default.Call,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = when {
                    isRestricted && returnedFromAppSettings -> "Ready to Set Default Phone App?"
                    isRestricted -> "Allow Restricted Settings"
                    else -> "Default Phone App Not Set"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isRestricted) {
                    Text(
                        text = if (returnedFromAppSettings) {
                            "If you turned on 'Allow restricted settings', tap 'Try Set Default Now' below. Otherwise open App Settings again:"
                        } else {
                            "Android blocks manually installed (sideloaded) apps from becoming the Default Phone App until Restricted Settings are allowed:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NumberedStepRow(1, "Tap 'Open App Settings' below")
                            NumberedStepRow(2, "Tap ⋮ (top-right) → Allow restricted settings")
                            NumberedStepRow(3, "Return here and tap 'Try Set Default'")
                        }
                    }

                    Text(
                        text = "Note: Some Android 15 devices hide ⋮ for file-manager APKs; installing via USB (adb) or Play Store avoids this block. You can also record anytime via the Quick Settings 'Record Call' tile.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Contact Explorer was not set as the Default Phone App. You can retry the prompt, choose it in System Default Apps, or use the Quick Settings 'Record Call' tile without changing your dialer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isRestricted && returnedFromAppSettings) {
                    Button(
                        onClick = onRetryRequest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Try Set Default Now", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open App Settings Again")
                    }
                } else if (isRestricted) {
                    Button(
                        onClick = onOpenAppSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open App Settings", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onRetryRequest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try Set Default")
                    }
                } else {
                    Button(
                        onClick = onRetryRequest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try Again", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenDefaultApps,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open System Default Apps")
                    }
                }
            }
        },
        confirmButton = {
            if (isRestricted) {
                TextButton(onClick = onOpenDefaultApps) {
                    Text("Default Apps")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun NumberedStepRow(step: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}
