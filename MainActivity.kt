package com.thesystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.thesystem.core.util.SessionManager
import com.thesystem.ui.navigation.SystemNavHost
import com.thesystem.ui.theme.SystemColors
import com.thesystem.ui.theme.SystemTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SystemTheme {
                val navController = rememberNavController()

                // Read auth state from encrypted prefs — no network call on launch
                val isLoggedIn = remember { sessionManager.isLoggedIn() }
                val hasCompletedSetup = remember {
                    sessionManager.getHunterId() != null
                }

                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SystemColors.Black)
                ) {
                    SystemNavHost(
                        navController = navController,
                        isLoggedIn = isLoggedIn,
                        hasCompletedSetup = hasCompletedSetup
                    )
                }
            }
        }
    }
}
