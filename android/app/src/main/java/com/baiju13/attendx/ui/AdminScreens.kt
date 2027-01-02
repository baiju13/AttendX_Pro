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
import kotlinx.coroutines.delay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.baiju13.attendx.data.ClassResponse

@Composable
fun AdminScreen(viewModel: AdminViewModel, onLogout: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var showCreate by remember { mutableStateOf(false) }
    var showCreateSubject by remember { mutableStateOf(false) }
    var showCreateClass by remember { mutableStateOf(false) }
    var enrollFor by remember { mutableStateOf<ClassResponse?>(null) }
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
            TextButton(onClick = { viewModel.clearMessage(); viewModel.load() }) { Text("Refresh") }
            TextButton(onClick = onLogout) { Text("Logout") }
        }

        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Users") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Subjects") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Audit log") })
        }

        state.message?.let {
            LaunchedEffect(it) {
                delay(4000)
                viewModel.clearMessage()
            }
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
        } else if (tab == 1) {
            SubjectsTab(
                state = state,
                onAddSubject = { showCreateSubject = true },
                onAddClass = { showCreateClass = true },
                onEnroll = { enrollFor = it },
                onImportCsv = { viewModel.importCsv(it) }
            )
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

    if (showCreateSubject) {
        CreateSubjectDialog(
            creating = state.creating,
            onDismiss = { showCreateSubject = false },
            onCreate = { code, name ->
                viewModel.createSubject(code, name)
                showCreateSubject = false
            }
        )
    }

    if (showCreateClass) {
        CreateClassDialog(
            state = state,
            onDismiss = { showCreateClass = false },
            onCreate = { subjectId, teacherId, section, semester ->
                viewModel.createClass(subjectId, teacherId, section, semester)
                showCreateClass = false
            }
        )
    }

    enrollFor?.let { academicClass ->
        EnrollDialog(
            state = state,
            academicClass = academicClass,
            onDismiss = { enrollFor = null },
            onEnroll = { studentId ->
                viewModel.enroll(academicClass.id, studentId)
                enrollFor = null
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


@Composable
private fun SubjectsTab(
    state: AdminUiState,
    onAddSubject: () -> Unit,
    onAddClass: () -> Unit,
    onEnroll: (ClassResponse) -> Unit,
    onImportCsv: (String) -> Unit
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()?.readText().orEmpty()
            } catch (e: Exception) { "" }
            if (text.isNotBlank()) onImportCsv(text)
        }
    }

    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAddSubject) { Text("+ Subject") }
            Button(onClick = onAddClass, enabled = state.subjects.isNotEmpty()) {
                Text("+ Class")
            }
            OutlinedButton(
                onClick = { picker.launch(arrayOf("text/*", "*/*")) },
                enabled = !state.importing
            ) { Text(if (state.importing) "Importing..." else "Import CSV") }
        }
        Text(
            "CSV: subjectCode,subjectName,teacherEmail,section,semester,studentEmail",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (state.importing) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        }

        LazyColumn(
            Modifier.fillMaxSize().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("Subjects (${state.subjects.size})", fontWeight = FontWeight.Bold)
            }
            items(state.subjects, key = { it.id }) { subject ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(subject.code, fontWeight = FontWeight.Bold)
                        Text(subject.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (state.subjects.isEmpty() && !state.loading) {
                item { Text("No subjects yet. + Subject ya CSV import karo.") }
            }
            item {
                Text(
                    "Classes (${state.classes.size})",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(state.classes, key = { it.id }) { academicClass ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${academicClass.subjectCode} - ${academicClass.subjectName}",
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Section ${academicClass.section}  |  Sem ${academicClass.semester}  |  ${academicClass.teacherName}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        TextButton(onClick = { onEnroll(academicClass) }) {
                            Text("Enroll")
                        }
                    }
                }
            }
            if (state.classes.isEmpty() && !state.loading) {
                item { Text("No classes yet.") }
            }
        }
    }
}

@Composable
private fun Selector(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${options.getOrNull(selectedIndex) ?: "Select"}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onSelect(index); open = false }
                )
            }
        }
    }
}

@Composable
private fun CreateSubjectDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(code, { code = it }, label = { Text("Code (CS501)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(name, { name = it }, label = { Text("Name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = code.isNotBlank() && name.isNotBlank() && !creating,
                onClick = { onCreate(code, name) }
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateClassDialog(
    state: AdminUiState,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Int) -> Unit
) {
    val teachers = state.teachers.filter { it.active }
    var subjectIndex by remember { mutableStateOf(0) }
    var teacherIndex by remember { mutableStateOf(0) }
    var section by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    val semesterInt = semester.toIntOrNull()
    val valid = state.subjects.isNotEmpty() && teachers.isNotEmpty() &&
        section.isNotBlank() && semesterInt != null && semesterInt in 1..12

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Selector(
                    "Subject",
                    state.subjects.map { "${it.code} - ${it.name}" },
                    subjectIndex
                ) { subjectIndex = it }
                Selector(
                    "Teacher",
                    teachers.map { it.fullName },
                    teacherIndex
                ) { teacherIndex = it }
                OutlinedTextField(section, { section = it },
                    label = { Text("Section (A)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(semester, { semester = it.filter { c -> c.isDigit() } },
                    label = { Text("Semester (1-12)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = valid && !state.creating,
                onClick = {
                    onCreate(
                        state.subjects[subjectIndex].id,
                        teachers[teacherIndex].id,
                        section,
                        semesterInt ?: 1
                    )
                }
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EnrollDialog(
    state: AdminUiState,
    academicClass: ClassResponse,
    onDismiss: () -> Unit,
    onEnroll: (String) -> Unit
) {
    val students = state.students.filter { it.active }
    var studentIndex by remember { mutableStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll student") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${academicClass.subjectCode} Section ${academicClass.section}")
                if (students.isEmpty()) Text("No active students.")
                else Selector(
                    "Student",
                    students.map {
                        listOf(it.fullName, it.rollNumber ?: "").filter { s -> s.isNotBlank() }
                            .joinToString(" - ")
                    },
                    studentIndex
                ) { studentIndex = it }
            }
        },
        confirmButton = {
            Button(
                enabled = students.isNotEmpty() && !state.creating,
                onClick = { onEnroll(students[studentIndex].id) }
            ) { Text("Enroll") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
