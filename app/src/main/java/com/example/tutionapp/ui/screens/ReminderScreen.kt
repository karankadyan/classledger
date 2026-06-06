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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Send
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
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.BgApp
import com.example.tutionapp.ui.theme.OrangeBrand
import com.example.tutionapp.ui.theme.GreenPaid
import com.example.tutionapp.ui.theme.RedPending
import com.example.tutionapp.ui.theme.TextDark
import com.example.tutionapp.ui.theme.TextGray
import java.net.URLEncoder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    students: List<StudentDto>,
    payments: List<PaymentDto>,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("TutionAppPrefs", Context.MODE_PRIVATE) }

    var selectedMonth by remember { mutableStateOf("2026-05") }
    val monthDisplay = if (selectedMonth == "2026-05") "May 2026" else "June 2026"

    // Load WhatsApp Template
    var whatsappTemplate by remember {
        mutableStateOf(
            sharedPrefs.getString(
                "whatsapp_template",
                "Dear Parent, this is a reminder that the tuition fee of ₹{{pendingAmount}} for your ward {{studentName}} for the month of {{feesMonth}} is pending. Kindly clear it soon. Thank you."
            ) ?: ""
        )
    }

    // Filter students with pending fees
    val unpaidStudents = remember(students, payments, selectedMonth) {
        students.filter { student ->
            if (student.status != "active") return@filter false
            val paidAmount = payments
                .filter { it.studentId == student.id && it.month == selectedMonth }
                .sumOf { it.amount }
            paidAmount < student.fees // has pending dues
        }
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
                    text = "WhatsApp Reminders",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // Month Filter Pager
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .clickable {
                            selectedMonth = if (selectedMonth == "2026-05") "2026-06" else "2026-05"
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Prev",
                        tint = TextDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = monthDisplay,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next",
                        tint = TextDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // --- TEMPLATE EDIT PREVIEW CARD ---
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Message Template Editor",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    OutlinedTextField(
                        value = whatsappTemplate,
                        onValueChange = {
                            whatsappTemplate = it
                            sharedPrefs.edit().putString("whatsapp_template", it).apply()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp, color = Color.Black),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = OrangeBrand,
                            unfocusedBorderColor = Color(0xFFCBD5E1)
                        )
                    )
                    Text(
                        text = "Supports tags: {{studentName}}, {{pendingAmount}}, {{feesMonth}}",
                        fontSize = 10.sp,
                        color = TextGray
                    )
                }
            }

            // --- DUES PENDING LIST ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Students with Pending Fees",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFEE2E2))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${unpaidStudents.size} Pending",
                        fontSize = 10.sp,
                        color = RedPending,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (unpaidStudents.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "No pending payments for this month! 🎉", color = GreenPaid, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(unpaidStudents) { student ->
                        val paidAmount = payments
                            .filter { it.studentId == student.id && it.month == selectedMonth }
                            .sumOf { it.amount }
                        val pendingAmount = maxOf(0, student.fees - paidAmount)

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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Text(
                                        text = "Pending Dues: ₹$pendingAmount (of ₹${student.fees})",
                                        fontSize = 11.sp,
                                        color = RedPending,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Parent: ${student.parentName} | +91 ${student.phone}",
                                        fontSize = 10.sp,
                                        color = TextGray,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }

                                // Green WhatsApp Send Button
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF25D366)) // WhatsApp Green
                                        .clickable {
                                            sendWhatsAppReminder(
                                                context = context,
                                                student = student,
                                                pendingAmount = pendingAmount,
                                                monthLabel = monthDisplay,
                                                template = whatsappTemplate
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Send,
                                        contentDescription = "WhatsApp",
                                        tint = Color.White,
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
}

// Function to generate the template text and launch the WhatsApp intent
fun sendWhatsAppReminder(
    context: Context,
    student: StudentDto,
    pendingAmount: Int,
    monthLabel: String,
    template: String
) {
    try {
        // Build custom message
        var message = template
            .replace("{{studentName}}", student.name)
            .replace("{{parentName}}", student.parentName)
            .replace("{{pendingAmount}}", pendingAmount.toString())
            .replace("{{feesMonth}}", monthLabel)

        val urlEncoded = URLEncoder.encode(message, "UTF-8")
        
        // Launch WhatsApp View Intent
        // Needs standard country code (e.g. +91)
        val phone = student.phone
        val fullPhone = if (phone.startsWith("+")) phone else "+$phone"
        
        val intentUrl = "https://api.whatsapp.com/send?phone=$fullPhone&text=$urlEncoded"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(intentUrl)
            // Ensure intent is handled correctly on android devices
            setPackage("com.whatsapp")
        }
        
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: open standard web browser for WhatsApp Web if native client is not installed
            val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(intentUrl))
            context.startActivity(fallbackIntent)
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Could not launch WhatsApp: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
