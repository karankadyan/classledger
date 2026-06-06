package com.example.tutionapp

import android.content.Context
import java.io.File
import android.net.Uri
import android.os.Bundle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.with
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clerk.api.Clerk
import com.example.tutionapp.data.TuitionRepository
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.network.TeacherDto
import com.example.tutionapp.ui.screens.*
import com.example.tutionapp.ui.theme.BgApp
import com.example.tutionapp.ui.theme.OrangeBrand
import com.example.tutionapp.ui.theme.PurpleBrand
import com.example.tutionapp.ui.theme.TextDark
import com.example.tutionapp.ui.theme.TextGray
import com.example.tutionapp.ui.theme.TutionAppTheme
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TutionAppTheme {
                val coroutineScope = rememberCoroutineScope()
                
                // Initialize tuition data repository
                val repository = remember { TuitionRepository(applicationContext) }
                
                // Active students & payments data states
                var studentsState by remember { mutableStateOf<List<StudentDto>>(emptyList()) }
                var paymentsState by remember { mutableStateOf<List<PaymentDto>>(emptyList()) }
                var teachersState by remember { mutableStateOf<List<TeacherDto>>(emptyList()) }
                
                // Shared preferences for tuition center settings
                val sharedPrefs = remember { getSharedPreferences("TutionAppPrefs", Context.MODE_PRIVATE) }
                val centerName = remember { mutableStateOf(sharedPrefs.getString("center_name", "Kadyan Tuition") ?: "Kadyan Tuition") }

                var logoType by remember { mutableStateOf(sharedPrefs.getString("logo_type", "icon") ?: "icon") }
                var logoIconName by remember { mutableStateOf(sharedPrefs.getString("logo_icon", "school") ?: "school") }
                var logoUri by remember { mutableStateOf(sharedPrefs.getString("logo_uri", "") ?: "") }

                var currentScreen by remember { mutableStateOf("main") }
                var activeTab by remember { mutableStateOf("dashboard") }

                var selectedMonth by remember {
                    mutableStateOf(SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()))
                }

                // Selected states for profile, dues payments, and receipts
                var selectedStudentForProfile by remember { mutableStateOf<StudentDto?>(null) }
                var selectedStudentForPayment by remember { mutableStateOf<StudentDto?>(null) }
                var selectedMonthForPayment by remember { mutableStateOf("") }
                var selectedPaymentForReceipt by remember { mutableStateOf<PaymentDto?>(null) }
                var selectedStudentForReceipt by remember { mutableStateOf<StudentDto?>(null) }

                var isSyncing by remember { mutableStateOf(false) }
                var lastSyncTime by remember { mutableStateOf(sharedPrefs.getString("last_sync_time", "Never") ?: "Never") }
                val unsyncedCount = remember(studentsState, paymentsState, teachersState) {
                    studentsState.count { !it.isSynced } + paymentsState.count { !it.isSynced } + teachersState.count { !it.isSynced }
                }

                // Fetch data from local/server
                LaunchedEffect(Unit) {
                    repository.setMockMode(false)
                    studentsState = repository.getStudents()
                    paymentsState = repository.getPayments()
                    teachersState = repository.getTeachers()
                }


                // Bottom sheet trigger states
                var showQuickActionSheet by remember { mutableStateOf(false) }
                var showEnrollSheetFromFab by remember { mutableStateOf(false) }
                var showPaymentSheetFromFab by remember { mutableStateOf(false) }
                var showPaymentSheetFromDues by remember { mutableStateOf(false) }
                var showReceiptSheetFromPayments by remember { mutableStateOf(false) }
                var studentToEdit by remember { mutableStateOf<StudentDto?>(null) }

                // Center name edit dialog state
                var showEditCenterNameDialog by remember { mutableStateOf(false) }
                var editCenterNameText by remember { mutableStateOf(centerName.value) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgApp
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            if (targetState == "student_profile" || targetState == "settings" || targetState == "teachers") {
                                // Slide in from right (push)
                                (slideInHorizontally(animationSpec = tween(300), initialOffsetX = { it }) + fadeIn(animationSpec = tween(150)))
                                    .togetherWith(slideOutHorizontally(animationSpec = tween(300), targetOffsetX = { -it / 3 }) + fadeOut(animationSpec = tween(150)))
                            } else {
                                // Slide in from left (pop)
                                (slideInHorizontally(animationSpec = tween(300), initialOffsetX = { -it / 3 }) + fadeIn(animationSpec = tween(150)))
                                    .togetherWith(slideOutHorizontally(animationSpec = tween(300), targetOffsetX = { it }) + fadeOut(animationSpec = tween(150)))
                            }
                        },
                        label = "MainScreenNavigation"
                    ) { screen ->
                        when (screen) {
                            "main" -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Render selected tab (with animated crossfade!)
                                    AnimatedContent(
                                        targetState = activeTab,
                                        transitionSpec = {
                                            fadeIn(animationSpec = tween(220)).togetherWith(fadeOut(animationSpec = tween(220)))
                                        },
                                        label = "TabTransition",
                                        modifier = Modifier.fillMaxSize()
                                    ) { tab ->
                                        when (tab) {
                                            "dashboard" -> {
                                                DashboardScreen(
                                                    students = studentsState,
                                                    payments = paymentsState,
                                                    teachers = teachersState,
                                                    selectedMonth = selectedMonth,
                                                    onMonthChange = { selectedMonth = it },
                                                    centerName = centerName.value,
                                                    logoType = logoType,
                                                    logoIconName = logoIconName,
                                                    logoUri = logoUri,
                                                    onChangeLogo = { type, iconName, uriStr ->
                                                        if (type == "image" && uriStr.isNotEmpty()) {
                                                            try {
                                                                val uri = Uri.parse(uriStr)
                                                                val localPath = saveLogoToInternalStorage(applicationContext, uri)
                                                                if (localPath != null) {
                                                                    logoType = "image"
                                                                    logoUri = localPath
                                                                    sharedPrefs.edit().apply {
                                                                        putString("logo_type", "image")
                                                                        putString("logo_uri", localPath)
                                                                        apply()
                                                                    }
                                                                } else {
                                                                    Toast.makeText(applicationContext, "Failed to load custom logo", Toast.LENGTH_SHORT).show()
                                                                }
                                                            } catch (e: Exception) {
                                                                Toast.makeText(applicationContext, "Failed to load custom logo: ${e.message}", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } else {
                                                            logoType = type
                                                            logoIconName = iconName
                                                            logoUri = ""
                                                            sharedPrefs.edit().apply {
                                                                putString("logo_type", type)
                                                                putString("logo_icon", iconName)
                                                                putString("logo_uri", "")
                                                                apply()
                                                            }
                                                        }
                                                    },
                                                    onNavigateAnalytics = { activeTab = "analytics" },
                                                    onNavigateFees = { activeTab = "payments" },
                                                    onNavigateReminders = { activeTab = "dues" },
                                                    onNavigateProfile = { activeTab = "students" },
                                                    onNavigateSettings = { currentScreen = "settings" },
                                                    onEditCenterName = {
                                                        editCenterNameText = centerName.value
                                                        showEditCenterNameDialog = true
                                                    }
                                                )
                                            }
                                            "dues" -> {
                                                DuesScreen(
                                                    students = studentsState,
                                                    payments = paymentsState,
                                                    onRecordPayment = { student, month ->
                                                        selectedStudentForPayment = student
                                                        selectedMonthForPayment = month
                                                        showPaymentSheetFromDues = true
                                                    },
                                                    onNavigateBack = { activeTab = "dashboard" }
                                                )
                                            }
                                            "payments" -> {
                                                PaymentsScreen(
                                                    payments = paymentsState,
                                                    students = studentsState,
                                                    onRecordPayment = { showPaymentSheetFromFab = true },
                                                    onSelectPayment = { payment, student ->
                                                        selectedPaymentForReceipt = payment
                                                        selectedStudentForReceipt = student
                                                        showReceiptSheetFromPayments = true
                                                    },
                                                    onNavigateBack = { activeTab = "dashboard" }
                                                )
                                            }
                                            "students" -> {
                                                StudentsScreen(
                                                    students = studentsState,
                                                    onEnrollStudent = { showEnrollSheetFromFab = true },
                                                    onSelectStudent = { student ->
                                                        selectedStudentForProfile = student
                                                        currentScreen = "student_profile"
                                                    },
                                                    onNavigateBack = { activeTab = "dashboard" }
                                                )
                                            }
                                            "analytics" -> {
                                                AnalyticsScreen(
                                                    payments = paymentsState,
                                                    students = studentsState,
                                                    teachers = teachersState,
                                                    selectedMonth = selectedMonth,
                                                    onMonthChange = { selectedMonth = it },
                                                    onNavigateBack = { activeTab = "dashboard" }
                                                )
                                            }
                                        }
                                    }

                                    // --- FLOATING ICON-ONLY BOTTOM PILL NAVIGATION BAR (iOS Capsule style) ---
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(horizontal = 24.dp)
                                            .padding(bottom = 16.dp)
                                            .navigationBarsPadding()
                                            .widthIn(max = 500.dp)
                                            .fillMaxWidth()
                                    ) {
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .shadow(12.dp, RoundedCornerShape(32.dp))
                                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(32.dp)),
                                            colors = CardDefaults.cardColors(containerColor = Color.White),
                                            shape = RoundedCornerShape(32.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                NavItem(Icons.Default.Home, "Home", activeTab == "dashboard") { activeTab = "dashboard" }
                                                NavItem(Icons.Default.Notifications, "Dues", activeTab == "dues") { activeTab = "dues" }
                                                NavItem(Icons.Default.Receipt, "Payments", activeTab == "payments") { activeTab = "payments" }
                                                NavItem(Icons.Default.People, "Students", activeTab == "students") { activeTab = "students" }
                                                NavItem(Icons.Default.Analytics, "Report", activeTab == "analytics") { activeTab = "analytics" }
                                            }
                                        }
                                    }

                                    // --- FLOATING ACTION BUTTON (bottom right corner, floats above nav) ---
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(bottom = 120.dp, end = 25.dp)
                                            .size(56.dp)
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(PurpleBrand)
                                            .clickable { showQuickActionSheet = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Quick Add",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            "student_profile" -> {
                                val currentStudent = selectedStudentForProfile
                                if (currentStudent != null) {
                                    StudentProfileScreen(
                                        student = currentStudent,
                                        payments = paymentsState,
                                        onEditStudent = { student ->
                                            studentToEdit = student
                                            showEnrollSheetFromFab = true
                                        },
                                        onDeleteStudent = { id ->
                                            coroutineScope.launch {
                                                repository.deleteStudent(id)
                                                studentsState = repository.getStudents()
                                                paymentsState = repository.getPayments()
                                                currentScreen = "main"
                                                activeTab = "students"
                                                repository.syncWithServer()
                                                studentsState = repository.getStudents()
                                                paymentsState = repository.getPayments()
                                            }
                                        },
                                        onNavigateBack = {
                                            currentScreen = "main"
                                            activeTab = "students"
                                        }
                                    )
                                }
                            }
                            "settings" -> {
                                SettingsScreen(
                                    onNavigateBack = {
                                        centerName.value = sharedPrefs.getString("center_name", "Kadyan Tuition") ?: "Kadyan Tuition"
                                        currentScreen = "main"
                                        activeTab = "dashboard"
                                    },
                                    onGetStudentsCsv = { getStudentsCsv(studentsState) },
                                    onGetPaymentsCsv = { getPaymentsCsv(studentsState, paymentsState) },
                                    onManageTeachers = { currentScreen = "teachers" },
                                    onImportStudentsCsv = { uri ->
                                        try {
                                            contentResolver.openInputStream(uri)?.use { inputStream ->
                                                val csvText = inputStream.bufferedReader().use { it.readText() }
                                                coroutineScope.launch {
                                                    val (count, synced) = repository.importStudentsFromCsv(csvText)
                                                    studentsState = repository.getStudents()
                                                    paymentsState = repository.getPayments()
                                                    if (synced) {
                                                        Toast.makeText(applicationContext, "Successfully imported $count students and synced with cloud!", Toast.LENGTH_LONG).show()
                                                    } else {
                                                        Toast.makeText(applicationContext, "Server offline. Imported $count students locally; backed up CSV to storage fallback.", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(applicationContext, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    isSyncing = isSyncing,
                                    unsyncedCount = unsyncedCount,
                                    lastSyncTime = lastSyncTime,
                                    onSyncNow = {
                                        coroutineScope.launch {
                                            isSyncing = true
                                            val success = repository.syncWithServer()
                                            isSyncing = false
                                            if (success) {
                                                val nowStr = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                                                sharedPrefs.edit().putString("last_sync_time", nowStr).apply()
                                                lastSyncTime = nowStr
                                                studentsState = repository.getStudents()
                                                paymentsState = repository.getPayments()
                                                teachersState = repository.getTeachers()
                                                Toast.makeText(applicationContext, "Sync completed successfully!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(applicationContext, "Sync failed. Check connection or backend server status.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                )
                            }
                            "teachers" -> {
                                TeachersScreen(
                                    teachers = teachersState,
                                    onAddTeacher = { teacher ->
                                        coroutineScope.launch {
                                            repository.addTeacher(teacher)
                                            teachersState = repository.getTeachers()
                                            repository.syncWithServer()
                                            teachersState = repository.getTeachers()
                                        }
                                    },
                                    onUpdateTeacher = { teacher ->
                                        coroutineScope.launch {
                                            repository.updateTeacher(teacher)
                                            teachersState = repository.getTeachers()
                                            repository.syncWithServer()
                                            teachersState = repository.getTeachers()
                                        }
                                    },
                                    onDeleteTeacher = { id ->
                                        coroutineScope.launch {
                                            repository.deleteTeacher(id)
                                            teachersState = repository.getTeachers()
                                            repository.syncWithServer()
                                            teachersState = repository.getTeachers()
                                        }
                                    },
                                    onNavigateBack = {
                                        currentScreen = "settings"
                                    }
                                )
                            }
                        }
                    }

                    // --- QUICK ACTION FAB DIALOG SHEET ---
                    if (showQuickActionSheet) {
                        ModalBottomSheet(
                            onDismissRequest = { showQuickActionSheet = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = 40.dp, top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Quick Actions",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                // Enroll Student Action
                                Button(
                                    onClick = {
                                        showQuickActionSheet = false
                                        studentToEdit = null
                                        showEnrollSheetFromFab = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add Student")
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = "Enroll New Student", fontWeight = FontWeight.Bold)
                                }

                                // Record Fee Payment Action
                                Button(
                                    onClick = {
                                        showQuickActionSheet = false
                                        showPaymentSheetFromFab = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Payment, contentDescription = "Record Fee")
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(text = "Record Fee Payment", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Secondary forms sheets triggered from FAB / click
                    if (showEnrollSheetFromFab) {
                        ModalBottomSheet(
                            onDismissRequest = {
                                showEnrollSheetFromFab = false
                                studentToEdit = null
                            },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        ) {
                            EnrollStudentForm(
                                studentToEdit = studentToEdit,
                                onEnroll = { student ->
                                    coroutineScope.launch {
                                        if (studentToEdit != null) {
                                            repository.updateStudent(student)
                                            if (selectedStudentForProfile?.id == student.id) {
                                                selectedStudentForProfile = student
                                            }
                                        } else {
                                            repository.addStudent(student)
                                        }
                                        studentsState = repository.getStudents()
                                        paymentsState = repository.getPayments()
                                        showEnrollSheetFromFab = false
                                        studentToEdit = null
                                        Toast.makeText(applicationContext, "Saved successfully!", Toast.LENGTH_SHORT).show()
                                        repository.syncWithServer()
                                        studentsState = repository.getStudents()
                                        paymentsState = repository.getPayments()
                                    }
                                },
                                onClose = {
                                    showEnrollSheetFromFab = false
                                    studentToEdit = null
                                }
                            )
                        }
                    }

                    if (showPaymentSheetFromFab) {
                        ModalBottomSheet(
                            onDismissRequest = { showPaymentSheetFromFab = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        ) {
                            QuickPaymentSelectorSheet(
                                students = studentsState.filter { it.status == "active" },
                                payments = paymentsState,
                                onRecordPayment = { payment ->
                                    coroutineScope.launch {
                                        repository.addPayment(payment)
                                        paymentsState = repository.getPayments()
                                        showPaymentSheetFromFab = false
                                        Toast.makeText(applicationContext, "Fee recorded successfully!", Toast.LENGTH_SHORT).show()
                                        // Show receipt sheet immediately
                                        val recStudent = studentsState.find { it.id == payment.studentId }
                                        if (recStudent != null) {
                                            selectedPaymentForReceipt = payment
                                            selectedStudentForReceipt = recStudent
                                            showReceiptSheetFromPayments = true
                                        }
                                        repository.syncWithServer()
                                        paymentsState = repository.getPayments()
                                    }
                                },
                                onClose = { showPaymentSheetFromFab = false }
                            )
                        }
                    }

                    if (showPaymentSheetFromDues && selectedStudentForPayment != null) {
                        ModalBottomSheet(
                            onDismissRequest = { showPaymentSheetFromDues = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                        ) {
                            RecordPaymentForm(
                                student = selectedStudentForPayment!!,
                                month = selectedMonthForPayment,
                                alreadyPaidAmount = paymentsState.filter { it.studentId == selectedStudentForPayment!!.id && it.month == selectedMonthForPayment }.sumOf { it.amount },
                                onRecord = { payment ->
                                    coroutineScope.launch {
                                        repository.addPayment(payment)
                                        paymentsState = repository.getPayments()
                                        showPaymentSheetFromDues = false
                                        Toast.makeText(applicationContext, "Fee recorded successfully!", Toast.LENGTH_SHORT).show()
                                        // Show receipt sheet immediately
                                        selectedPaymentForReceipt = payment
                                        selectedStudentForReceipt = selectedStudentForPayment
                                        showReceiptSheetFromPayments = true
                                        repository.syncWithServer()
                                        paymentsState = repository.getPayments()
                                    }
                                },
                                onClose = { showPaymentSheetFromDues = false }
                            )
                        }
                    }

                    if (showReceiptSheetFromPayments && selectedPaymentForReceipt != null && selectedStudentForReceipt != null) {
                        ModalBottomSheet(
                            onDismissRequest = { showReceiptSheetFromPayments = false },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
                            PaymentReceiptSheet(
                                payment = selectedPaymentForReceipt!!,
                                student = selectedStudentForReceipt!!,
                                centerName = centerName.value,
                                onDismiss = { showReceiptSheetFromPayments = false }
                            )
                        }
                    }

                    // ── Center Name Edit Dialog ──
                    if (showEditCenterNameDialog) {
                        AlertDialog(
                            onDismissRequest = { showEditCenterNameDialog = false },
                            title = { Text("Edit Center Name", fontWeight = FontWeight.Bold, color = TextDark) },
                            text = {
                                OutlinedTextField(
                                    value = editCenterNameText,
                                    onValueChange = { editCenterNameText = it },
                                    label = { Text("Center Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black,
                                        focusedBorderColor = OrangeBrand,
                                        unfocusedBorderColor = Color(0xFFCBD5E1)
                                    )
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    val trimmed = editCenterNameText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        centerName.value = trimmed
                                        sharedPrefs.edit().putString("center_name", trimmed).apply()
                                    }
                                    showEditCenterNameDialog = false
                                }) { Text("Save", color = OrangeBrand, fontWeight = FontWeight.Bold) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showEditCenterNameDialog = false }) {
                                    Text("Cancel", color = TextGray)
                                }
                            },
                            containerColor = Color.White,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        }
    }

    private fun getStudentsCsv(students: List<StudentDto>): String {
        if (students.isEmpty()) return "No data"
        val header = "ID,Name,Parent Name,Phone,Fees,Joining Date,Status\n"
        val rows = students.map {
            "${it.id ?: ""},${it.name},${it.parentName},+91${it.phone},${it.fees},${it.joiningDate},${it.status}"
        }
        return header + rows.joinToString("\n")
    }

    private fun getPaymentsCsv(students: List<StudentDto>, payments: List<PaymentDto>): String {
        if (payments.isEmpty()) return "No data"
        val header = "ID,Student ID,Student Name,Amount,Month,Payment Date,Payment Method,Remarks\n"
        val rows = payments.map { payment ->
            val sName = students.find { it.id == payment.studentId }?.name ?: "Unknown"
            "${payment.id ?: ""},${payment.studentId},$sName,${payment.amount},${payment.month},${payment.paymentDate},${payment.paymentMethod},${payment.remarks ?: ""}"
        }
        return header + rows.joinToString("\n")
    }

    private fun saveLogoToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val logoDir = File(context.filesDir, "logo")
            if (!logoDir.exists()) {
                logoDir.mkdirs()
            }
            val destFile = File(logoDir, "custom_logo.png")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                destFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

@Composable
fun RowScope.NavigationIconItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    NavItem(icon, label, isSelected, onClick)
}

@Composable
fun RowScope.NavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    // Smooth transitions for colors
    val animatedIconColor by animateColorAsState(
        targetValue = if (isSelected) OrangeBrand else TextGray,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "iconColor"
    )
    // Smoothly animate indicator pill scale/alpha
    val indicatorScale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = 0.65f, // beautiful spring bounce
            stiffness = Spring.StiffnessLow
        ),
        label = "indicatorScale"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "indicatorAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, // Premium iOS style: no rectangular grey focus boxes
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(36.dp)
        ) {
            // Pill indicator background
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(56.dp)
                    .graphicsLayer {
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                        alpha = indicatorAlpha
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(OrangeBrand.copy(alpha = 0.15f))
            )
            
            // Icon
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = animatedIconColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun QuickPaymentSelectorSheet(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    onRecordPayment: (PaymentDto) -> Unit,
    onClose: () -> Unit
) {
    var selectedStudent by remember { mutableStateOf<StudentDto?>(null) }
    val currentMonth = remember { SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) }
    var selectedMonth by remember { mutableStateOf(currentMonth) }

    if (selectedStudent == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp, top = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Select Student to Pay", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                IconButton(onClick = onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (students.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    Text(text = "No students enrolled.", color = TextGray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(students) { student ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .clickable { selectedStudent = student }
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = student.name, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(text = "₹${student.fees}", color = OrangeBrand, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    } else {
        RecordPaymentForm(
            student = selectedStudent!!,
            month = selectedMonth,
            alreadyPaidAmount = payments.filter { it.studentId == selectedStudent!!.id && it.month == selectedMonth }.sumOf { it.amount },
            onRecord = onRecordPayment,
            onClose = onClose
        )
    }
}