package com.example.tutionapp.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.tutionapp.ui.theme.OrangeBrand
import com.example.tutionapp.ui.theme.BgApp
import com.example.tutionapp.ui.theme.TextDark
import com.example.tutionapp.ui.theme.TextGray
import java.io.BufferedWriter
import java.io.OutputStreamWriter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onGetStudentsCsv: () -> String,
    onGetPaymentsCsv: () -> String,
    onManageTeachers: () -> Unit,
    onImportStudentsCsv: (Uri) -> Unit,
    isSyncing: Boolean = false,
    unsyncedCount: Int = 0,
    lastSyncTime: String = "",
    onSyncNow: () -> Unit = {}
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("TutionAppPrefs", Context.MODE_PRIVATE) }


    var centerName by remember {
        mutableStateOf(sharedPrefs.getString("center_name", "Kadyan Tuition") ?: "")
    }
    var defaultFees by remember {
        mutableStateOf(sharedPrefs.getInt("default_fees", 500).toString())
    }
    var whatsappTemplate by remember {
        mutableStateOf(
            sharedPrefs.getString(
                "whatsapp_template",
                "Dear Parent, this is a reminder that the tuition fee of ₹{{pendingAmount}} for your ward {{studentName}} for the month of {{feesMonth}} is pending. Kindly clear it soon. Thank you."
            ) ?: ""
        )
    }

    var csvDataToSave by remember { mutableStateOf("") }
    var exportType by remember { mutableStateOf("") } // "students" | "payments"

    // Storage Access Framework launcher for creating file
    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        BufferedWriter(OutputStreamWriter(outputStream)).use { writer ->
                            writer.write(csvDataToSave)
                        }
                    }
                    Toast.makeText(context, "$exportType data exported successfully!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    )

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                onImportStudentsCsv(uri)
            }
        }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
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
                    text = "Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                // Save button
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(1.dp, Color(0xFFE2E8F0), CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            // Save settings to SharedPreferences
                            sharedPrefs.edit().apply {
                                putString("center_name", centerName)
                                putInt("default_fees", defaultFees.toIntOrNull() ?: 500)
                                putString("whatsapp_template", whatsappTemplate)
                                apply()
                            }
                            Toast.makeText(context, "Settings saved successfully!", Toast.LENGTH_SHORT).show()
                            onNavigateBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save",
                        tint = OrangeBrand,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // --- CONTENT COLUMN ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // --- TUITION CENTER PREFERENCES ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Tuition Center Settings",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        // Center Name
                        Column {
                            Text(
                                text = "Tuition Center Name",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                             OutlinedTextField(
                                 value = centerName,
                                 onValueChange = { centerName = it },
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

                        // Default Fee
                        Column {
                            Text(
                                text = "Default Monthly Fee (₹)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                             OutlinedTextField(
                                 value = defaultFees,
                                 onValueChange = { defaultFees = it },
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
                    }
                }

                // --- WHATSAPP MESSAGE CONFIG ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "WhatsApp Message Template",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                         OutlinedTextField(
                             value = whatsappTemplate,
                             onValueChange = { whatsappTemplate = it },
                             modifier = Modifier
                                 .fillMaxWidth()
                                 .height(120.dp),
                             shape = RoundedCornerShape(12.dp),
                             maxLines = 5,
                             colors = OutlinedTextFieldDefaults.colors(
                                 focusedTextColor = Color.Black,
                                 unfocusedTextColor = Color.Black,
                                 focusedBorderColor = OrangeBrand,
                                 unfocusedBorderColor = Color(0xFFCBD5E1)
                             )
                         )

                        Text(
                            text = "Available tags: {{studentName}}, {{parentName}}, {{pendingAmount}}, {{feesMonth}}",
                            fontSize = 10.sp,
                            color = TextGray
                        )
                    }
                }

                // --- TEACHERS & EXPENSE MANAGEMENT ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Teachers & Expense Management",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Text(
                            text = "Manage hired teachers, record their monthly salaries, and automatically deduct their expenses from your net collected income.",
                            fontSize = 12.sp,
                            color = TextGray
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Settings List-Item Navigation Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE1E8F0), RoundedCornerShape(12.dp))
                                .clickable { onManageTeachers() }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(OrangeBrand.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.People,
                                        contentDescription = "Teachers",
                                        tint = OrangeBrand,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Manage Hired Teachers",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Text(
                                        text = "Set salaries & view active list",
                                        fontSize = 11.sp,
                                        color = TextGray
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Go",
                                tint = TextGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // --- DATA REGISTRY IMPORT & EXPORT ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Data Registry Import & Export",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        // Import section
                        Text(
                            text = "Import student records from a CSV file. The file should have columns in order (or with headers): Name, Class, Fees, Phone, Parent Name, Joining Date, Family Group.",
                            fontSize = 12.sp,
                            color = TextGray
                        )

                        Button(
                            onClick = {
                                csvImportLauncher.launch(arrayOf("text/comma-separated-values", "text/csv", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Upload, contentDescription = "Upload")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Import Students from CSV", fontWeight = FontWeight.Bold)
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(vertical = 4.dp))

                        // Export section
                        Text(
                            text = "Download your tuition center records in standard CSV spreadsheet format.",
                            fontSize = 12.sp,
                            color = TextGray
                        )

                        // Export Students Button
                        OutlinedButton(
                            onClick = {
                                val csv = onGetStudentsCsv()
                                if (csv.isNotEmpty() && csv != "No data") {
                                    csvDataToSave = csv
                                    exportType = "Students"
                                    fileLauncher.launch("students_export.csv")
                                } else {
                                    Toast.makeText(context, "No student records to export.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeBrand),
                            border = BorderStroke(1.dp, OrangeBrand),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = "Download")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Export Student Registry (CSV)", fontWeight = FontWeight.Bold)
                        }

                        // Export Payments Button
                        OutlinedButton(
                            onClick = {
                                val csv = onGetPaymentsCsv()
                                if (csv.isNotEmpty() && csv != "No data") {
                                    csvDataToSave = csv
                                    exportType = "Payments"
                                    fileLauncher.launch("payments_export.csv")
                                } else {
                                    Toast.makeText(context, "No payment records to export.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OrangeBrand),
                            border = BorderStroke(1.dp, OrangeBrand),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Download, contentDescription = "Download")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Export Payment Registry (CSV)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // --- NEON POSTGRES DATABASE SYNC ---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Neon Postgres Database Sync",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            // Status Badge
                            val badgeColor = if (isSyncing) {
                                Color(0xFF3B82F6) // Blue
                            } else if (unsyncedCount > 0) {
                                Color(0xFFF59E0B) // Amber
                            } else {
                                Color(0xFF10B981) // Green
                            }
                            val badgeText = if (isSyncing) {
                                "Syncing..."
                            } else if (unsyncedCount > 0) {
                                "$unsyncedCount Unsynced Changes"
                            } else {
                                "Synced to Cloud"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                        }

                        Text(
                            text = "Save and migrate all your data to your Neon Postgres database. Daily sync is scheduled automatically in the background.",
                            fontSize = 12.sp,
                            color = TextGray
                        )

                        if (lastSyncTime.isNotEmpty()) {
                            Text(
                                text = "Last synced: $lastSyncTime",
                                fontSize = 11.sp,
                                color = TextGray,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        val infiniteTransition = rememberInfiniteTransition(label = "SyncRotation")
                        val angle by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "SyncRotationAngle"
                        )

                        if (unsyncedCount > 0) {
                            Button(
                                onClick = { if (!isSyncing) onSyncNow() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OrangeBrand,
                                    disabledContainerColor = OrangeBrand.copy(alpha = 0.6f)
                                ),
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync Now",
                                    modifier = Modifier.graphicsLayer(rotationZ = if (isSyncing) angle else 0f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSyncing) "Syncing with Cloud..." else "Sync Now ($unsyncedCount Changes)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { if (!isSyncing) onSyncNow() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = OrangeBrand,
                                    disabledContentColor = OrangeBrand.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, OrangeBrand),
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sync Now",
                                    modifier = Modifier.graphicsLayer(rotationZ = if (isSyncing) angle else 0f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSyncing) "Syncing with Cloud..." else "Synced (Check Updates)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

