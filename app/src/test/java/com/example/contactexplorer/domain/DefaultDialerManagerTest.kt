/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer.domain

import android.content.pm.PackageInstaller
import android.os.Build
import com.example.contactexplorer.feature.calling.DefaultDialerManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultDialerManagerTest {

    @Test
    fun `classifySideloadedSource returns false below Android 13`() {
        assertFalse(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.S_V2,
                installerPackage = "com.google.android.packageinstaller",
                packageSource = PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE
            )
        )
    }

    @Test
    fun `classifySideloadedSource identifies downloaded and local APK installs on Android 13 plus`() {
        assertTrue(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                installerPackage = "com.google.android.packageinstaller",
                packageSource = PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE
            )
        )
        assertTrue(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                installerPackage = "com.android.chrome",
                packageSource = PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE
            )
        )
        assertTrue(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                installerPackage = null,
                packageSource = null
            )
        )
        assertTrue(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                installerPackage = "com.google.android.packageinstaller",
                packageSource = PackageInstaller.PACKAGE_SOURCE_UNSPECIFIED
            )
        )
    }

    @Test
    fun `classifySideloadedSource treats Play Store and ADB shell installs as trusted`() {
        assertFalse(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                installerPackage = "com.android.vending",
                packageSource = PackageInstaller.PACKAGE_SOURCE_STORE
            )
        )
        assertFalse(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                installerPackage = "com.android.shell",
                packageSource = PackageInstaller.PACKAGE_SOURCE_OTHER
            )
        )
        assertFalse(
            DefaultDialerManager.classifySideloadedSource(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                installerPackage = "com.custom.store",
                packageSource = PackageInstaller.PACKAGE_SOURCE_STORE
            )
        )
    }
}
