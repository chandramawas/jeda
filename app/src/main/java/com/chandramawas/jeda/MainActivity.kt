package com.chandramawas.jeda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.ui.navigation.JedaNavGraph
import com.chandramawas.jeda.ui.navigation.JedaRoutes
import com.chandramawas.jeda.ui.theme.JedaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferences: JedaPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JedaTheme {
                val settings by preferences.settingsFlow.collectAsStateWithLifecycle(
                    initialValue = null,
                )
                val loadedSettings = settings
                if (loadedSettings == null) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {}
                } else {
                    val startDestination = if (loadedSettings.onboardingCompleted) {
                        JedaRoutes.DASHBOARD
                    } else {
                        JedaRoutes.ONBOARDING
                    }
                    JedaNavGraph(
                        startDestination = startDestination,
                        onCompleteOnboarding = {
                            lifecycleScope.launch {
                                preferences.setOnboardingCompleted(true)
                            }
                        },
                    )
                }
            }
        }
    }
}
