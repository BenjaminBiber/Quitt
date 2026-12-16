package io.github.benjaminbiber.quitt

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import io.github.benjaminbiber.quitt.ui.navigation.QuittApp
import io.github.benjaminbiber.quitt.ui.theme.QuittTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            // Deep Links aus Benachrichtigung oder Widget, während die App schon läuft.
            DisposableEffect(navController) {
                val listener = Consumer<Intent> { navController.handleDeepLink(it) }
                addOnNewIntentListener(listener)
                onDispose { removeOnNewIntentListener(listener) }
            }
            QuittTheme {
                QuittApp(navController = navController)
            }
        }
    }
}
