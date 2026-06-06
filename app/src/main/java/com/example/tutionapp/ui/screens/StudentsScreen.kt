package com.example.tutionapp.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentsScreen(
    students: List<StudentDto>,
    onEnrollStudent: () -> Unit,
    onSelectStudent: (StudentDto) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Active", "Inactive"

    // Filter students
    val filteredStudents = remember(students, searchQuery, selectedFilter) {
        students.filter { student ->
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
    }

    // Group siblings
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

    val totalStudents = students.size
    val activeStudents = students.count { it.status == "active" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp) // Space for bottom bar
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
                    text = "Students Directory",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Box(modifier = Modifier.size(44.dp)) // spacer
            }

            // ── TOP STATS CARD ──────────────────────────────────────────────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .shadow(3.dp, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Total Active Enrolled", fontSize = 12.sp, color = TextGray)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "%d".format(activeStudents),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = OrangeBrand
                        )
                        Text(
                            text = "$totalStudents students total in database",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }

                    // Add Student Button
                    Button(
                        onClick = onEnrollStudent,
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Student", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ── SEARCH BAR ──────────────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = "Search by name, parent, phone...", color = TextGray, fontSize = 14.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = TextGray) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFCBD5E1),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = TextDark,
                    unfocusedTextColor = TextDark
                )
            )

            // ── FILTER CHIPS ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Active", "Inactive").forEach { filter ->
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) OrangeBrand else Color.White)
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = filter,
                            fontSize = 11.sp,
                            color = if (isSelected) Color.White else TextDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── STUDENTS LIST ───────────────────────────────────────────────
            if (filteredStudents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No students found." else "No matches found.",
                        color = TextGray,
                        fontSize = 14.sp
                    )
                }
            } else {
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
                            StudentsFamilyCard(
                                familyName = familyName,
                                siblings = siblings,
                                onStudentClick = onSelectStudent
                            )
                        }
                    }

                    // 2. Single Students
                    items(groupedStudents.second, key = { "student_${it.id}" }) { student ->
                        StudentsItemCard(
                            student = student,
                            onClick = { onSelectStudent(student) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentsItemCard(
    student: StudentDto,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                        .background(OrangeBrand.copy(alpha = 0.12f)),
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
    }
}

@Composable
fun StudentsFamilyCard(
    familyName: String,
    siblings: List<StudentDto>,
    onStudentClick: (StudentDto) -> Unit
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
                            .background(PinkAccent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.People, contentDescription = "Family", tint = PinkAccent, modifier = Modifier.size(20.dp))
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
                    Text(text = "Family Total", fontSize = 9.sp, color = TextGray)
                }
            }

            // Siblings list inside the family group
            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))

                siblings.forEachIndexed { index, student ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStudentClick(student) }
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open Profile",
                                    tint = TextGray,
                                    modifier = Modifier.size(16.dp)
                                )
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
