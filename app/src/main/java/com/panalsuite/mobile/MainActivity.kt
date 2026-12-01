package com.panalsuite.mobile

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.panalsuite.mobile.ui.MainViewModel
import com.panalsuite.mobile.ui.SessionState
import com.panalsuite.mobile.ui.components.LoadingScreen
import com.panalsuite.mobile.ui.navigation.MainScaffold
import com.panalsuite.mobile.ui.screens.login.LoginScreen
import com.panalsuite.mobile.ui.screens.login.LoginViewModel
import com.panalsuite.mobile.ui.theme.PanalSuiteMobileTheme

class MainActivity : ComponentActivity() {

    private val localNetworkPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        requestLocalNetworkPermissionIfNeeded()
        val container = (application as PanalSuiteApp).container
        val authRepository = container.authRepository

        setContent {
            PanalSuiteMobileTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.factory(authRepository)
                )
                val sessionState by mainViewModel.sessionState.collectAsStateWithLifecycle()

                when (val state = sessionState) {
                    SessionState.Loading -> LoadingScreen()
                    SessionState.LoggedOut -> {
                        val loginViewModel: LoginViewModel = viewModel(
                            factory = LoginViewModel.factory(authRepository)
                        )
                        LoginScreen(viewModel = loginViewModel)
                    }
                    is SessionState.LoggedIn -> MainScaffold(
                        user = state.user,
                        ticketRepository = container.ticketRepository,
                        holidayRepository = container.holidayRepository,
                        onLogout = mainViewModel::logout
                    )
                }
            }
        }
    }

    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_PERMISSION_SDK) return
        val granted = ContextCompat.checkSelfPermission(this, LOCAL_NETWORK_PERMISSION) ==
                PackageManager.PERMISSION_GRANTED
        if (!granted) localNetworkPermissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
    }

    private companion object {
        const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
        const val LOCAL_NETWORK_PERMISSION_SDK = 37
    }
}