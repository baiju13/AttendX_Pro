package com.baiju13.attendx.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.baiju13.attendx.data.ClassResponse
import com.baiju13.attendx.data.SessionResponse
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

fun qrBitmap(content: String, size: Int = 720): Bitmap? = try {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565).apply {
        for (x in 0 until size) for (y in 0 until size)
            setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    }
} catch (e: Exception) { null }

@SuppressLint("MissingPermission")
fun fetchLocation(context: Context, onResult: (Double, Double) -> Unit, onError: (String) -> Unit) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var done = false
    lateinit var listener: android.location.LocationListener
    fun finish(lat: Double?, lng: Double?) {
        if (done) return
        done = true
        try { manager.removeUpdates(listener) } catch (e: Exception) { }
        if (lat == null || lng == null) onError("No location yet. Set emulator location, wait, retry.")
        else onResult(lat, lng)
    }
    listener = android.location.LocationListener { loc -> if (System.currentTimeMillis() - loc.time < 30000 && loc.hasAccuracy() && loc.accuracy <= 100f) finish(loc.latitude, loc.longitude) }
    try { manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()) } catch (e: Exception) { }
    try { manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper()) } catch (e: Exception) { }
    Handler(Looper.getMainLooper()).postDelayed({
        val loc = try { manager.getLastKnownLocation(LocationManager.GPS_PROVIDER) } catch (e: Exception) { null }
        if (loc != null && System.currentTimeMillis() - loc.time < 120000) finish(loc.latitude, loc.longitude) else finish(null, null)
    }, 8000)
}

@Composable
fun TeacherHomeScreen(
    name: String,
    teacher: TeacherUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onStart: (ClassResponse, Double, Double, Int) -> Unit,
    onEnd: () -> Unit,
    onRoster: (ClassResponse) -> Unit,
    onCloseRoster: () -> Unit,
    onClearMessage: () -> Unit,
    onManualMark: (String, String) -> Unit,
    onHistory: (ClassResponse) -> Unit,
    onCloseHistory: () -> Unit,
    onOpenSessionEdit: (SessionResponse) -> Unit,
    onCloseSessionEdit: () -> Unit,
    onManualMarkPast: (String, String) -> Unit,
    onLoadMoreHistory: () -> Unit
) {
    val context = LocalContext.current
    var radius by remember { mutableIntStateOf(300) }
    var pendingClass by remember { mutableStateOf<ClassResponse?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var locating by remember { mutableStateOf(false) }

    fun beginStart(cls: ClassResponse) {
        locating = true; localError = null
        fetchLocation(context,
            onResult = { lat, lng -> locating = false; onStart(cls, lat, lng, radius) },
            onError = { locating = false; localError = it })
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val cls = pendingClass; pendingClass = null
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true && cls != null) beginStart(cls)
        else localError = "Location permission needed to start session"
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w ->
                    w.write("Roll Number,Student Name,Present,Late,Absent,Percentage\n")
                    teacher.roster.forEach { e ->
                        w.write("${esc(e.rollNumber ?: "")},${esc(e.fullName)},${e.present},${e.late},${e.absent},${"%.1f".format(e.percentage)}\n")
                    }
                }
                localError = "CSV exported"
            } catch (e: Exception) {
                localError = "Export failed: ${e.message}"
            }
        }
    }


    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                val doc = PdfDocument()
                val paint = Paint().apply { textSize = 11f }
                val bold = Paint().apply { textSize = 11f; isFakeBoldText = true }
                val titlePaint = Paint().apply { textSize = 16f; isFakeBoldText = true }
                var pageNum = 1
                var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                var canvas = page.canvas
                var y = 50f
                fun header() {
                    canvas.drawText("Attendance: ${teacher.rosterClass?.subjectCode ?: ""} ${teacher.rosterClass?.section ?: ""}", 40f, y, titlePaint); y += 30f
                    canvas.drawText("Roll", 40f, y, bold)
                    canvas.drawText("Student Name", 140f, y, bold)
                    canvas.drawText("P", 370f, y, bold)
                    canvas.drawText("L", 405f, y, bold)
                    canvas.drawText("A", 440f, y, bold)
                    canvas.drawText("%", 480f, y, bold)
                    y += 8f
                    canvas.drawLine(40f, y, 555f, y, paint); y += 18f
                }
                header()
                teacher.roster.forEach { e ->
                    if (y > 800f) {
                        doc.finishPage(page); pageNum++
                        page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
                        canvas = page.canvas; y = 50f; header()
                    }
                    canvas.drawText(e.rollNumber ?: "-", 40f, y, paint)
                    canvas.drawText(e.fullName.take(30), 140f, y, paint)
                    canvas.drawText("${e.present}", 370f, y, paint)
                    canvas.drawText("${e.late}", 405f, y, paint)
                    canvas.drawText("${e.absent}", 440f, y, paint)
                    canvas.drawText("${"%.1f".format(e.percentage)}", 480f, y, paint)
                    y += 18f
                }
                doc.finishPage(page)
                context.contentResolver.openOutputStream(uri)?.use { doc.writeTo(it) }
                doc.close()
                localError = "PDF exported"
            } catch (e: Exception) {
                localError = "Export failed: ${e.message}"
            }
        }
    }
    fun requestStart(cls: ClassResponse) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (granted) beginStart(cls) else {
            pendingClass = cls
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    if (teacher.rosterClass != null) {
        AlertDialog(
            onDismissRequest = onCloseRoster,
            title = { Text("Roster: ${teacher.rosterClass.subjectCode} ${teacher.rosterClass.section}") },
            text = {
                if (teacher.rosterLoading) CircularProgressIndicator()
                else if (teacher.roster.isEmpty()) Text("No students enrolled.")
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(teacher.roster) { entry ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${entry.fullName} (${entry.rollNumber ?: "-"})", style = MaterialTheme.typography.bodyMedium)
                                Text("${"%.1f".format(entry.percentage)}%",
                                    color = if (entry.percentage >= 75) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error)
                            }
                            Text("P ${entry.present} | L ${entry.late} | A ${entry.absent}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },

            dismissButton = {
                if (teacher.roster.isNotEmpty()) {
                    Row {
                        TextButton(onClick = {
                            exportLauncher.launch("${teacher.rosterClass.subjectCode}_${teacher.rosterClass.section}_attendance.csv")
                        }) { Text("CSV") }
                        TextButton(onClick = {
                            pdfExportLauncher.launch("${teacher.rosterClass.subjectCode}_${teacher.rosterClass.section}_attendance.pdf")
                        }) { Text("PDF") }
                    }
                }
            },

            confirmButton = { TextButton(onClick = onCloseRoster) { Text("Close") } }
        )
    }

    if (teacher.historyClass != null && teacher.editSession == null) {
        AlertDialog(
            onDismissRequest = onCloseHistory,
            title = { Text("Sessions: ${teacher.historyClass.subjectCode} ${teacher.historyClass.section}") },
            text = {
                if (teacher.historyLoading) CircularProgressIndicator()
                else if (teacher.historySessions.isEmpty()) Text("No sessions yet.")
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(teacher.historySessions) { s ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(formatMarkedAt(s.startedAt).ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium)
                                Text(if (s.active) "Active" else "Ended", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { onOpenSessionEdit(s) }) { Text("Edit") }
                        }
                    }
                    if (teacher.historyPage + 1 < teacher.historyTotalPages) {
                        item {
                            OutlinedButton(onClick = onLoadMoreHistory, enabled = !teacher.historyLoadingMore, modifier = Modifier.fillMaxWidth()) {
                                if (teacher.historyLoadingMore) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Load more")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onCloseHistory) { Text("Close") } }
        )
    }

    if (teacher.editSession != null) {
        AlertDialog(
            onDismissRequest = onCloseSessionEdit,
            title = { Text("Edit: ${teacher.editSession.subjectCode} ${formatMarkedAt(teacher.editSession.startedAt)}") },
            text = {
                if (teacher.editRoster.isEmpty()) CircularProgressIndicator()
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(teacher.editRoster) { entry ->
                        val status = teacher.editRecords.firstOrNull { it.studentId == entry.studentId }?.status
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(entry.fullName, style = MaterialTheme.typography.bodyMedium)
                                Text("${entry.rollNumber ?: "-"} | ${status ?: "NOT MARKED"}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (status == "PRESENT" || status == "LATE") {
                                TextButton(onClick = { onManualMarkPast(entry.studentId, "ABSENT") }) { Text("Absent") }
                            } else {
                                TextButton(onClick = { onManualMarkPast(entry.studentId, "PRESENT") }) { Text("Present") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onCloseSessionEdit) { Text("Done") } }
        )
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Welcome", style = MaterialTheme.typography.headlineSmall)
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                    Text("Role: TEACHER", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = onLogout) { Text("Logout") }
            }
            if (teacher.message != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Text(teacher.message, color = Color(0xFF2E7D32), modifier = Modifier.weight(1f))
                TextButton(onClick = onClearMessage) { Text("OK") }
            }
            if (teacher.error != null) Text(teacher.error, color = MaterialTheme.colorScheme.error)
            if (localError != null) Text(localError!!, color = MaterialTheme.colorScheme.error)
            if (teacher.pendingSyncCount > 0) Text(
                "${teacher.pendingSyncCount} mark(s) waiting to sync",
                color = Color(0xFFE65100)
            )
        }

        val session = teacher.session
        if (session != null) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Live Session: ${session.subjectCode} - ${session.section}", style = MaterialTheme.typography.titleMedium)
                        Text("Radius ${session.radiusM} m | Present ${teacher.records.size}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        val token = teacher.qrToken
                        if (token == null) {
                            CircularProgressIndicator()
                            Text("Loading QR...", style = MaterialTheme.typography.bodySmall)
                        } else {
                            val bitmap = remember(token) { qrBitmap(token) }
                            if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Attendance QR", modifier = Modifier.size(280.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Refreshes in ${teacher.qrSecondsLeft}s", style = MaterialTheme.typography.bodyMedium)
                            Text("Students scan this code", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onEnd, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("End Session") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Marked (${teacher.records.size})", style = MaterialTheme.typography.titleMedium)
                if (teacher.records.isEmpty()) Text("Waiting for students...", style = MaterialTheme.typography.bodyMedium)
            }
            items(teacher.records) { record ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(record.studentName ?: "Student", style = MaterialTheme.typography.titleSmall)
                            Text("${record.rollNumber ?: ""} | ${formatMarkedAt(record.markedAt)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(record.status, color = if (record.status == "PRESENT") Color(0xFF2E7D32) else MaterialTheme.colorScheme.error)
                            TextButton(onClick = { onManualMark(record.studentId, if (record.status == "PRESENT") "ABSENT" else "PRESENT") }) {
                                Text(if (record.status == "PRESENT") "Mark Absent" else "Mark Present")
                            }
                        }
                    }
                }
            }
            val unmarked = teacher.sessionRoster.filter { entry -> teacher.records.none { it.studentId == entry.studentId } }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Not Marked (${unmarked.size})", style = MaterialTheme.typography.titleMedium)
                if (unmarked.isEmpty()) Text("All students marked.", style = MaterialTheme.typography.bodyMedium)
            }
            items(unmarked) { entry ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(entry.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(entry.rollNumber ?: "", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { onManualMark(entry.studentId, "PRESENT") }) { Text("Present") }
                    }
                }
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("My Classes", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(12.dp))
                    TextButton(onClick = { localError = null; onRefresh() }, enabled = !teacher.loading) { Text("Refresh") }
                    if (teacher.loading || locating) CircularProgressIndicator(Modifier.size(18.dp))
                }
                Text("Session radius", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(100, 200, 300, 500).forEach { r ->
                        FilterChip(selected = radius == r, onClick = { radius = r }, label = { Text("$r m") })
                    }
                }
                if (locating) Text("Getting location...", style = MaterialTheme.typography.bodySmall)
                if (!teacher.loading && teacher.classes.isEmpty() && teacher.error == null)
                    Text("No classes assigned yet.", style = MaterialTheme.typography.bodyMedium)
            }
            items(teacher.classes) { cls ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${cls.subjectCode} - ${cls.subjectName}", style = MaterialTheme.typography.titleSmall)
                        Text("Section ${cls.section} | Sem ${cls.semester}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { requestStart(cls) },
                                enabled = teacher.startingClassId == null && !locating,
                                modifier = Modifier.weight(1f)) {
                                Text(if (teacher.startingClassId == cls.id) "Starting..." else "Start Session")
                            }
                            OutlinedButton(onClick = { onRoster(cls) }) { Text("Roster") }
                            OutlinedButton(onClick = { onHistory(cls) }) { Text("History") }
                        }
                    }
                }
            }
        }
    }
}
