package com.example.tutionapp.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@Composable
fun PaymentReceiptSheet(
    payment: PaymentDto,
    student: StudentDto,
    centerName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val rootView = LocalView.current

    // Track the bounds of the receipt card for screenshot
    var receiptCardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    fun shareReceiptImage() {
        val bounds = receiptCardBounds ?: return
        val width = bounds.width.toInt().coerceAtLeast(1)
        val height = bounds.height.toInt().coerceAtLeast(1)

        try {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Correct coordinate offset of bottom sheet dialog relative to activity window
            val location = IntArray(2)
            rootView.getLocationInWindow(location)
            val viewX = location[0]
            val viewY = location[1]

            canvas.translate(-(bounds.left - viewX), -(bounds.top - viewY))
            rootView.draw(canvas)

            // Save and share
            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val file = File(dir, "receipt_${payment.id ?: System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Fee Receipt – ${student.name}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Receipt via…"))
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(context, "Error sharing screenshot: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 16.dp)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFCBD5E1))
        )

        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Payment Receipt", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextDark)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, "Close", tint = TextGray)
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── THE RECEIPT CARD (this gets captured) ────────────────────────
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .onGloballyPositioned { coords ->
                    receiptCardBounds = coords.boundsInWindow()
                },
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top header band
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(OrangeBrand, Color(0xFF1E40AF))
                            ),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        )
                        .padding(vertical = 24.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(centerName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Fee Receipt", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }

                // Amount section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // "Complete" badge like reference
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(GreenPaid.copy(alpha = 0.12f))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text("✓  Complete", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GreenPaid)
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "₹%,d".format(payment.amount),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                    Text("Payment Received", fontSize = 13.sp, color = TextGray)
                }

                // Divider
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    color = Color(0xFFF1F5F9)
                )

                // Details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ReceiptDetailRow("Student", student.name)
                    ReceiptDetailRow("Parent", student.parentName)
                    ReceiptDetailRow("Class", "Class ${student.classLevel}")
                    ReceiptDetailRow("For Month", payment.month)
                    ReceiptDetailRow("Payment Date", payment.paymentDate)
                    ReceiptDetailRow("Method", payment.paymentMethod)
                    payment.remarks?.takeIf { it.isNotBlank() }?.let {
                        ReceiptDetailRow("Remarks", it)
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Bottom strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(BgApp)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Thank you for your payment! 🎉",
                        fontSize = 12.sp,
                        color = TextGray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── Share as Image Button ────────────────────────────────────────
        Button(
            onClick = { shareReceiptImage() },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
            shape = RoundedCornerShape(26.dp)
        ) {
            Icon(Icons.Default.Share, null, tint = Color.White)
            Spacer(Modifier.width(10.dp))
            Text("Share Receipt Screenshot", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss) {
            Text("Close", color = TextGray)
        }
    }
}

@Composable
private fun ReceiptDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextGray, fontWeight = FontWeight.Normal)
        Text(value, fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}
