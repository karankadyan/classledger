package com.example.tutionapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeeTrackingScreen(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    centerName: String = "Kadyan Tution",
    onRecordPayment: (PaymentDto) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    // Dynamic: current month and 2 prior
    val months = remember {
        val sdf = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault())
        val cal = java.util.Calendar.getInstance()
        (0 until 3).map {
            val ym = sdf.format(cal.time)
            cal.add(java.util.Calendar.MONTH, -1)
            ym
        }.reversed()
    }
    val defaultMonth = remember { months.last() }
    var activeMonthFilter by remember { mutableStateOf(defaultMonth) }

    // Selected payment state for bottom sheet
    var showPaymentSheet by remember { mutableStateOf(false) }
    var selectedStudentForPayment by remember { mutableStateOf<StudentDto?>(null) }
    var selectedMonthForPayment by remember { mutableStateOf("") }

    // Receipt state – shown after a payment is recorded
    var lastRecordedPayment by remember { mutableStateOf<PaymentDto?>(null) }
    var showReceiptSheet by remember { mutableStateOf(false) }

    val monthlyRevenue = remember(payments, activeMonthFilter) {
        payments.filter { it.month == activeMonthFilter }.sumOf { it.amount }
    }

    val yearlyRevenue = remember(payments, activeMonthFilter) {
        val activeYear = activeMonthFilter.substringBefore("-")
        payments.filter { it.month.startsWith(activeYear) }.sumOf { it.amount }
    }

    val activeStudentsCount = remember(students, activeMonthFilter) {
        students.count { it.status == "active" && it.joiningDate.take(7) <= activeMonthFilter }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 80.dp) // space for nav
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
                    text = "Fees Matrix",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // Placeholder to align header items
                Box(modifier = Modifier.size(44.dp))
            }

            // --- MONTH SELECTOR FILTER ROWS ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                months.forEach { m ->
                    val isSelected = activeMonthFilter == m
                    val label = try {
                        java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.getDefault())
                            .format(java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault()).parse(m)!!)
                    } catch (e: Exception) { m }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) OrangeBrand else Color.White)
                            .clickable { activeMonthFilter = m }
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
            }

            // --- ANALYTICS METRICS ROW ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Monthly Revenue",
                    value = "₹$monthlyRevenue",
                    tint = Color(0xFF7C3AED),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Yearly Revenue",
                    value = "₹$yearlyRevenue",
                    tint = Color(0xFF0F766E),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Students This Month",
                    value = "$activeStudentsCount",
                    tint = Color(0xFF1D4ED8),
                    modifier = Modifier.weight(1f)
                )
            }

            // --- FEES TRACKING LIST ---
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(students.filter { it.status == "active" }) { student ->
                    // Find payment state for student in the active filter month
                    val studentPaymentsForMonth = payments.filter { it.studentId == student.id && it.month == activeMonthFilter }
                    val amountPaid = studentPaymentsForMonth.sumOf { it.amount }
                    val isPaid = amountPaid >= student.fees
                    val isPartial = amountPaid > 0 && amountPaid < student.fees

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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = student.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = "Expected Monthly Fee: ₹${student.fees}",
                                    fontSize = 11.sp,
                                    color = TextGray
                                )
                            }

                            // Payment Status Box
                            val boxBg = when {
                                isPaid -> Color(0xFFD1FAE5)     // Emerald green
                                isPartial -> Color(0xFFFEF3C7)  // Yellow/Orange
                                else -> Color(0xFFFEE2E2)       // Light Red
                            }
                            val tintColor = when {
                                isPaid -> GreenPaid
                                isPartial -> Color(0xFFD97706)
                                else -> RedPending
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(boxBg)
                                    .clickable {
                                        selectedStudentForPayment = student
                                        selectedMonthForPayment = activeMonthFilter
                                        showPaymentSheet = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPaid) Icons.Default.Check else if (isPartial) Icons.Default.Add else Icons.Default.Close,
                                    contentDescription = "Status",
                                    tint = tintColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isPaid -> "Paid"
                                        isPartial -> "Part: ₹$amountPaid"
                                        else -> "Record"
                                    },
                                    fontSize = 12.sp,
                                    color = tintColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- RECORD PAYMENT SHEET ---
        if (showPaymentSheet && selectedStudentForPayment != null) {
            ModalBottomSheet(
                onDismissRequest = { showPaymentSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                RecordPaymentForm(
                    student = selectedStudentForPayment!!,
                    month = selectedMonthForPayment,
                    alreadyPaidAmount = payments.filter { it.studentId == selectedStudentForPayment!!.id && it.month == selectedMonthForPayment }.sumOf { it.amount },
                    onRecord = { payment ->
                        onRecordPayment(payment)
                        lastRecordedPayment = payment
                        showPaymentSheet = false
                        showReceiptSheet = true
                    },
                    onClose = { showPaymentSheet = false }
                )
            }
        }

        // ── RECEIPT BOTTOM SHEET ──
        if (showReceiptSheet && lastRecordedPayment != null) {
            val recStudent = students.find { it.id == lastRecordedPayment!!.studentId }
            if (recStudent != null) {
                ModalBottomSheet(
                    onDismissRequest = { showReceiptSheet = false },
                    containerColor = Color.White,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                ) {
                    PaymentReceiptSheet(
                        payment = lastRecordedPayment!!,
                        student = recStudent,
                        centerName = centerName,
                        onDismiss = { showReceiptSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
fun RecordPaymentForm(
    student: StudentDto,
    month: String,
    alreadyPaidAmount: Int,
    onRecord: (PaymentDto) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val remainingDues = maxOf(0, student.fees - alreadyPaidAmount)
    
    var amount by rememberSaveable(student.id, month) { mutableStateOf(remainingDues.toString()) }
    var paymentMethod by rememberSaveable(student.id, month) { mutableStateOf("UPI") }

    var remarks by rememberSaveable(student.id, month) { mutableStateOf("") }
    var date by rememberSaveable(student.id, month) {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    }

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
                text = "Record Fee Payment",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            IconButton(onClick = onClose) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextGray)
            }
        }

        Divider(color = Color(0xFFF1F5F9))

        // Student Info Details
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF8FAFC))
                .padding(14.dp)
        ) {
            Text(text = "Student: ${student.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
            Text(text = "Monthly Dues: ₹${student.fees}", fontSize = 12.sp, color = TextGray)
            Text(text = "Already Paid: ₹$alreadyPaidAmount", fontSize = 12.sp, color = GreenPaid, fontWeight = FontWeight.SemiBold)
            Text(text = "Pending Dues: ₹$remainingDues", fontSize = 12.sp, color = RedPending, fontWeight = FontWeight.Bold)
        }

        // Amount Input
        Column {
            Text(text = "Payment Amount (₹)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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

        // Method Selector Options Chips
        Column {
            Text(text = "Payment Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("UPI", "Cash").forEach { method ->
                    val isSelected = paymentMethod == method
                    if (isSelected) {
                        Button(
                            onClick = { paymentMethod = method },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrangeBrand,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = method, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { paymentMethod = method },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = TextDark
                            ),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = method, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Date Picker Field
        Column {
            Text(text = "Payment Date", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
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

        // Remarks Input
        Column {
            Text(text = "Remarks (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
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

        Spacer(modifier = Modifier.height(16.dp))

        // Submit Button
        Button(
            onClick = {
                val parsedAmount = amount.toIntOrNull() ?: remainingDues
                if (parsedAmount <= 0) {
                    Toast.makeText(context, "Please enter a valid amount.", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                val newPayment = PaymentDto(
                    studentId = student.id ?: 0,
                    amount = parsedAmount,
                    month = month,
                    paymentDate = date,
                    paymentMethod = paymentMethod,
                    remarks = if (remarks.isEmpty()) null else remarks
                )
                onRecord(newPayment)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
            shape = RoundedCornerShape(26.dp)
        ) {
            Text(text = "Record Payment", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                color = TextGray,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                color = tint,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
