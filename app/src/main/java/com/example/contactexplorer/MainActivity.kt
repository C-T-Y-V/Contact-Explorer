/*
 * Contact Explorer Enterprise Android
 * A CTYV PRODUCT
 * Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
 * Distributed under the MIT License (with Attribution).
 */

package com.example.contactexplorer

import android.os.Bundle
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.example.contactexplorer.ui.navigation.ContactExplorerNavHost
import com.example.contactexplorer.ui.theme.ContactExplorerTheme

class MainActivity : ComponentActivity() {
    private val vm: ExplorerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Fluid transition: animated icon scales up and fades as the app surface reveals
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            runCatching {
                val iconView = splashScreenViewProvider.iconView
                val splashView = splashScreenViewProvider.view

                iconView?.animate()
                    ?.scaleX(1.15f)
                    ?.scaleY(1.15f)
                    ?.alpha(0f)
                    ?.setDuration(350L)
                    ?.setInterpolator(AccelerateInterpolator())
                    ?.start()

                splashView.animate()
                    .alpha(0f)
                    .setDuration(350L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction {
                        runCatching { splashScreenViewProvider.remove() }
                    }
                    .start()
            }.onFailure {
                runCatching { splashScreenViewProvider.remove() }
            }
        }

        setContent {
            val activeTheme = vm.themeMode
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                val useDarkSystemIcons = !activeTheme.isDark
                controller.isAppearanceLightStatusBars = useDarkSystemIcons
                controller.isAppearanceLightNavigationBars = useDarkSystemIcons
            }

            ContactExplorerTheme(themeMode = activeTheme) {
                ContactExplorerNavHost(vm = vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        vm.message?.let {
            Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }
}
