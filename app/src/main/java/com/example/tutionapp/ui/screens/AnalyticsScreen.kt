package com.example.tutionapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.network.TeacherDto
import com.example.tutionapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// ─── Helpers (shared) ───────────────────────────────────────────────────────

private fun analyticsCurrentYM(): String {
    val cal = Calendar.getInstance()
    return "%d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private fun analyticsFormatYM(ym: String): String = try {
    SimpleDateFormat("MMM yyyy", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

private fun analyticsFormatMMM(ym: String): String = try {
    SimpleDateFormat("MMM", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

private fun analyticsShift(ym: String, delta: Int): String {
    val cal = Calendar.getInstance()
    cal.time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!
    cal.add(Calendar.MONTH, delta)
    return SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
}

// ─── Screen ─────────────────────────────────────────────────────────────────

@Composable
fun AnalyticsScreen(
    payments: List<PaymentDto>,
    students: List<StudentDto> = emptyList(),
    teachers: List<TeacherDto>,
    onNavigateBack: () -> Unit
) {
    var selectedMonth by remember { mutableStateOf(analyticsCurrentYM()) }

    // Last 6 months data for bar chart
    val last6 = remember(payments, selectedMonth) {
        (5 downTo 0).map { offset ->
            val ym = analyticsShift(selectedMonth, -offset)
            val income = payments.filter { it.month == ym }.sumOf { it.amount }
            Triple(analyticsFormatMMM(ym), ym, income)
        }
    }
    val maxIncome = remember(last6) { (last6.maxOfOrNull { it.third } ?: 1).coerceAtLeast(1) }

    // Selected month metrics
    val monthPayments = remember(payments, selectedMonth) { payments.filter { it.month == selectedMonth } }
    val totalCollected = remember(monthPayments) { monthPayments.sumOf { it.amount } }
    val upiTotal  = remember(monthPayments) { monthPayments.filter { it.paymentMethod == "UPI" }.sumOf { it.amount } }
    val cashTotal = remember(monthPayments) { monthPayments.filter { it.paymentMethod == "Cash" }.sumOf { it.amount } }
    val upiPct    = if (totalCollected > 0) (upiTotal * 100 / totalCollected) else 0
    val cashPct   = if (totalCollected > 0) (cashTotal * 100 / totalCollected) else 0


    val activeStudents  = remember(students) { students.filter { it.status == "active" } }
    val expectedRevenue = remember(activeStudents) { activeStudents.sumOf { it.fees } }
    val pendingAmt      = maxOf(0, expectedRevenue - totalCollected)

    val activeTeachers = remember(teachers) { teachers.filter { it.status == "active" } }
    val totalActiveSalaries = remember(activeTeachers) { activeTeachers.sumOf { it.salary } }
    val netIncome = totalCollected - totalActiveSalaries

    // Payments list for selected month
    val monthPaymentsSorted = remember(monthPayments, students) {
        monthPayments.sortedByDescending { it.paymentDate }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 100.dp)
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
                Text("Report", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
            }

            // Month navigation
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedMonth = analyticsShift(selectedMonth, -1) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ChevronLeft, null, tint = TextGray, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(BgApp)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(analyticsFormatYM(selectedMonth), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                }
                IconButton(onClick = { selectedMonth = analyticsShift(selectedMonth, 1) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.ChevronRight, null, tint = TextGray, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── BAR CHART CARD ───────────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(4.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Income", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    // Legend
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LegendDot(OrangeBrand, "Collected")
                        LegendDot(PinkAccent, "Previous")
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Bar Chart
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    last6.forEachIndexed { index, (label, ym, income) ->
                        val isSelected = ym == selectedMonth
                        val fraction = if (maxIncome > 0) income.toFloat() / maxIncome.toFloat() else 0f
                        val barColor = if (index % 2 == 0) PinkAccent else OrangeBrand
                        val selectedBarColor = if (isSelected) barColor else barColor.copy(alpha = 0.35f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedMonth = ym }
                        ) {
                            // Amount callout bubble for selected
                            if (isSelected && income > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(selectedBarColor)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (income >= 1000) "₹${income / 1000}k" else "₹$income",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            } else {
                                Spacer(Modifier.height(18.dp)) // keep alignment
                            }

                            // Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height((fraction * 90f).coerceAtLeast(if (income > 0) 6f else 0f).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            listOf(selectedBarColor, selectedBarColor.copy(alpha = 0.6f))
                                        )
                                    )
                            )

                            Spacer(Modifier.height(6.dp))
                            Text(
                                label,
                                fontSize = 10.sp,
                                color = if (isSelected) TextDark else TextGray,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── SUMMARY METRIC CARDS ─────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnalyticsMetricCard("Collected", "₹%,d".format(totalCollected), GreenPaid, Modifier.weight(1f))
            AnalyticsMetricCard("Expected", "₹%,d".format(expectedRevenue), OrangeBrand, Modifier.weight(1f))
            AnalyticsMetricCard("Pending", "₹%,d".format(pendingAmt), RedPending, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))

        // ── DEDUCTIONS & EXPENSES BREAKDOWN ──────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(4.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Deductions & Expenses Breakdown",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Total Salaries (Active Teachers)", fontSize = 12.sp, color = TextGray)
                        Text(
                            text = "₹%,d".format(totalActiveSalaries),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = RedPending
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "Net Income", fontSize = 12.sp, color = TextGray)
                        val netColor = if (netIncome >= 0) GreenPaid else RedPending
                        val netStr = if (netIncome < 0) "-₹%,d".format(-netIncome) else "₹%,d".format(netIncome)
                        Text(
                            text = netStr,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = netColor
                        )
                    }
                }

                // Progress bar showing how much of collected is spent on salaries
                val expensePct = if (totalCollected > 0) ((totalActiveSalaries.toFloat() / totalCollected.toFloat()) * 100).toInt().coerceIn(0, 100) else 0
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                      ) {
                        Text(text = "Expense Ratio ($expensePct%)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Text(text = "Remaining: ${100 - expensePct}%", fontSize = 11.sp, color = TextGray)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { expensePct / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = RedPending,
                        trackColor = BgApp
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── PAYMENT CHANNELS ─────────────────────────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .shadow(4.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Collection Channels", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                ChannelBar("UPI", upiPct, upiTotal, OrangeBrand)
                ChannelBar("Cash", cashPct, cashTotal, GreenPaid)
            }

        }

        Spacer(Modifier.height(16.dp))

        // ── TRANSACTIONS LIST ────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Transactions", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text(analyticsFormatYM(selectedMonth), fontSize = 12.sp, color = TextGray)
        }
        Spacer(Modifier.height(8.dp))

        if (monthPaymentsSorted.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No payments recorded for ${analyticsFormatYM(selectedMonth)}", color = TextGray, fontSize = 13.sp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                monthPaymentsSorted.forEach { payment ->
                    val studentName = students.find { it.id == payment.studentId }?.name ?: "Student #${payment.studentId}"
                    AnalyticsTransactionRow(
                        studentName = studentName,
                        date = payment.paymentDate,
                        method = payment.paymentMethod,
                        amount = payment.amount
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ─── Sub-Components ──────────────────────────────────────────────────────────

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 10.sp, color = TextGray)
    }
}

@Composable
private fun AnalyticsMetricCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.shadow(3.dp, RoundedCornerShape(14.dp)),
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
private fun ChannelBar(label: String, pct: Int, amount: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("$pct%  $label", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Text("₹%,d".format(amount), fontSize = 12.sp, color = TextGray)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { pct / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = BgApp
        )
    }
}

@Composable
private fun AnalyticsTransactionRow(studentName: String, date: String, method: String, amount: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().shadow(2.dp, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(OrangeBrand.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Receipt, null, tint = OrangeBrand, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(studentName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(date, fontSize = 11.sp, color = TextGray)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("- ₹%,d".format(amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text(method, fontSize = 10.sp, color = TextGray)
            }
        }
    }
}
