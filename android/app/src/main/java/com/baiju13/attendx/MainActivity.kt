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
import com.baiju13.attendx.data.AdminRepository
import com.baiju13.attendx.data.AuthRepository
import com.baiju13.attendx.data.StudentRepository
import com.baiju13.attendx.data.TeacherRepository
import com.baiju13.attendx.data.TokenStore
import com.baiju13.attendx.ui.AuthViewModel
import com.baiju13.attendx.ui.HomeScreen
import com.baiju13.attendx.ui.LoginScreen
import com.baiju13.attendx.ui.AdminScreen
import com.baiju13.attendx.ui.AdminViewModel
import com.baiju13.attendx.ui.StudentViewModel
import com.baiju13.attendx.ui.TeacherHomeScreen
import com.baiju13.attendx.ui.TeacherViewModel
import com.baiju13.attendx.ui.deviceId
import com.baiju13.attendx.ui.theme.AttendXProTheme
import com.baiju13.attendx.data.AppDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)

        val tokenStore = TokenStore(applicationContext)
        val api = ApiClient.create(tokenStore)
        val authRepository = AuthRepository(api, tokenStore)
        val adminRepository = AdminRepository(api)
        val studentRepository = StudentRepository(api, AppDatabase.get(applicationContext).classDao())
        val teacherRepository = TeacherRepository(api, AppDatabase.get(applicationContext).classDao(), applicationContext, tokenStore)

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

        val teacherFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TeacherViewModel(teacherRepository) as T
        }

        setContent {
            AttendXProTheme {
                val authViewModel: AuthViewModel = viewModel(factory = authFactory)
                val studentViewModel: StudentViewModel = viewModel(factory = studentFactory)
                val state by authViewModel.state.collectAsState()
                val studentState by studentViewModel.state.collectAsState()
                val teacherViewModel: TeacherViewModel = viewModel(factory = teacherFactory)
        val adminFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AdminViewModel(adminRepository) as T
        }
        val adminViewModel: AdminViewModel = viewModel(factory = adminFactory)
                val teacherState by teacherViewModel.state.collectAsState()

                LaunchedEffect(state.loggedIn) {
                    if (state.loggedIn && state.me?.role == "STUDENT") {
                        studentViewModel.ensureDevice(deviceId(applicationContext))
                        studentViewModel.load()
                    }
                    if (state.loggedIn && state.me?.role == "TEACHER") teacherViewModel.load()
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(Modifier.padding(innerPadding)) {
                        if (state.loggedIn && state.me?.role == "TEACHER") {
                            TeacherHomeScreen(
                                name = state.me?.fullName ?: state.me?.email ?: "",
                                teacher = teacherState,
                                onRefresh = { teacherViewModel.load() },
                                onLogout = { authViewModel.logout() },
                                onStart = { cls, lat, lng, r -> teacherViewModel.startSession(cls, lat, lng, r) },
                                onEnd = { teacherViewModel.endSession() },
                                onRoster = { teacherViewModel.loadRoster(it) },
                                onCloseRoster = { teacherViewModel.closeRoster() },
                                onClearMessage = { teacherViewModel.clearMessage() },
                                onManualMark = { id, status -> teacherViewModel.manualMark(id, status) },
                                onHistory = { teacherViewModel.loadHistory(it) },
                                onCloseHistory = { teacherViewModel.closeHistory() },
                                onOpenSessionEdit = { teacherViewModel.openSessionEdit(it) },
                                onCloseSessionEdit = { teacherViewModel.closeSessionEdit() },
                                onManualMarkPast = { id, status -> teacherViewModel.manualMarkPast(id, status) },
                                onLoadMoreHistory = { teacherViewModel.loadMoreHistory() }
                            )


                        } else if (state.loggedIn && state.me?.role == "ADMIN") {
                            AdminScreen(adminViewModel, onLogout = { authViewModel.logout() })
                        } else if (state.loggedIn) {
                            HomeScreen(
                                state = state,
                                student = studentState,
                                onRefresh = { studentViewModel.load() },
                                onLogout = { authViewModel.logout() },
                                onMark = { t, lat, lng, dev -> studentViewModel.mark(t, lat, lng, dev) },
                                onClearMarkMessage = { studentViewModel.clearMarkMessage() },
                                onRetryDevice = { studentViewModel.ensureDevice(deviceId(applicationContext)) },
                onLoadMoreHistory = { studentViewModel.loadMoreHistory() }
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




