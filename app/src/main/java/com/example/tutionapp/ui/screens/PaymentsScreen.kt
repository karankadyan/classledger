package com.example.tutionapp.ui.screens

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

private fun groupPayments(
    payments: List<PaymentDto>
): Map<String, List<PaymentDto>> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val today = Calendar.getInstance()
    val todayStr = sdf.format(today.time)

    val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }
    val yesterdayStr = sdf.format(yesterday.time)

    val currentMonthStr = todayStr.take(7) // YYYY-MM

    val grouped = linkedMapOf<String, MutableList<PaymentDto>>()
    grouped["Today"] = mutableListOf()
    grouped["Yesterday"] = mutableListOf()
    grouped["This Month"] = mutableListOf()
    grouped["Older"] = mutableListOf()

    val sorted = payments.sortedByDescending { it.paymentDate }

    for (payment in sorted) {
        val pDate = payment.paymentDate
        when {
            pDate == todayStr -> grouped["Today"]?.add(payment)
            pDate == yesterdayStr -> grouped["Yesterday"]?.add(payment)
            pDate.startsWith(currentMonthStr) -> grouped["This Month"]?.add(payment)
            else -> grouped["Older"]?.add(payment)
        }
    }

    return grouped.filter { it.value.isNotEmpty() }
}

private fun formatMonthDisplay(ym: String): String = try {
    SimpleDateFormat("MMM yyyy", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    payments: List<PaymentDto>,
    students: List<StudentDto>,
    onRecordPayment: () -> Unit,
    onSelectPayment: (PaymentDto, StudentDto) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMethodFilter by remember { mutableStateOf("All") } // "All", "UPI", "Cash"


    // Filter payments first
    val filteredPayments = remember(payments, students, searchQuery, selectedMethodFilter) {
        payments.filter { payment ->
            val studentName = students.find { it.id == payment.studentId }?.name ?: "Unknown"
            val matchesSearch = studentName.contains(searchQuery, ignoreCase = true)
            val matchesMethod = if (selectedMethodFilter == "All") true else payment.paymentMethod == selectedMethodFilter
            matchesSearch && matchesMethod
        }
    }

    // Group filtered payments
    val groupedPayments = remember(filteredPayments) { groupPayments(filteredPayments) }
    val totalVolume = remember(filteredPayments) { filteredPayments.sumOf { it.amount } }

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
                    text = "Payments History",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Box(modifier = Modifier.size(44.dp)) // spacer
            }

            // ── TOP SUMMARY CARD ────────────────────────────────────────────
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
                        Text(text = "Total Collected (Filtered)", fontSize = 12.sp, color = TextGray)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "₹%,d".format(totalVolume),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = OrangeBrand
                        )
                        Text(
                            text = "${filteredPayments.size} transaction${if (filteredPayments.size != 1) "s" else ""}",
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }

                    // Record Payment Button
                    Button(
                        onClick = onRecordPayment,
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Record", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // ── SEARCH BAR ──────────────────────────────────────────────────
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(text = "Search by student name...", color = TextGray, fontSize = 14.sp) },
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

            // ── METHOD FILTER CHIPS ─────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "UPI", "Cash").forEach { method ->

                    val isSelected = selectedMethodFilter == method
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) OrangeBrand else Color.White)
                            .clickable { selectedMethodFilter = method }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = method,
                            fontSize = 11.sp,
                            color = if (isSelected) Color.White else TextDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ── PAYMENTS LIST grouped ───────────────────────────────────────
            if (groupedPayments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No payments recorded yet." else "No transactions match your search.",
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    groupedPayments.forEach { (groupName, list) ->
                        item {
                            Text(
                                text = groupName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        items(list) { payment ->
                            val student = students.find { it.id == payment.studentId }
                            val studentName = student?.name ?: "Unknown Student"
                            PaymentItemRow(
                                payment = payment,
                                studentName = studentName,
                                onClick = {
                                    if (student != null) {
                                        onSelectPayment(payment, student)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentItemRow(
    payment: PaymentDto,
    studentName: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with initials
            val initials = studentName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").uppercase()
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OrangeBrand.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = OrangeBrand
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = studentName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = payment.paymentDate,
                        fontSize = 11.sp,
                        color = TextGray
                    )
                    Box(
                        modifier = Modifier
                            .size(3.dp)
                            .clip(CircleShape)
                            .background(TextGray)
                    )
                    Text(
                        text = formatMonthDisplay(payment.month),
                        fontSize = 11.sp,
                        color = TextGray
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "₹%,d".format(payment.amount),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GreenPaid
                    )
                    // Receipt Icon
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = "View Receipt",
                        tint = OrangeBrand,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = payment.paymentMethod,
                    fontSize = 10.sp,
                    color = TextGray
                )
            }
        }
    }
}
