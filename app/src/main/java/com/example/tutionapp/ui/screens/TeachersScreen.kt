package com.example.tutionapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.TeacherDto
import com.example.tutionapp.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeachersScreen(
    teachers: List<TeacherDto>,
    onAddTeacher: (TeacherDto) -> Unit,
    onUpdateTeacher: (TeacherDto) -> Unit,
    onDeleteTeacher: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var showEnrollSheet by remember { mutableStateOf(false) }
    var teacherToEdit by remember { mutableStateOf<TeacherDto?>(null) }

    val activeTeachers = remember(teachers) { teachers.filter { it.status == "active" } }
    val totalActiveCount = activeTeachers.size
    val totalSalaries = remember(activeTeachers) { activeTeachers.sumOf { it.salary } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ── HEADER ──────────────────────────────────────────────────────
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
                    text = "Manage Teachers",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // Add button header alternative
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            teacherToEdit = null
                            showEnrollSheet = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = OrangeBrand,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // ── EXPENSES SUMMARY CARDS ──────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TeacherMetricCard(
                    title = "Active Teachers",
                    value = "$totalActiveCount",
                    icon = Icons.Default.People,
                    iconBg = OrangeBrand.copy(alpha = 0.12f),
                    iconColor = OrangeBrand,
                    modifier = Modifier.weight(1f)
                )

                TeacherMetricCard(
                    title = "Total Salary Expenses",
                    value = "₹%,d".format(totalSalaries),
                    icon = Icons.Default.AccountBalanceWallet,
                    iconBg = Color(0xFFFEE2E2),
                    iconColor = RedPending,
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // ── TEACHERS LIST ───────────────────────────────────────────────
            Text(
                text = "Hired Teachers Registry",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )

            if (teachers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = TextGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No teachers hired yet",
                            color = TextGray,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(teachers) { teacher ->
                        val isActive = teacher.status == "active"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                              ) {
                                // Initials circle
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(if (isActive) OrangeBrand.copy(alpha = 0.12f) else Color(0xFFE2E8F0)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = teacher.name.take(2).uppercase(),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) OrangeBrand else TextGray
                                    )
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = teacher.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        // Status badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isActive) Color(0xFFD1FAE5) else Color(0xFFF1F5F9))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (isActive) "Active" else "Inactive",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) GreenPaid else TextGray
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Salary: ₹%,d / month".format(teacher.salary),
                                        fontSize = 12.sp,
                                        color = if (isActive) RedPending else TextGray,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Phone: ${teacher.phone.takeIf { it.isNotEmpty() } ?: "N/A"}",
                                        fontSize = 11.sp,
                                        color = TextGray
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Status Toggle Quick Action
                                    IconButton(
                                        onClick = {
                                            val nextStatus = if (isActive) "inactive" else "active"
                                            onUpdateTeacher(teacher.copy(status = nextStatus))
                                            Toast.makeText(context, "Teacher status updated", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isActive) Icons.Default.ToggleOn else Icons.Default.ToggleOff,
                                            contentDescription = "Toggle status",
                                            tint = if (isActive) GreenPaid else TextGray,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    // Edit Button
                                    IconButton(
                                        onClick = {
                                            teacherToEdit = teacher
                                            showEnrollSheet = true
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Edit Profile",
                                            tint = OrangeBrand,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Delete Button
                                    IconButton(
                                        onClick = {
                                            teacher.id?.let { onDeleteTeacher(it) }
                                            Toast.makeText(context, "${teacher.name} deleted", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = RedPending,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── ENROLL / EDIT TEACHER BOTTOM SHEET ─────────────────────────────
        if (showEnrollSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showEnrollSheet = false
                    teacherToEdit = null
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                TeacherForm(
                    teacherToEdit = teacherToEdit,
                    onSave = { name, salary, phone, status ->
                        val item = TeacherDto(
                            id = teacherToEdit?.id,
                            name = name,
                            salary = salary,
                            phone = phone,
                            status = status,
                            isSynced = false
                        )
                        if (teacherToEdit != null) {
                            onUpdateTeacher(item)
                            Toast.makeText(context, "Updated successfully!", Toast.LENGTH_SHORT).show()
                        } else {
                            onAddTeacher(item)
                            Toast.makeText(context, "Teacher enrolled successfully!", Toast.LENGTH_SHORT).show()
                        }
                        showEnrollSheet = false
                        teacherToEdit = null
                    },
                    onClose = {
                        showEnrollSheet = false
                        teacherToEdit = null
                    }
                )
            }
        }
    }
}

@Composable
private fun TeacherMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 10.sp, color = TextGray)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherForm(
    teacherToEdit: TeacherDto?,
    onSave: (String, Int, String, String) -> Unit,
    onClose: () -> Unit
) {
    var name by remember { mutableStateOf(teacherToEdit?.name ?: "") }
    var salary by remember { mutableStateOf(teacherToEdit?.salary?.toString() ?: "") }
    var phone by remember { mutableStateOf(teacherToEdit?.phone ?: "") }
    var isActive by remember { mutableStateOf(teacherToEdit?.status == "active" || teacherToEdit == null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (teacherToEdit != null) "Edit Teacher Details" else "Enroll Hired Teacher",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextGray)
            }
        }

        HorizontalDivider(color = Color(0xFFF1F5F9))

        // Name
        Column {
            Text(text = "Teacher's Full Name", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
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
        }

        // Salary
        Column {
            Text(text = "Monthly Salary (₹)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = salary,
                onValueChange = { salary = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
        }

        // Phone
        Column {
            Text(text = "WhatsApp / Contact Phone", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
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
        }

        // Status Switch Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Active Status", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text(text = "Inactive teachers salaries will not be deducted.", fontSize = 11.sp, color = TextGray)
            }
            Switch(
                checked = isActive,
                onCheckedChange = { isActive = it }
            )
        }

        Spacer(Modifier.height(8.dp))

        // Submit Button
        Button(
            onClick = {
                val salInt = salary.toIntOrNull()
                if (name.trim().isEmpty()) {
                    // validation
                    return@Button
                }
                if (salInt == null || salInt < 0) {
                    // validation
                    return@Button
                }
                onSave(name.trim(), salInt, phone.trim(), if (isActive) "active" else "inactive")
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
            shape = RoundedCornerShape(12.dp),
            enabled = name.trim().isNotEmpty() && salary.trim().isNotEmpty()
        ) {
            Icon(imageVector = Icons.Default.Check, contentDescription = "Check")
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = if (teacherToEdit != null) "Update Teacher Record" else "Enroll Teacher", fontWeight = FontWeight.Bold)
        }
    }
}
