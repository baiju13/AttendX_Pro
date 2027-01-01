package com.baiju13.attendx.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginScreen(state: AuthUiState, onLogin: (String, String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AttendX Pro", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text("Sign in to continue", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        if (state.error != null) {
            Spacer(Modifier.height(16.dp))
            Text(state.error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { onLogin(email, password) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (state.loading) CircularProgressIndicator(Modifier.size(22.dp)) else Text("Login")
        }
    }
}

@Composable
fun HomeScreen(state: AuthUiState, student: StudentUiState, onRefresh: () -> Unit, onLogout: () -> Unit, onMark: (String, Double, Double, String) -> Unit, onClearMarkMessage: () -> Unit, onRetryDevice: () -> Unit, onLoadMoreHistory: () -> Unit) {
    var showMark by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(student.markMessage) {
        val msg = student.markMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearMarkMessage()
    }
    if (showMark) MarkAttendanceDialog(marking = student.marking, onDismiss = { showMark = false }, onMark = { t, lat, lng, dev -> onMark(t, lat, lng, dev); showMark = false })
    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Welcome", style = MaterialTheme.typography.headlineSmall)
                    Text(state.me?.fullName ?: state.me?.email ?: "", style = MaterialTheme.typography.bodyMedium)
                    Text("Role: ${state.me?.role ?: ""}", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = onLogout) { Text("Logout") }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("My Classes", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = onRefresh, enabled = !student.loading) { Text("Refresh") }
                if (student.loading) CircularProgressIndicator(Modifier.size(18.dp))
            }
            Button(onClick = { onClearMarkMessage(); showMark = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Mark Attendance") }
            if (student.deviceError != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Device: ${student.deviceError}", color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                TextButton(onClick = onRetryDevice) { Text("Retry") }
            }
            if (student.error != null) Text(student.error, color = MaterialTheme.colorScheme.error)
            if (!student.loading && student.classes.isEmpty() && student.error == null)
                Text("No classes enrolled yet.", style = MaterialTheme.typography.bodyMedium)
        }
        items(student.classes) { (cls, summary) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${cls.subjectCode} - ${cls.subjectName}", style = MaterialTheme.typography.titleSmall)
                        if (summary != null) {
                            val pct = summary.percentage
                            Text("${"%.1f".format(pct)}%", color = if (pct >= 75) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Text("Section ${cls.section} | Sem ${cls.semester} | ${cls.teacherName ?: ""}", style = MaterialTheme.typography.bodySmall)
                    if (summary != null) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { (summary.percentage / 100).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text("Present ${summary.present} | Late ${summary.late} | Absent ${summary.absent} | Total ${summary.totalSessions}", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Summary unavailable", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("Recent Attendance", style = MaterialTheme.typography.titleMedium)
            if (!student.loading && student.history.isEmpty()) Text("No attendance records yet.", style = MaterialTheme.typography.bodyMedium)
        }
        items(student.history) { record ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(record.subjectCode, style = MaterialTheme.typography.titleSmall)
                        Text(formatMarkedAt(record.markedAt), style = MaterialTheme.typography.bodySmall)
                    }
                    Text(record.status, color = if (record.status == "PRESENT") Color(0xFF2E7D32) else MaterialTheme.colorScheme.error)
                }
            }
        }
        if (student.historyPage + 1 < student.historyTotalPages) {
            item {
                OutlinedButton(onClick = onLoadMoreHistory, enabled = !student.loadingMoreHistory, modifier = Modifier.fillMaxWidth()) {
                    if (student.loadingMoreHistory) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Load more")
                }
            }
        }
    }
    SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}


fun formatMarkedAt(value: String?): String {
    if (value.isNullOrBlank()) return ""
    return try {
        val instant = java.time.Instant.parse(value)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
            .withZone(java.time.ZoneId.systemDefault())
        formatter.format(instant)
    } catch (e: Exception) {
        value.replace("T", " ").take(16)
    }
}


