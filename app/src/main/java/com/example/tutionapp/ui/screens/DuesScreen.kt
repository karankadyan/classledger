package com.example.tutionapp.ui.screens

import android.content.Context
import android.widget.Toast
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.*
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

// ─── Data Structures & Helpers ──────────────────────────────────────────────

data class StudentDue(
    val student: StudentDto,
    val month: String, // "YYYY-MM"
    val pendingAmount: Int,
    val category: String, // "Overdue" | "Due This Week" | "Due This Month"
    val daysOverdue: Int,
    val dueDate: Date
)

private fun getYearMonthList(startDateStr: String, endDateStr: String): List<String> {
    val list = mutableListOf<String>()
    val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    try {
        val startCal = Calendar.getInstance().apply {
            time = sdf.parse(startDateStr.take(7)) ?: Date()
        }
        val endCal = Calendar.getInstance().apply {
            time = sdf.parse(endDateStr.take(7)) ?: Date()
        }
        while (!startCal.after(endCal)) {
            list.add(sdf.format(startCal.time))
            startCal.add(Calendar.MONTH, 1)
        }
    } catch (e: Exception) {
        // Fallback to current YM
        list.add(endDateStr.take(7))
    }
    return list
}

private fun calculateStudentDues(
    students: List<StudentDto>,
    payments: List<PaymentDto>
): List<StudentDue> {
    val sdfYM = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    val sdfFull = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    val currentYM = sdfYM.format(today)
    val duesList = mutableListOf<StudentDue>()

    val activeStudents = students.filter { it.status == "active" }

    for (student in activeStudents) {
        val joiningYM = student.joiningDate.take(7)
        // Generate months from joining until current
        val months = getYearMonthList(joiningYM, currentYM)

        // Find student billing day of month
        val billingDay = try {
            val cal = Calendar.getInstance().apply { time = sdfFull.parse(student.joiningDate) ?: Date() }
            cal.get(Calendar.DAY_OF_MONTH)
        } catch (e: Exception) {
            1
        }

        for (month in months) {
            val paidAmount = payments
                .filter { it.studentId == student.id && it.month == month }
                .sumOf { it.amount }

            if (paidAmount < student.fees) {
                val pending = student.fees - paidAmount

                // Determine due date for this specific month
                val calDue = Calendar.getInstance()
                try {
                    val year = month.substring(0, 4).toInt()
                    val monthInt = month.substring(5, 7).toInt() - 1
                    calDue.set(Calendar.YEAR, year)
                    calDue.set(Calendar.MONTH, monthInt)
                    val maxDay = calDue.getActualMaximum(Calendar.DAY_OF_MONTH)
                    calDue.set(Calendar.DAY_OF_MONTH, billingDay.coerceAtMost(maxDay))
                } catch (e: Exception) {
                    // fallback
                }
                calDue.set(Calendar.HOUR_OF_DAY, 0)
                calDue.set(Calendar.MINUTE, 0)
                calDue.set(Calendar.SECOND, 0)
                calDue.set(Calendar.MILLISECOND, 0)
                val dueDate = calDue.time

                // Categorization
                val category: String
                var daysOver = 0
                if (month < currentYM) {
                    category = "Overdue"
                    val diff = today.time - dueDate.time
                    daysOver = (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0)
                } else {
                    // Current month due date
                    val diffDays = ((dueDate.time - today.time) / (1000 * 60 * 60 * 24)).toInt()
                    if (diffDays < 0) {
                        // Past due in current month
                        val absDiff = -diffDays
                        if (absDiff <= 7) {
                            category = "Due This Week"
                        } else {
                            category = "Overdue"
                        }
                        daysOver = absDiff
                    } else if (diffDays <= 7) {
                        // Future due within 7 days
                        category = "Due This Week"
                    } else {
                        category = "Due This Month"
                    }
                }

                duesList.add(
                    StudentDue(
                        student = student,
                        month = month,
                        pendingAmount = pending,
                        category = category,
                        daysOverdue = daysOver,
                        dueDate = dueDate
                    )
                )
            }
        }
    }

    // Sort: Overdue first, then by days overdue descending
    return duesList.sortedWith(
        compareByDescending<StudentDue> { it.category == "Overdue" }
            .thenByDescending { it.category == "Due This Week" }
            .thenByDescending { it.daysOverdue }
    )
}

// ─── Screen ─────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesScreen(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    onRecordPayment: (StudentDto, String) -> Unit, // passes student and YM month
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("TutionAppPrefs", Context.MODE_PRIVATE) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // "All", "Overdue", "Due This Week", "Due This Month"

    // Load WhatsApp template
    val whatsappTemplate = remember {
        sharedPrefs.getString(
            "whatsapp_template",
            "Dear Parent, this is a reminder that the tuition fee of ₹{{pendingAmount}} for your ward {{studentName}} for the month of {{feesMonth}} is pending. Kindly clear it soon. Thank you."
        ) ?: ""
    }

    val dues = remember(students, payments) { calculateStudentDues(students, payments) }

    // Filter dues list
    val filteredDues = remember(dues, searchQuery, selectedFilter) {
        dues.filter { due ->
            val matchesSearch = due.student.name.contains(searchQuery, ignoreCase = true) ||
                    due.student.parentName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "Overdue" -> due.category == "Overdue"
                "Due This Week" -> due.category == "Due This Week"
                "Due This Month" -> due.category == "Due This Month"
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    val totalPendingAmount = remember(dues) { dues.sumOf { it.pendingAmount } }
    val pendingStudentsCount = remember(dues) { dues.map { it.student.id }.distinct().size }

    // Bulk / sequential reminder wizard state
    var bulkReminderList by remember { mutableStateOf<List<StudentDue>?>(null) }
    var bulkReminderIndex by remember { mutableIntStateOf(0) }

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
                    text = "Dues Pending",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Box(modifier = Modifier.size(44.dp)) // spacer
            }

            // ── TOP ANALYTICS CARD ──────────────────────────────────────────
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
                        Text(text = "Total Pending Dues", fontSize = 12.sp, color = TextGray)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "₹%,d".format(totalPendingAmount),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RedPending
                        )
                        Text(
                            text = "$pendingStudentsCount student${if (pendingStudentsCount != 1) "s" else ""} outstanding",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }

                    // Bulk Remind Button
                    if (dues.isNotEmpty()) {
                        Button(
                            onClick = {
                                bulkReminderList = dues
                                bulkReminderIndex = 0
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleBrand),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = "Remind All", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remind All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ── SEARCH BAR ──────────────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = "Search outstanding students...", color = TextGray, fontSize = 14.sp) },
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
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Overdue", "Due This Week", "Due This Month").forEach { filter ->
                    val isSelected = selectedFilter == filter
                    val count = when (filter) {
                        "Overdue" -> dues.count { it.category == "Overdue" }
                        "Due This Week" -> dues.count { it.category == "Due This Week" }
                        "Due This Month" -> dues.count { it.category == "Due This Month" }
                        else -> dues.size
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) BlueBrand else Color.White)
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$filter ($count)",
                            fontSize = 11.sp,
                            color = if (isSelected) Color.White else TextDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── DUES LIST ───────────────────────────────────────────────────
            if (filteredDues.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No pending dues found! 🎉" else "No matching dues.",
                        color = GreenPaid,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredDues) { due ->
                        DueCard(
                            due = due,
                            onMarkPaid = { onRecordPayment(due.student, due.month) },
                            onRemind = {
                                triggerWhatsApp(
                                    context = context,
                                    student = due.student,
                                    pendingAmount = due.pendingAmount,
                                    month = due.month,
                                    template = whatsappTemplate
                                )
                            }
                        )
                    }
                }
            }
        }

        // ── BULK REMINDER WIZARD MODAL ──
        if (bulkReminderList != null) {
            val list = bulkReminderList!!
            if (bulkReminderIndex < list.size) {
                val currentDue = list[bulkReminderIndex]
                val formattedMonth = formatMonthLabel(currentDue.month)
                var messageText = whatsappTemplate
                    .replace("{{studentName}}", currentDue.student.name)
                    .replace("{{parentName}}", currentDue.student.parentName)
                    .replace("{{pendingAmount}}", currentDue.pendingAmount.toString())
                    .replace("{{feesMonth}}", formattedMonth)

                AlertDialog(
                    onDismissRequest = { bulkReminderList = null },
                    title = {
                        Text(
                            text = "Remind All (${bulkReminderIndex + 1} of ${list.size})",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Send WhatsApp reminder to ${currentDue.student.parentName} (Parent of ${currentDue.student.name})",
                                fontSize = 13.sp,
                                color = TextDark
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = messageText,
                                    fontSize = 12.sp,
                                    color = TextDark,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                triggerWhatsApp(
                                    context = context,
                                    student = currentDue.student,
                                    pendingAmount = currentDue.pendingAmount,
                                    month = currentDue.month,
                                    template = whatsappTemplate
                                )
                                if (bulkReminderIndex < list.size - 1) {
                                    bulkReminderIndex++
                                } else {
                                    bulkReminderList = null
                                    Toast.makeText(context, "Completed bulk reminders!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)) // WhatsApp Green
                        ) {
                            Text("Send WhatsApp")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            if (bulkReminderIndex < list.size - 1) {
                                bulkReminderIndex++
                            } else {
                                bulkReminderList = null
                            }
                        }) {
                            Text("Skip", color = TextGray)
                        }
                    },
                    containerColor = Color.White,
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }
    }
}

@Composable
fun DueCard(
    due: StudentDue,
    onMarkPaid: () -> Unit,
    onRemind: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    val formattedMonth = remember(due.month) { formatMonthLabel(due.month) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp))
            .animateContentSize()
            .clickable { isExpanded = !isExpanded },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Avatar initials
                    val initials = due.student.name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RedPending.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = initials, color = RedPending, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = due.student.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Class ${due.student.classLevel}",
                                    fontSize = 10.sp,
                                    color = TextGray,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "Due for $formattedMonth",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }
                }

                // Fee info
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹${due.pendingAmount}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RedPending
                    )

                    // Category badge
                    val badgeBg = when (due.category) {
                        "Overdue" -> Color(0xFFFEE2E2)
                        "Due This Week" -> Color(0xFFFEF3C7)
                        else -> Color(0xFFEFF6FF)
                    }
                    val badgeColor = when (due.category) {
                        "Overdue" -> RedPending
                        "Due This Week" -> Color(0xFFD97706)
                        else -> BlueBrand
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (due.category == "Overdue" && due.daysOverdue > 0) "${due.daysOverdue}d overdue" else due.category,
                            fontSize = 9.sp,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Parent Name", fontSize = 10.sp, color = TextGray)
                        Text(due.student.parentName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("WhatsApp Number", fontSize = 10.sp, color = TextGray)
                        Text("+91 ${due.student.phone}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // WhatsApp Remind Button
                    Button(
                        onClick = onRemind,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8FDF0)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Remind", tint = Color(0xFF15803D), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remind", color = Color(0xFF15803D), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Mark Paid Button
                    Button(
                        onClick = onMarkPaid,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF6FF)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "Mark Paid", tint = BlueBrand, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark Paid", color = BlueBrand, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ─── Shared WhatsApp Trigger ───────────────────────────────────────────────

private fun formatMonthLabel(ym: String): String = try {
    SimpleDateFormat("MMM yyyy", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

private fun triggerWhatsApp(
    context: Context,
    student: StudentDto,
    pendingAmount: Int,
    month: String,
    template: String
) {
    try {
        val monthLabel = formatMonthLabel(month)
        val message = template
            .replace("{{studentName}}", student.name)
            .replace("{{parentName}}", student.parentName)
            .replace("{{pendingAmount}}", pendingAmount.toString())
            .replace("{{feesMonth}}", monthLabel)

        val urlEncoded = URLEncoder.encode(message, "UTF-8")
        val phone = student.phone
        val fullPhone = if (phone.startsWith("+")) phone else "+$phone"

        val intentUrl = "https://api.whatsapp.com/send?phone=$fullPhone&text=$urlEncoded"
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            data = android.net.Uri.parse(intentUrl)
            setPackage("com.whatsapp")
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            val fallback = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(intentUrl))
            context.startActivity(fallback)
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Failed to launch WhatsApp: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
