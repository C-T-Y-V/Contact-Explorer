/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.feature.calling

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager

/**
 * Result of classifying why a Default Phone App role request did not succeed.
 */
enum class DefaultDialerDeniedReason {
    /** Sideloaded APK on Android 13+ likely blocked by Restricted Settings / Enhanced Confirmation. */
    RESTRICTED_SIDELOAD,
    /** User declined the picker, or device policy/OEM manages the dialer role. */
    USER_DECLINED_OR_MANAGED
}

/**
 * Snapshot of the app's install source for Restricted Settings diagnostics.
 */
data class InstallSourceDiagnostics(
    val isLikelySideloaded: Boolean,
    val installerPackage: String?,
    val packageSource: Int?
)

/**
 * Enterprise Default Dialer Helper.
 * Checks role availability/ownership, creates role and Android Settings intents, and diagnoses
 * Android 13+ Restricted Settings blocks for sideloaded APKs.
 */
object DefaultDialerManager {

    private val TRUSTED_DIRECT_INSTALLERS = setOf(
        "com.android.vending",
        "com.android.shell"
    )

    /**
     * Checks whether this device and user profile support holding the system dialer role.
     */
    fun isDialerRoleAvailable(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)
            } else {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY) ||
                    context.getSystemService(Context.TELECOM_SERVICE) != null
            }
        }.getOrDefault(false)
    }

    /**
     * Checks if Contact Explorer is currently set as the OS default dialer / phone app.
     */
    fun isDefaultDialer(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    if (roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                        return@runCatching true
                    }
                }
            }
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecomManager?.defaultDialerPackage == context.packageName
        }.getOrDefault(false)
    }

    /**
     * Generates the system intent to request the default dialer role, or null when unsupported.
     */
    fun createDefaultDialerIntent(context: Context): Intent? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java) ?: return@runCatching null
                if (!roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                    return@runCatching null
                }
                return@runCatching roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            }

            @Suppress("DEPRECATION")
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }.getOrNull()
    }

    /**
     * Opens this app's Android App Info screen where "⋮ -> Allow restricted settings" lives.
     * Note: Do not attach FLAG_ACTIVITY_NEW_TASK when launching via ActivityResultLauncher.
     */
    fun createAppInfoIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
    }

    /**
     * Opens Android's System Default Apps screen where the Phone app can also be selected.
     */
    fun createDefaultAppsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
        }
    }

    /**
     * Fallback general Settings intent when OEM ROMs omit specific Settings screens.
     */
    fun createGeneralSettingsIntent(): Intent = Intent(Settings.ACTION_SETTINGS)

    /**
     * Inspects how the app was installed so denied role requests can provide targeted guidance.
     */
    fun inspectInstallSource(context: Context): InstallSourceDiagnostics {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(pkg)
                val installer = info.installingPackageName ?: info.initiatingPackageName
                val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    info.packageSource
                } else {
                    null
                }
                InstallSourceDiagnostics(
                    isLikelySideloaded = classifySideloadedSource(
                        sdkInt = Build.VERSION.SDK_INT,
                        installerPackage = installer,
                        packageSource = source
                    ),
                    installerPackage = installer,
                    packageSource = source
                )
            } else {
                @Suppress("DEPRECATION")
                val installer = pm.getInstallerPackageName(pkg)
                InstallSourceDiagnostics(
                    isLikelySideloaded = false,
                    installerPackage = installer,
                    packageSource = null
                )
            }
        }.getOrDefault(
            InstallSourceDiagnostics(
                isLikelySideloaded = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                installerPackage = null,
                packageSource = null
            )
        )
    }

    /**
     * Pure classifier for unit-testing Restricted Settings sideload detection across API levels.
     */
    fun classifySideloadedSource(
        sdkInt: Int,
        installerPackage: String?,
        packageSource: Int?
    ): Boolean {
        if (sdkInt < Build.VERSION_CODES.TIRAMISU) return false

        if (packageSource == PackageInstaller.PACKAGE_SOURCE_STORE) return false
        if (packageSource == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE ||
            packageSource == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE
        ) {
            return true
        }

        if (installerPackage in TRUSTED_DIRECT_INSTALLERS) return false

        return true
    }

    /**
     * Classifies why a role request returned without granting [isDefaultDialer].
     */
    fun resolveDeniedOutcome(context: Context): DefaultDialerDeniedReason {
        val diag = inspectInstallSource(context)
        return if (diag.isLikelySideloaded) {
            DefaultDialerDeniedReason.RESTRICTED_SIDELOAD
        } else {
            DefaultDialerDeniedReason.USER_DECLINED_OR_MANAGED
        }
    }
}
