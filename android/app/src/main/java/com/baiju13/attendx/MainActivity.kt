package com.baiju13.attendx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.baiju13.attendx.data.ApiClient
import com.baiju13.attendx.data.AuthRepository
import com.baiju13.attendx.data.StudentRepository
import com.baiju13.attendx.data.TokenStore
import com.baiju13.attendx.ui.AuthViewModel
import com.baiju13.attendx.ui.HomeScreen
import com.baiju13.attendx.ui.LoginScreen
import com.baiju13.attendx.ui.StudentViewModel
import com.baiju13.attendx.ui.deviceId
import com.baiju13.attendx.ui.theme.AttendXProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tokenStore = TokenStore(applicationContext)
        val api = ApiClient.create(tokenStore)
        val authRepository = AuthRepository(api, tokenStore)
        val studentRepository = StudentRepository(api)

        val authFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AuthViewModel(authRepository) as T
        }
        val studentFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                StudentViewModel(studentRepository) as T
        }

        setContent {
            AttendXProTheme {
                val authViewModel: AuthViewModel = viewModel(factory = authFactory)
                val studentViewModel: StudentViewModel = viewModel(factory = studentFactory)
                val state by authViewModel.state.collectAsState()
                val studentState by studentViewModel.state.collectAsState()

                LaunchedEffect(state.loggedIn) {
                    if (state.loggedIn && state.me?.role == "STUDENT") {
                        studentViewModel.ensureDevice(deviceId(applicationContext))
                        studentViewModel.load()
                    }
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(Modifier.padding(innerPadding)) {
                        if (state.loggedIn) {
                            HomeScreen(
                                state = state,
                                student = studentState,
                                onRefresh = { studentViewModel.load() },
                                onLogout = { authViewModel.logout() },
                                onMark = { t, lat, lng, dev -> studentViewModel.mark(t, lat, lng, dev) },
                                onClearMarkMessage = { studentViewModel.clearMarkMessage() },
                                onRetryDevice = { studentViewModel.ensureDevice(deviceId(applicationContext)) }
                            )
                        } else {
                            LoginScreen(state = state, onLogin = { e, p -> authViewModel.login(e, p) })
                        }
                    }
                }
            }
        }
    }
}

