package com.example.tutionapp.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.BgApp
import com.example.tutionapp.ui.theme.OrangeBrand
import com.example.tutionapp.ui.theme.GreenPaid
import com.example.tutionapp.ui.theme.RedPending
import com.example.tutionapp.ui.theme.TextDark
import com.example.tutionapp.ui.theme.TextGray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentManagementScreen(
    students: List<StudentDto>,
    onEnrollStudent: (StudentDto) -> Unit,
    onUpdateStudent: (StudentDto) -> Unit,
    onDeleteStudent: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Active", "Inactive"
    var expandedStudentId by remember { mutableStateOf<Int?>(null) }

    // Enrollment Sheet state
    var showEnrollSheet by remember { mutableStateOf(false) }
    var studentToEdit by remember { mutableStateOf<StudentDto?>(null) }

    // Filter students
    val filteredStudents = students.filter { student ->
        val matchesSearch = student.name.contains(searchQuery, ignoreCase = true) ||
                student.parentName.contains(searchQuery, ignoreCase = true) ||
                student.phone.contains(searchQuery)
        val matchesFilter = when (selectedFilter) {
            "Active" -> student.status == "active"
            "Inactive" -> student.status == "inactive"
            else -> true
        }
        matchesSearch && matchesFilter
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp) // Space for navigation
        ) {
            // --- HEADER ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onNavigateBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = TextDark,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "Manage Students",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // Add button to open Bottom Sheet directly
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(OrangeBrand)
                        .clickable { showEnrollSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Enroll",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // --- SEARCH BAR ---
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = "Search by name or contact number...", color = TextGray, fontSize = 14.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = TextGray) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = Color(0xFFCBD5E1),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            // --- FILTER CHIPS ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip("All", selectedFilter == "All") { selectedFilter = "All" }
                FilterChip("Active", selectedFilter == "Active") { selectedFilter = "Active" }
                FilterChip("Inactive", selectedFilter == "Inactive") { selectedFilter = "Inactive" }
            }

            // --- STUDENTS LIST ---
            if (filteredStudents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No students match your query.", color = TextGray, fontSize = 14.sp)
                }
            } else {
                val groupedStudents = remember(filteredStudents) {
                    val families = mutableMapOf<String, MutableList<StudentDto>>()
                    val singles = mutableListOf<StudentDto>()
                    
                    filteredStudents.forEach { student ->
                        val family = student.familyGroup
                        if (!family.isNullOrBlank()) {
                            families.getOrPut(family.trim()) { mutableListOf() }.add(student)
                        } else {
                            singles.add(student)
                        }
                    }
                    Pair(families, singles)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Grouped Families
                    groupedStudents.first.forEach { (familyName, siblings) ->
                        item(key = "family_$familyName") {
                            FamilyGroupCard(
                                familyName = familyName,
                                siblings = siblings,
                                expandedStudentId = expandedStudentId,
                                onStudentClick = { id ->
                                    expandedStudentId = if (expandedStudentId == id) null else id
                                },
                                onDeleteStudent = { id ->
                                    onDeleteStudent(id)
                                    expandedStudentId = null
                                },
                                onEditStudent = { student ->
                                    studentToEdit = student
                                    showEnrollSheet = true
                                }
                            )
                        }
                    }

                    // 2. Single Students
                    items(groupedStudents.second, key = { "student_${it.id}" }) { student ->
                        val isExpanded = expandedStudentId == student.id
                        StudentCard(
                            student = student,
                            isExpanded = isExpanded,
                            onCardClick = {
                                expandedStudentId = if (isExpanded) null else student.id
                            },
                            onDelete = {
                                student.id?.let { onDeleteStudent(it) }
                                expandedStudentId = null
                            },
                            onEdit = {
                                studentToEdit = student
                                showEnrollSheet = true
                            }
                        )
                    }
                }
            }
        }

        // --- ENROLL BOTTOM SHEET ---
        if (showEnrollSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showEnrollSheet = false
                    studentToEdit = null
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                EnrollStudentForm(
                    studentToEdit = studentToEdit,
                    onEnroll = { student ->
                        if (studentToEdit != null) {
                            onUpdateStudent(student)
                        } else {
                            onEnrollStudent(student)
                        }
                        showEnrollSheet = false
                        studentToEdit = null
                    },
                    onClose = {
                        showEnrollSheet = false
                        studentToEdit = null
                    }
                )
            }
        }
    }
}

@Composable
fun FilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) OrangeBrand else Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isSelected) Color.White else TextDark,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StudentCard(
    student: StudentDto,
    isExpanded: Boolean,
    onCardClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp))
            .animateContentSize()
            .clickable { onCardClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Circle initials avatar
                    val initials = student.name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0F2FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = OrangeBrand,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = student.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Class ${student.classLevel}",
                                    fontSize = 10.sp,
                                    color = TextGray,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "Parent: ${student.parentName}",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${student.fees}/mo",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OrangeBrand
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (student.status == "active") Color(0xFFD1FAE5) else Color(0xFFF1F5F9))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = student.status.replaceFirstChar { it.uppercase() },
                            fontSize = 9.sp,
                            color = if (student.status == "active") GreenPaid else TextGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Expanded actions
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = Color(0xFFF1F5F9))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "WhatsApp Contact", fontSize = 10.sp, color = TextGray)
                        Text(text = "+91 ${student.phone}", fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Joining Date", fontSize = 10.sp, color = TextGray)
                        Text(text = student.joiningDate, fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEF2F2)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = RedPending, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Delete", color = RedPending, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = OrangeBrand, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Edit Profile", color = OrangeBrand, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EnrollStudentForm(
    studentToEdit: StudentDto? = null,
    onEnroll: (StudentDto) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(studentToEdit?.name ?: "") }
    var parentName by remember { mutableStateOf(studentToEdit?.parentName ?: "") }
    var phone by remember { mutableStateOf(studentToEdit?.phone ?: "") }
    var fees by remember { mutableStateOf(studentToEdit?.fees?.toString() ?: "500") }
    var joiningDate by remember {
        mutableStateOf(studentToEdit?.joiningDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    }
    var status by remember { mutableStateOf(studentToEdit?.status ?: "active") }
    var classLevel by remember { mutableStateOf(studentToEdit?.classLevel?.toString() ?: "10") }
    var familyGroup by remember { mutableStateOf(studentToEdit?.familyGroup ?: "") }

    // Contacts Picker configuration
    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact(),
        onResult = { uri ->
            if (uri != null) {
                val details = getContactDetails(context, uri)
                if (details != null) {
                    name = details.first
                    phone = details.second
                    Toast.makeText(context, "Imported from contacts: ${details.first}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not fetch contact details.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )

    // Permission launcher for contacts
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                pickContactLauncher.launch(null)
            } else {
                Toast.makeText(context, "Contacts permission is required to import.", Toast.LENGTH_LONG).show()
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 40.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (studentToEdit != null) "Edit Student Details" else "Enroll New Student",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextGray)
            }
        }

        // Import Button
        Button(
            onClick = {
                val check = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
                if (check == PackageManager.PERMISSION_GRANTED) {
                    pickContactLauncher.launch(null)
                } else {
                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Default.Contacts, contentDescription = "Import", tint = OrangeBrand)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Import from Device Contacts", color = OrangeBrand, fontWeight = FontWeight.Bold)
        }

        Divider(color = Color(0xFFF1F5F9))

        // Student Name Field
        Column {
            Text(text = "Student Full Name", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = OrangeBrand,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
        }

        // Class / Grade Field
        Column {
            Text(text = "Class / Grade (e.g. 10)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = classLevel,
                onValueChange = { classLevel = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = OrangeBrand,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
        }

        // Parent Name Field
        Column {
            Text(text = "Parent's Name", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = parentName,
                onValueChange = { parentName = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = OrangeBrand,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
        }

        // Family / Sibling Group Name Field
        Column {
            Text(text = "Family / Sibling Group Name (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = familyGroup,
                onValueChange = { familyGroup = it },
                singleLine = true,
                placeholder = { Text(text = "e.g. Roy Family (to group siblings together)", color = TextGray) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = OrangeBrand,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
        }

        // Phone Field
        Column {
            Text(text = "WhatsApp Number", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                singleLine = true,
                placeholder = { Text(text = "Enter 10 digit phone number", color = TextGray) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = OrangeBrand,
                    unfocusedBorderColor = Color(0xFFCBD5E1)
                )
            )
        }

        // Fees and Joining Date Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Monthly Fees (₹)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = fees,
                    onValueChange = { fees = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextDark,
                        unfocusedTextColor = TextDark,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = OrangeBrand,
                        unfocusedBorderColor = Color(0xFFCBD5E1)
                    )
                )
            }
            Column(modifier = Modifier.weight(1.2f)) {
                Text(text = "Joining Date", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = joiningDate,
                    onValueChange = { joiningDate = it },
                    singleLine = true,
                    placeholder = { Text(text = "YYYY-MM-DD", color = TextGray) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextDark,
                        unfocusedTextColor = TextDark,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = OrangeBrand,
                        unfocusedBorderColor = Color(0xFFCBD5E1)
                    )
                )
            }
        }

        // Status selection (only when editing)
        if (studentToEdit != null) {
            Column {
                Text(text = "Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { status = "active" }
                    ) {
                        RadioButton(
                            selected = status == "active",
                            onClick = { status = "active" },
                            colors = RadioButtonDefaults.colors(selectedColor = OrangeBrand)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Active", fontSize = 14.sp, color = TextDark)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { status = "inactive" }
                    ) {
                        RadioButton(
                            selected = status == "inactive",
                            onClick = { status = "inactive" },
                            colors = RadioButtonDefaults.colors(selectedColor = OrangeBrand)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Inactive", fontSize = 14.sp, color = TextDark)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Submit Button
        Button(
            onClick = {
                if (name.isEmpty() || parentName.isEmpty() || phone.isEmpty()) {
                    Toast.makeText(context, "Please fill in all mandatory fields.", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                
                // Format phone number to clean digits
                var cleanPhone = phone.replace(Regex("[^0-9]"), "")
                // Standardize +91 if length is 10
                if (cleanPhone.length == 10) {
                    cleanPhone = "91$cleanPhone"
                }

                val parsedFees = fees.toIntOrNull() ?: 500
                val parsedClass = classLevel.toIntOrNull() ?: 10

                val updatedStudent = StudentDto(
                    id = studentToEdit?.id,
                    name = name,
                    parentName = parentName,
                    phone = cleanPhone,
                    fees = parsedFees,
                    joiningDate = joiningDate,
                    status = status,
                    classLevel = parsedClass,
                    familyGroup = if (familyGroup.isBlank()) null else familyGroup.trim()
                )
                onEnroll(updatedStudent)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(
                text = if (studentToEdit != null) "Save Changes" else "Enroll Student",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

// Contacts querying helper
fun getContactDetails(context: Context, contactUri: Uri): Pair<String, String>? {
    var name = ""
    var phoneNumber = ""
    val contentResolver = context.contentResolver

    contentResolver.query(contactUri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
            if (nameIndex != -1) {
                name = cursor.getString(nameIndex)
            }

            val hasPhoneIndex = cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
            val idIndex = cursor.getColumnIndex(ContactsContract.Contacts._ID)

            if (hasPhoneIndex != -1 && idIndex != -1) {
                val hasPhone = cursor.getInt(hasPhoneIndex) > 0
                val contactId = cursor.getString(idIndex)

                if (hasPhone) {
                    val phoneCursor = contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        null,
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                        arrayOf(contactId),
                        null
                    )
                    phoneCursor?.use { pCursor ->
                        if (pCursor.moveToFirst()) {
                            val numberIndex = pCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (numberIndex != -1) {
                                phoneNumber = pCursor.getString(numberIndex)
                            }
                        }
                    }
                }
            }
        }
    }

    // Clean phone number format
    val cleanNumber = phoneNumber.replace(Regex("[\\s\\-\\(\\)]"), "")
    
    return if (name.isNotEmpty() || cleanNumber.isNotEmpty()) {
        Pair(name, cleanNumber)
    } else {
        null
    }
}

@Composable
fun FamilyGroupCard(
    familyName: String,
    siblings: List<StudentDto>,
    expandedStudentId: Int?,
    onStudentClick: (Int) -> Unit,
    onDeleteStudent: (Int) -> Unit,
    onEditStudent: (StudentDto) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(24.dp))
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header clickable to expand siblings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0F2FE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.People, contentDescription = "Family", tint = OrangeBrand, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = familyName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text(text = "${siblings.size} Sibling${if (siblings.size > 1) "s" else ""}", fontSize = 11.sp, color = TextGray)
                    }
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    val totalFees = siblings.sumOf { it.fees }
                    Text(text = "₹$totalFees/mo", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = OrangeBrand)
                    Text(text = "Total Family Fees", fontSize = 9.sp, color = TextGray)
                }
            }
            
            // Siblings list inside the family group
            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))
                
                siblings.forEachIndexed { index, student ->
                    val isStudentExpanded = expandedStudentId == student.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { student.id?.let { onStudentClick(it) } },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = student.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFFF1F5F9))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = "Class ${student.classLevel}", fontSize = 9.sp, color = TextGray, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Text(text = "Parent: ${student.parentName}", fontSize = 11.sp, color = TextGray)
                            }
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "₹${student.fees}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = if (isStudentExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Expand child details",
                                    tint = TextGray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        
                        if (isStudentExpanded) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "WhatsApp Contact", fontSize = 10.sp, color = TextGray)
                                    Text(text = "+91 ${student.phone}", fontSize = 12.sp, color = TextDark, fontWeight = FontWeight.Medium)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Joining Date", fontSize = 10.sp, color = TextGray)
                                    Text(text = student.joiningDate, fontSize = 12.sp, color = TextDark, fontWeight = FontWeight.Medium)
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { student.id?.let { onDeleteStudent(it) } },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEF2F2)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = RedPending, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Delete", color = RedPending, fontSize = 11.sp)
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))
                                
                                Button(
                                    onClick = { onEditStudent(student) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = OrangeBrand, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "Edit", color = OrangeBrand, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                    
                    if (index < siblings.size - 1) {
                        HorizontalDivider(color = Color(0xFFF8FAFC))
                    }
                }
            }
        }
    }
}
