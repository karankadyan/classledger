package com.example.tutionapp.network

import kotlinx.serialization.Serializable

@Serializable
data class StudentDto(
    val id: Int? = null,
    val name: String,
    val parentName: String,
    val phone: String,
    val fees: Int,
    val joiningDate: String, // Format: YYYY-MM-DD
    val status: String = "active", // "active" | "inactive"
    val classLevel: Int = 10,
    val familyGroup: String? = null,
    val isSynced: Boolean = true
)

@Serializable
data class PaymentDto(
    val id: Int? = null,
    val studentId: Int,
    val amount: Int,
    val month: String, // Format: YYYY-MM
    val paymentDate: String, // Format: YYYY-MM-DD
    val paymentMethod: String, // "Cash" | "UPI" | "Bank Transfer"
    val remarks: String? = null,
    val isSynced: Boolean = true
)

@Serializable
data class TeacherDto(
    val id: Int? = null,
    val name: String,
    val salary: Int,
    val phone: String,
    val status: String = "active", // "active" | "inactive"
    val isSynced: Boolean = true
)


