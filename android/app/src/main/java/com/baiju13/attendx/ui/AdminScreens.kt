package com.baiju13.attendx.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun AdminScreen(viewModel: AdminViewModel, onLogout: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var showCreate by remember { mutableStateOf(false) }
    var passwordFor by remember { mutableStateOf<AdminUser?>(null) }
    var confirmFor by remember { mutableStateOf<Pair<AdminUser, String>?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    val filtered = state.users.filter {
        (roleFilter == "ALL" || it.role == roleFilter) &&
        (query.isBlank() || it.fullName.contains(query, true) ||
         it.email.contains(query, true) || it.detail.contains(query, true))
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Admin", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { viewModel.load() }) { Text("Refresh") }
            TextButton(onClick = onLogout) { Text("Logout") }
        }

        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Users") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Audit log") })
        }

        state.message?.let {
            Text(it, color = Color(0xFF2E7D32), modifier = Modifier.padding(top = 8.dp))
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (state.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        }

        if (tab == 0) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("Search name, email, code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL", "TEACHER", "STUDENT").forEach { role ->
                    FilterChip(
                        selected = roleFilter == role,
                        onClick = { roleFilter = role },
                        label = { Text(role.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { showCreate = true }) { Text("+ Teacher") }
            }

            LazyColumn(
                Modifier.fillMaxSize().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.userId }) { user ->
                    AdminUserCard(
                        user = user,
                        busy = state.busyUserId == user.userId,
                        onResetPassword = { passwordFor = user },
                        onToggleActive = { confirmFor = user to "active" },
                        onResetDevices = { confirmFor = user to "devices" }
                    )
                }
                if (filtered.isEmpty() && !state.loading) {
                    item { Text("No users found.", Modifier.padding(16.dp)) }
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.auditLogs, key = { it.id }) { log ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(log.action, fontWeight = FontWeight.Bold)
                            log.details?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            Text(
                                listOfNotNull(log.actorEmail, log.createdAt?.take(19)?.replace("T", " "))
                                    .joinToString("  |  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (state.auditLogs.isEmpty() && !state.loading) {
                    item { Text("No audit entries yet.", Modifier.padding(16.dp)) }
                }
            }
        }
    }

    if (showCreate) {
        CreateTeacherDialog(
            creating = state.creating,
            onDismiss = { showCreate = false },
            onCreate = { email, password, name, code ->
                viewModel.createTeacher(email, password, name, code)
                showCreate = false
            }
        )
    }

    passwordFor?.let { user ->
        var password by remember(user.userId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { passwordFor = null },
            title = { Text("Reset password") },
            text = {
                Column {
                    Text("${user.fullName} (${user.email})")
                    OutlinedTextField(
                        value = password, onValueChange = { password = it },
                        label = { Text("New password (min 8)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = password.length >= 8,
                    onClick = { viewModel.resetPassword(user, password); passwordFor = null }
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { passwordFor = null }) { Text("Cancel") } }
        )
    }

    confirmFor?.let { (user, kind) ->
        val title: String
        val body: String
        when {
            kind == "devices" -> {
                title = "Reset devices?"
                body = "${user.fullName} will need to register their phone again on next login."
            }
            user.active -> {
                title = "Deactivate account?"
                body = "${user.fullName} will not be able to log in."
            }
            else -> {
                title = "Activate account?"
                body = "${user.fullName} will be able to log in again."
            }
        }
        AlertDialog(
            onDismissRequest = { confirmFor = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(onClick = {
                    if (kind == "devices") viewModel.resetDevices(user)
                    else viewModel.setActive(user, !user.active)
                    confirmFor = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { confirmFor = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUser,
    busy: Boolean,
    onResetPassword: () -> Unit,
    onToggleActive: () -> Unit,
    onResetDevices: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(user.fullName, fontWeight = FontWeight.Bold)
                Text(user.email, style = MaterialTheme.typography.bodyMedium)
                Text(
                    listOf(user.role, user.detail).filter { it.isNotBlank() }.joinToString("  |  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                if (user.active) "Active" else "Inactive",
                color = if (user.active) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelMedium
            )
            Box {
                IconButton(onClick = { menuOpen = true }, enabled = !busy) {
                    Text("...", style = MaterialTheme.typography.titleLarge)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Reset password") },
                        onClick = { menuOpen = false; onResetPassword() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (user.active) "Deactivate" else "Activate") },
                        onClick = { menuOpen = false; onToggleActive() }
                    )
                    if (user.role == "STUDENT") {
                        DropdownMenuItem(
                            text = { Text("Reset devices") },
                            onClick = { menuOpen = false; onResetDevices() }
                        )
                    }
                }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun CreateTeacherDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val valid = name.isNotBlank() && email.contains("@") &&
        code.isNotBlank() && password.length >= 8

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create teacher") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Full name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Email") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(code, { code = it }, label = { Text("Employee code") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(password, { password = it },
                    label = { Text("Password (min 8)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = valid && !creating,
                onClick = { onCreate(email, password, name, code) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

