package com.example.tutionapp.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

private fun getLast12Months(): List<String> {
    val list = mutableListOf<String>()
    val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    val cal = Calendar.getInstance()
    for (i in 0 until 12) {
        list.add(sdf.format(cal.time))
        cal.add(Calendar.MONTH, -1)
    }
    return list.reversed() // oldest first
}

private fun formatMonthShort(ym: String): String = try {
    SimpleDateFormat("MMM", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentProfileScreen(
    student: StudentDto,
    payments: List<PaymentDto>,
    onEditStudent: (StudentDto) -> Unit,
    onDeleteStudent: (Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    // Filter payments for this specific student
    val studentPayments = remember(payments, student) {
        payments.filter { it.studentId == student.id }.sortedByDescending { it.paymentDate }
    }

    val totalPaid = remember(studentPayments) { studentPayments.sumOf { it.amount } }

    // Compute dynamic pending dues from joining month up to current month
    val totalPending = remember(student, payments) {
        val sdfYM = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val currentYM = sdfYM.format(Date())
        val joiningYM = student.joiningDate.take(7)

        val months = mutableListOf<String>()
        try {
            val startCal = Calendar.getInstance().apply { time = sdfYM.parse(joiningYM) ?: Date() }
            val endCal = Calendar.getInstance().apply { time = sdfYM.parse(currentYM) ?: Date() }
            while (!startCal.after(endCal)) {
                months.add(sdfYM.format(startCal.time))
                startCal.add(Calendar.MONTH, 1)
            }
        } catch (e: Exception) {
            months.add(currentYM)
        }

        var pending = 0
        if (student.status == "active") {
            for (month in months) {
                val paidForMonth = payments
                    .filter { it.studentId == student.id && it.month == month }
                    .sumOf { it.amount }
                if (paidForMonth < student.fees) {
                    pending += (student.fees - paidForMonth)
                }
            }
        }
        pending
    }

    val collectionRate = remember(totalPaid, totalPending) {
        val totalExpected = totalPaid + totalPending
        if (totalExpected > 0) (totalPaid * 100 / totalExpected) else 100
    }

    val timelineMonths = remember { getLast12Months() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 40.dp)
    ) {
        // ── HEADER ──────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onNavigateBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = TextDark, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text("Student Profile", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
            }

            // Edit Profile Button
            IconButton(onClick = { onEditStudent(student) }) {
                Icon(Icons.Default.Edit, "Edit Profile", tint = OrangeBrand)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── STUDENT HERO CARD ───────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(3.dp, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Initials Avatar
                val initials = student.name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(OrangeBrand.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = initials, color = OrangeBrand, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))

                Text(text = student.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF1F5F9))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(text = "Class ${student.classLevel}", fontSize = 11.sp, color = TextGray, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (student.status == "active") Color(0xFFD1FAE5) else Color(0xFFF1F5F9))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = student.status.replaceFirstChar { it.uppercase() },
                            fontSize = 10.sp,
                            color = if (student.status == "active") GreenPaid else TextGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9))
                Spacer(Modifier.height(16.dp))

                // Detail Rows
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileInfoRow(Icons.Default.Person, "Parent's Name", student.parentName)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Phone, null, tint = TextGray, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("WhatsApp Contact", fontSize = 10.sp, color = TextGray)
                                Text("+91 ${student.phone}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            }
                        }

                        // WhatsApp Chat Button
                        IconButton(
                            onClick = {
                                val url = "https://api.whatsapp.com/send?phone=+${student.phone}"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF25D366))
                        ) {
                            Icon(Icons.Default.Message, "Chat", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    ProfileInfoRow(Icons.Default.CalendarToday, "Joining Date", student.joiningDate)

                    if (!student.familyGroup.isNullOrBlank()) {
                        ProfileInfoRow(Icons.Default.People, "Sibling Group", student.familyGroup)
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── METRIC SUMMARY CARDS ────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsMetricCard("Total Paid", "₹%,d".format(totalPaid), GreenPaid, Modifier.weight(1f))
            AnalyticsMetricCard("Total Pending", "₹%,d".format(totalPending), RedPending, Modifier.weight(1f))
            AnalyticsMetricCard("Collection Rate", "$collectionRate%", OrangeBrand, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        // ── 12-MONTH TIMELINE ────────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(3.dp, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = "12-Month Payment Timeline", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(16.dp))

                // Render in a 4-column grid
                val chunked = timelineMonths.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    chunked.forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowMonths.forEach { ym ->
                                val paidForMonth = payments
                                    .filter { it.studentId == student.id && it.month == ym }
                                    .sumOf { it.amount }

                                val isEnrolled = ym >= student.joiningDate.take(7)

                                val statusColor = when {
                                    !isEnrolled -> Color(0xFFF1F5F9) // N/A gray
                                    paidForMonth >= student.fees -> GreenPaid
                                    paidForMonth > 0 -> Color(0xFFF59E0B) // Yellow
                                    else -> RedPending
                                }

                                val textColor = if (!isEnrolled) TextGray else Color.White

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(statusColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = formatMonthShort(ym),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        if (isEnrolled) {
                                            Text(
                                                text = "₹$paidForMonth",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        } else {
                                            Text(
                                                text = "N/A",
                                                fontSize = 9.sp,
                                                color = TextGray
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── PAYMENT LOGS ───────────────────────────────────────────────
        Text(
            text = "Payment History",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        if (studentPayments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No payment transactions recorded for this student.", color = TextGray, fontSize = 13.sp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                studentPayments.forEach { payment ->
                    PaymentHistoryRow(payment)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── DELETE BUTTON ────────────────────────────────────────────────
        Button(
            onClick = { showDeleteConfirmDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEF2F2)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(52.dp)
        ) {
            Icon(Icons.Default.Delete, "Delete Student", tint = RedPending)
            Spacer(Modifier.width(8.dp))
            Text("Delete Student Profile", color = RedPending, fontWeight = FontWeight.Bold)
        }
    }

    // Delete confirmation dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Student?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete ${student.name}? All payment records will be permanently removed. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    student.id?.let { onDeleteStudent(it) }
                    showDeleteConfirmDialog = false
                }) {
                    Text("Delete", color = RedPending, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = TextGray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun ProfileInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = TextGray, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, fontSize = 10.sp, color = TextGray)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
        }
    }
}

@Composable
private fun AnalyticsMetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, fontSize = 10.sp, color = TextGray)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun PaymentHistoryRow(payment: PaymentDto) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = formatMonthShort(payment.month) + " Tuition Fee",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "Paid on ${payment.paymentDate}",
                    fontSize = 11.sp,
                    color = TextGray
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "+ ₹%,d".format(payment.amount),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GreenPaid
                )
                Text(
                    text = payment.paymentMethod,
                    fontSize = 10.sp,
                    color = TextGray
                )
            }
        }
    }
}
