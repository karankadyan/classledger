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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.network.TeacherDto
import com.example.tutionapp.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import android.graphics.ImageDecoder
import android.os.Build
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import java.io.File

// ─── Helpers ───────────────────────────────────────────────────────────────

private fun currentYearMonth(): String {
    val cal = Calendar.getInstance()
    return "%d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private fun formatYM(ym: String): String = try {
    SimpleDateFormat("MMM yyyy", Locale.getDefault())
        .format(SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!)
} catch (e: Exception) { ym }

private fun shiftMonth(ym: String, delta: Int): String {
    val cal = Calendar.getInstance()
    cal.time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(ym)!!
    cal.add(Calendar.MONTH, delta)
    return SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
}

// ─── Main Screen ───────────────────────────────────────────────────────────

private fun getLogoIcon(name: String): ImageVector {
    return when (name) {
        "star" -> Icons.Default.Star
        "book" -> Icons.Default.Book
        "lightbulb" -> Icons.Default.Lightbulb
        "computer" -> Icons.Default.Computer
        "palette" -> Icons.Default.Palette
        "science" -> Icons.Default.Science
        "school" -> Icons.Default.School
        "workspace_premium" -> Icons.Default.WorkspacePremium
        else -> Icons.Default.School
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    teachers: List<TeacherDto>,
    selectedMonth: String,
    onMonthChange: (String) -> Unit,
    centerName: String,
    logoType: String,
    logoIconName: String,
    logoUri: String,
    onChangeLogo: (type: String, iconName: String, uriStr: String) -> Unit,
    onNavigateAnalytics: () -> Unit = {},
    onNavigateFees: () -> Unit = {},
    onNavigateReminders: () -> Unit = {},
    onNavigateProfile: () -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    onEditCenterName: () -> Unit = {}
) {
    var showLogoSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val bitmap = remember(logoUri, logoType) {
        if (logoType == "image" && logoUri.isNotEmpty()) {
            try {
                val file = File(logoUri)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    val uri = Uri.parse(logoUri)
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                onChangeLogo("image", "", uri.toString())
            }
        }
    )

    val activeStudents   = remember(students)                { students.filter { it.status == "active" } }
    val expectedRevenue  = remember(activeStudents)          { activeStudents.sumOf { it.fees } }
    val collectedFees    = remember(payments, selectedMonth) { payments.filter { it.month == selectedMonth }.sumOf { it.amount } }
    val pendingDues      = maxOf(0, expectedRevenue - collectedFees)
    val collectedPct     = if (expectedRevenue > 0) (collectedFees * 100 / expectedRevenue) else 0

    val activeTeachers = remember(teachers) { teachers.filter { it.status == "active" } }
    val totalActiveSalaries = remember(activeTeachers) { activeTeachers.sumOf { it.salary } }
    val netIncome = collectedFees - totalActiveSalaries

    // Unpaid/Pending students count
    val pendingStudentsCount = remember(activeStudents, payments, selectedMonth) {
        activeStudents.count { s ->
            val paid = payments.filter { it.studentId == s.id && it.month == selectedMonth }.sumOf { it.amount }
            paid < s.fees
        }
    }

    // Recent payments (last 8)
    val recentPayments = remember(payments, students) {
        payments.sortedByDescending { it.paymentDate }.take(8)
    }

    // Dynamic current date for stats update timestamp
    val currentDateStr = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F6FA)) // Premium soft blue-gray background from reference
            .verticalScroll(rememberScrollState())
            .padding(bottom = 100.dp)
    ) {
        // ── HEADER (Adapted from Reference) ─────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Circular Brand Avatar with logo badge (now clickable!)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (logoType == "image" && bitmap != null) Color.Transparent else OrangeBrand.copy(alpha = 0.15f))
                        .border(1.5.dp, OrangeBrand.copy(alpha = 0.3f), CircleShape)
                        .clickable { showLogoSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (logoType == "image" && bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Brand Custom Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = getLogoIcon(logoIconName),
                            contentDescription = "Brand",
                            tint = OrangeBrand,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column {
                    Text(
                        text = "Welcome Back!",
                        fontSize = 11.sp,
                        color = TextGray,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onEditCenterName() }
                    ) {
                        Text(
                            text = centerName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = TextGray,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Header Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Settings button
                IconButton(
                    onClick = onNavigateSettings,
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Icon(Icons.Default.Settings, "Settings", tint = TextDark, modifier = Modifier.size(18.dp))
                }

                // Notification reminders bell
                IconButton(
                    onClick = onNavigateReminders,
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(2.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Box {
                        Icon(Icons.Default.Notifications, "Reminders", tint = TextDark, modifier = Modifier.size(18.dp))
                        // Red badge indicator for notifications
                        if (pendingStudentsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Red)
                                    .align(Alignment.TopEnd)
                            )
                        }
                    }
                }
            }
        }

        // ── HERO GRADIENT CARD WITH White Bezier Wave (Reference Style) ──────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(180.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFA03A), Color(0xFFFF6B00)) // Bright premium orange-yellow gradient
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Net Income (This Month)",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                val netIncomeStr = if (netIncome < 0) "-₹%,d".format(-netIncome) else "₹%,d".format(netIncome)
                Text(
                    text = netIncomeStr,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))

                // Rate Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (totalActiveSalaries > 0) "Collected: ₹%,d | Salaries: ₹%,d".format(collectedFees, totalActiveSalaries) else "$collectedPct% collection rate achieved",
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Beautiful White Cubic Bezier Wave drawn directly on card background
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(0f, h * 0.75f)
                    cubicTo(
                        w * 0.25f, h * 0.95f,
                        w * 0.38f, h * 0.25f,
                        w * 0.55f, h * 0.45f
                    )
                    cubicTo(
                        w * 0.72f, h * 0.65f,
                        w * 0.82f, h * 0.15f,
                        w * 1.0f, h * 0.35f
                    )
                }

                // Fill underneath the wave
                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent)
                    )
                )

                // White stroke path
                drawPath(
                    path = path,
                    color = Color.White,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Glowing peak dot callout
                val dotX = w * 0.82f
                val dotY = h * 0.15f
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = 8.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(dotX, dotY)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Month selector pager centered
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onMonthChange(shiftMonth(selectedMonth, -1)) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.ChevronLeft, null, tint = TextGray, modifier = Modifier.size(20.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                    .clickable { onNavigateAnalytics() }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = formatYM(selectedMonth),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            IconButton(
                onClick = { onMonthChange(shiftMonth(selectedMonth, 1)) },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.ChevronRight, null, tint = TextGray, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── 4 STAT CARDS GRID (Reference Layout) ─────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Total Students
            ReferenceGridCard(
                title = "Total Students",
                value = "${activeStudents.size}",
                badgeText = "Active",
                badgeBg = Color(0xFFD1FAE5),
                badgeTextCol = GreenPaid,
                icon = Icons.Default.People,
                iconTint = OrangeBrand,
                iconBg = OrangeBrand.copy(alpha = 0.1f),
                updateText = "Update: $currentDateStr",
                modifier = Modifier.weight(1f)
            )

            // Pending Fees
            ReferenceGridCard(
                title = "Pending Fees",
                value = "$pendingStudentsCount",
                badgeText = "Dues",
                badgeBg = Color(0xFFFEE2E2),
                badgeTextCol = RedPending,
                icon = Icons.Default.Notifications,
                iconTint = RedPending,
                iconBg = RedPending.copy(alpha = 0.1f),
                updateText = "Action required",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Expected Revenue Target
            ReferenceGridCard(
                title = "Target Revenue",
                value = "₹%,d".format(expectedRevenue),
                badgeText = "Expected",
                badgeBg = Color(0xFFEFF6FF),
                badgeTextCol = OrangeBrand,
                icon = Icons.Default.AttachMoney,
                iconTint = GreenPaid,
                iconBg = GreenPaid.copy(alpha = 0.1f),
                updateText = "Update: $currentDateStr",
                modifier = Modifier.weight(1f)
            )

            // Remaining Dues
            ReferenceGridCard(
                title = "Remaining Dues",
                value = "₹%,d".format(pendingDues),
                badgeText = "Pending",
                badgeBg = Color(0xFFF3E8FF),
                badgeTextCol = PurpleBrand,
                icon = Icons.Default.AssignmentLate,
                iconTint = PurpleBrand,
                iconBg = PurpleBrand.copy(alpha = 0.1f),
                updateText = "Dues left to collect",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Total Collected Gross
            ReferenceGridCard(
                title = "Total Collected",
                value = "₹%,d".format(collectedFees),
                badgeText = "Gross",
                badgeBg = Color(0xFFE0F2FE),
                badgeTextCol = Color(0xFF0369A1),
                icon = Icons.Default.AccountBalanceWallet,
                iconTint = OrangeBrand,
                iconBg = OrangeBrand.copy(alpha = 0.1f),
                updateText = "Cash & UPI collected",
                modifier = Modifier.weight(1f)
            )

            // Teacher Salaries Payouts
            ReferenceGridCard(
                title = "Teacher Salaries",
                value = "₹%,d".format(totalActiveSalaries),
                badgeText = "Expenses",
                badgeBg = Color(0xFFFEE2E2),
                badgeTextCol = RedPending,
                icon = Icons.Default.Payments,
                iconTint = RedPending,
                iconBg = RedPending.copy(alpha = 0.1f),
                updateText = "Active teacher salaries",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))

        // ── CLASS-WISE REVENUE BREAKDOWN ────────────────────────────────────
        Text(
            text = "Class-wise Revenue & Registry",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
        )

        val classGroups = remember(activeStudents, payments, selectedMonth) {
            activeStudents
                .groupBy { it.classLevel }
                .map { (classLevel, classStudents) ->
                    val totalExpected = classStudents.sumOf { it.fees }
                    val totalCollected = classStudents.sumOf { s ->
                        payments
                            .filter { it.studentId == s.id && it.month == selectedMonth }
                            .sumOf { it.amount }
                    }
                    val studentCount = classStudents.size
                    Triple(classLevel, studentCount, Pair(totalCollected, totalExpected))
                }
                .sortedBy { it.first }
        }

        if (classGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(80.dp)
                    .shadow(2.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("No active student registries by class.", color = TextGray, fontSize = 13.sp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                classGroups.forEach { (classLevel, studentCount, revenue) ->
                    val (collected, expected) = revenue
                    val pct = if (expected > 0) ((collected.toFloat() / expected.toFloat()) * 100).toInt().coerceIn(0, 100) else 0
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Class $classLevel",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Text(
                                        text = "$studentCount ${if (studentCount == 1) "Student" else "Students"}",
                                        fontSize = 12.sp,
                                        color = TextGray
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Earned: ₹%,d".format(collected),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenPaid
                                    )
                                    Text(
                                        text = "Expected: ₹%,d".format(expected),
                                        fontSize = 11.sp,
                                        color = TextGray
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = OrangeBrand,
                                    trackColor = BgApp
                                )
                                Text(
                                    text = "$pct%",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OrangeBrand
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── RECENT PAYMENTS FEED ───────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recent Payments", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
            TextButton(onClick = onNavigateFees) {
                Text("See all", fontSize = 12.sp, color = OrangeBrand, fontWeight = FontWeight.SemiBold)
            }
        }

        if (recentPayments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(100.dp)
                    .shadow(1.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Text("No payments recorded yet", color = TextGray, fontSize = 13.sp)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                recentPayments.forEach { payment ->
                    val studentName = students.find { it.id == payment.studentId }?.name ?: "Unknown"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(16.dp)),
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
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(OrangeBrand.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = studentName.take(2).uppercase(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OrangeBrand
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(studentName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(payment.paymentDate, fontSize = 11.sp, color = TextGray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+ ₹%,d".format(payment.amount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenPaid
                                )
                                Text(payment.paymentMethod, fontSize = 10.sp, color = TextGray)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showLogoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLogoSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 40.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Brand Logo",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    IconButton(onClick = { showLogoSheet = false }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(color = Color(0xFFF1F5F9))

                Text(
                    text = "Choose a brand icon or upload your custom tuition logo image.",
                    fontSize = 12.sp,
                    color = TextGray,
                    modifier = Modifier.fillMaxWidth()
                )

                // Curated Icons Grid (2x4)
                val iconOptions = listOf(
                    Pair("school", Icons.Default.School),
                    Pair("workspace_premium", Icons.Default.WorkspacePremium),
                    Pair("book", Icons.Default.Book),
                    Pair("lightbulb", Icons.Default.Lightbulb),
                    Pair("computer", Icons.Default.Computer),
                    Pair("palette", Icons.Default.Palette),
                    Pair("science", Icons.Default.Science),
                    Pair("star", Icons.Default.Star)
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (i in 0 until 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (j in 0 until 4) {
                                val index = i * 4 + j
                                if (index < iconOptions.size) {
                                    val (name, iconVector) = iconOptions[index]
                                    val isSelected = logoType == "icon" && logoIconName == name
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onChangeLogo("icon", name, "")
                                                showLogoSheet = false
                                            }
                                            .padding(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) OrangeBrand.copy(alpha = 0.15f) else Color(0xFFF8FAFC))
                                                .border(1.dp, if (isSelected) OrangeBrand else Color(0xFFE2E8F0), CircleShape),
                                            contentAlignment = Alignment.Center
                                          ) {
                                            Icon(
                                                imageVector = iconVector,
                                                contentDescription = name,
                                                tint = if (isSelected) OrangeBrand else TextGray,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Custom image upload
                    Button(
                        onClick = {
                            imagePickerLauncher.launch("image/*")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Upload, contentDescription = "Upload")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Upload Custom Logo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Reset
                    OutlinedButton(
                        onClick = {
                            onChangeLogo("icon", "school", "")
                            showLogoSheet = false
                        },
                        modifier = Modifier.weight(0.8f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Text(text = "Reset Default", color = TextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ─── Subcomponents ─────────────────────────────────────────────────────────

@Composable
private fun ReferenceGridCard(
    title: String,
    value: String,
    badgeText: String,
    badgeBg: Color,
    badgeTextCol: Color,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    updateText: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.shadow(2.dp, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Icon & Badge Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Colored icon circle
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                }

                // Trend/Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(text = badgeText, fontSize = 9.sp, color = badgeTextCol, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Title & Value
            Text(text = title, fontSize = 11.sp, color = TextGray, fontWeight = FontWeight.Normal)
            Spacer(Modifier.height(4.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(Modifier.height(6.dp))

            // Footer Timestamp
            Text(text = updateText, fontSize = 9.sp, color = TextGray, fontWeight = FontWeight.Medium)
        }
    }
}
