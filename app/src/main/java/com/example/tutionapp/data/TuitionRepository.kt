package com.example.tutionapp.data

import android.content.Context
import android.util.Log
import com.example.tutionapp.network.NetworkClient
import com.example.tutionapp.network.PaymentDto
import com.example.tutionapp.network.StudentDto
import com.example.tutionapp.network.TeacherDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TuitionRepository(private val context: Context) {

    // Cache files
    private val studentsCacheFile = File(context.filesDir, "students_cache.json")
    private val paymentsCacheFile = File(context.filesDir, "payments_cache.json")
    private val teachersCacheFile = File(context.filesDir, "teachers_cache.json")

    // In-memory lists loaded from cache files on startup
    private var mockStudents = mutableListOf<StudentDto>()
    private var mockPayments = mutableListOf<PaymentDto>()
    private var mockTeachers = mutableListOf<TeacherDto>()

    private var useMockOnly = false

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        coerceInputValues = true
    }

    init {
        // Load local caches on startup
        try {
            mockStudents.addAll(loadStudentsFromCache())
            mockPayments.addAll(loadPaymentsFromCache())
            mockTeachers.addAll(loadTeachersFromCache())
            Log.d("TuitionRepository", "Loaded ${mockStudents.size} students, ${mockPayments.size} payments, and ${mockTeachers.size} teachers from local JSON cache.")
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Failed to load cache: ${e.message}", e)
        }
    }

    fun setMockMode(mock: Boolean) {
        useMockOnly = mock
    }

    fun isMockMode() = useMockOnly

    // ─── JSON File Cache Helpers ─────────────────────────────────────────────

    private fun loadStudentsFromCache(): List<StudentDto> {
        if (!studentsCacheFile.exists()) return emptyList()
        return try {
            val content = studentsCacheFile.readText()
            json.decodeFromString<List<StudentDto>>(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error reading students cache: ${e.message}")
            emptyList()
        }
    }

    private fun saveStudentsToCache(students: List<StudentDto>) {
        try {
            val content = json.encodeToString(students)
            studentsCacheFile.writeText(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error writing students cache: ${e.message}")
        }
    }

    private fun loadPaymentsFromCache(): List<PaymentDto> {
        if (!paymentsCacheFile.exists()) return emptyList()
        return try {
            val content = paymentsCacheFile.readText()
            json.decodeFromString<List<PaymentDto>>(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error reading payments cache: ${e.message}")
            emptyList()
        }
    }

    private fun savePaymentsToCache(payments: List<PaymentDto>) {
        try {
            val content = json.encodeToString(payments)
            paymentsCacheFile.writeText(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error writing payments cache: ${e.message}")
        }
    }

    private fun loadTeachersFromCache(): List<TeacherDto> {
        if (!teachersCacheFile.exists()) return emptyList()
        return try {
            val content = teachersCacheFile.readText()
            json.decodeFromString<List<TeacherDto>>(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error reading teachers cache: ${e.message}")
            emptyList()
        }
    }

    private fun saveTeachersToCache(teachers: List<TeacherDto>) {
        try {
            val content = json.encodeToString(teachers)
            teachersCacheFile.writeText(content)
        } catch (e: Exception) {
            Log.e("TuitionRepository", "Error writing teachers cache: ${e.message}")
        }
    }

    // ─── Students CRUD ───────────────────────────────────────────────────────

    suspend fun getStudents(): List<StudentDto> = withContext(Dispatchers.IO) {
        if (useMockOnly) {
            return@withContext mockStudents.toList()
        }
        try {
            val response = NetworkClient.apiService.getStudents()
            if (response.isSuccessful) {
                val serverList = response.body() ?: emptyList()
                
                // Merge server list with any local unsynced students
                val unsyncedLocal = mockStudents.filter { !it.isSynced }
                val merged = serverList.map { it.copy(isSynced = true) }.toMutableList()
                
                // Add unsynced local students back
                unsyncedLocal.forEach { localStudent ->
                    if (merged.none { it.id == localStudent.id }) {
                        merged.add(localStudent)
                    }
                }
                
                mockStudents.clear()
                mockStudents.addAll(merged)
                saveStudentsToCache(mockStudents)
                return@withContext mockStudents.toList()
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "getStudents server failed, using local cache: ${e.message}")
        }
        // Fallback to local cache loaded on init
        return@withContext mockStudents.toList()
    }

    suspend fun addStudent(student: StudentDto): StudentDto = withContext(Dispatchers.IO) {
        val tempId = -1 * (System.currentTimeMillis() % 1000000).toInt()
        val localStudent = student.copy(id = tempId, isSynced = false)

        if (useMockOnly) {
            mockStudents.add(localStudent)
            saveStudentsToCache(mockStudents)
            return@withContext localStudent
        }

        try {
            val response = NetworkClient.apiService.createStudent(student.copy(id = null, isSynced = false))
            if (response.isSuccessful) {
                val serverStudent = response.body()
                if (serverStudent != null) {
                    val syncedStudent = serverStudent.copy(isSynced = true)
                    mockStudents.add(syncedStudent)
                    saveStudentsToCache(mockStudents)
                    return@withContext syncedStudent
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "addStudent server failed, saving locally: ${e.message}")
        }

        // Offline fallback
        mockStudents.add(localStudent)
        saveStudentsToCache(mockStudents)
        return@withContext localStudent
    }

    suspend fun updateStudent(student: StudentDto): Boolean = withContext(Dispatchers.IO) {
        val index = mockStudents.indexOfFirst { it.id == student.id }
        if (index != -1) {
            mockStudents[index] = student.copy(isSynced = false)
            saveStudentsToCache(mockStudents)
        }

        if (useMockOnly) return@withContext true

        try {
            val id = student.id
            if (id != null && id > 0) {
                val response = NetworkClient.apiService.updateStudent(id, student.copy(isSynced = false))
                if (response.isSuccessful) {
                    val successIndex = mockStudents.indexOfFirst { it.id == id }
                    if (successIndex != -1) {
                        mockStudents[successIndex] = student.copy(isSynced = true)
                        saveStudentsToCache(mockStudents)
                    }
                    return@withContext true
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "updateStudent server failed: ${e.message}")
        }
        return@withContext true
    }

    suspend fun deleteStudent(id: Int): Boolean = withContext(Dispatchers.IO) {
        mockStudents.removeAll { it.id == id }
        mockPayments.removeAll { it.studentId == id }
        saveStudentsToCache(mockStudents)
        savePaymentsToCache(mockPayments)

        if (useMockOnly) return@withContext true

        try {
            if (id > 0) {
                val response = NetworkClient.apiService.deleteStudent(id)
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "deleteStudent server failed: ${e.message}")
        }
        return@withContext true
    }

    // ─── Fee Payments CRUD ───────────────────────────────────────────────────

    suspend fun getPayments(): List<PaymentDto> = withContext(Dispatchers.IO) {
        if (useMockOnly) {
            return@withContext mockPayments.toList()
        }
        try {
            val response = NetworkClient.apiService.getPayments()
            if (response.isSuccessful) {
                val serverList = response.body() ?: emptyList()
                
                // Merge server list with any local unsynced payments
                val unsyncedLocal = mockPayments.filter { !it.isSynced }
                val merged = serverList.map { it.copy(isSynced = true) }.toMutableList()
                
                unsyncedLocal.forEach { localPayment ->
                    if (merged.none { it.id == localPayment.id }) {
                        merged.add(localPayment)
                    }
                }
                
                mockPayments.clear()
                mockPayments.addAll(merged)
                savePaymentsToCache(mockPayments)
                return@withContext mockPayments.toList()
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "getPayments server failed, using local cache: ${e.message}")
        }
        return@withContext mockPayments.toList()
    }

    suspend fun addPayment(payment: PaymentDto): PaymentDto = withContext(Dispatchers.IO) {
        val tempId = -1 * (System.currentTimeMillis() % 1000000).toInt()
        val localPayment = payment.copy(id = tempId, isSynced = false)

        if (useMockOnly) {
            mockPayments.add(localPayment)
            savePaymentsToCache(mockPayments)
            return@withContext localPayment
        }

        try {
            if (payment.studentId > 0) {
                val response = NetworkClient.apiService.createPayment(payment.copy(id = null, isSynced = false))
                if (response.isSuccessful) {
                    val serverPayment = response.body()
                    if (serverPayment != null) {
                        val syncedPayment = serverPayment.copy(isSynced = true)
                        mockPayments.add(syncedPayment)
                        savePaymentsToCache(mockPayments)
                        return@withContext syncedPayment
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "addPayment server failed, saving locally: ${e.message}")
        }

        // Offline fallback
        mockPayments.add(localPayment)
        savePaymentsToCache(mockPayments)
        return@withContext localPayment
    }

    // ─── Hired Teachers CRUD ─────────────────────────────────────────────────

    suspend fun getTeachers(): List<TeacherDto> = withContext(Dispatchers.IO) {
        if (useMockOnly) {
            return@withContext mockTeachers.toList()
        }
        try {
            val response = NetworkClient.apiService.getTeachers()
            if (response.isSuccessful) {
                val serverList = response.body() ?: emptyList()
                
                // Merge server list with any local unsynced teachers
                val unsyncedLocal = mockTeachers.filter { !it.isSynced }
                val merged = serverList.map { it.copy(isSynced = true) }.toMutableList()
                
                unsyncedLocal.forEach { localTeacher ->
                    if (merged.none { it.id == localTeacher.id }) {
                        merged.add(localTeacher)
                    }
                }
                
                mockTeachers.clear()
                mockTeachers.addAll(merged)
                saveTeachersToCache(mockTeachers)
                return@withContext mockTeachers.toList()
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "getTeachers server failed, using local cache: ${e.message}")
        }
        return@withContext mockTeachers.toList()
    }

    suspend fun addTeacher(teacher: TeacherDto): TeacherDto = withContext(Dispatchers.IO) {
        val tempId = -1 * (System.currentTimeMillis() % 1000000).toInt()
        val localTeacher = teacher.copy(id = tempId, isSynced = false)

        if (useMockOnly) {
            mockTeachers.add(localTeacher)
            saveTeachersToCache(mockTeachers)
            return@withContext localTeacher
        }

        try {
            val response = NetworkClient.apiService.createTeacher(teacher.copy(id = null, isSynced = false))
            if (response.isSuccessful) {
                val serverTeacher = response.body()
                if (serverTeacher != null) {
                    val syncedTeacher = serverTeacher.copy(isSynced = true)
                    mockTeachers.add(syncedTeacher)
                    saveTeachersToCache(mockTeachers)
                    return@withContext syncedTeacher
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "addTeacher server failed, saving locally: ${e.message}")
        }

        // Offline fallback
        mockTeachers.add(localTeacher)
        saveTeachersToCache(mockTeachers)
        return@withContext localTeacher
    }

    suspend fun updateTeacher(teacher: TeacherDto): Boolean = withContext(Dispatchers.IO) {
        val index = mockTeachers.indexOfFirst { it.id == teacher.id }
        if (index != -1) {
            mockTeachers[index] = teacher.copy(isSynced = false)
            saveTeachersToCache(mockTeachers)
        }

        if (useMockOnly) return@withContext true

        try {
            val id = teacher.id
            if (id != null && id > 0) {
                val response = NetworkClient.apiService.updateTeacher(id, teacher.copy(isSynced = false))
                if (response.isSuccessful) {
                    val successIndex = mockTeachers.indexOfFirst { it.id == id }
                    if (successIndex != -1) {
                        mockTeachers[successIndex] = teacher.copy(isSynced = true)
                        saveTeachersToCache(mockTeachers)
                    }
                    return@withContext true
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "updateTeacher server failed: ${e.message}")
        }
        return@withContext true
    }

    suspend fun deleteTeacher(id: Int): Boolean = withContext(Dispatchers.IO) {
        mockTeachers.removeAll { it.id == id }
        saveTeachersToCache(mockTeachers)

        if (useMockOnly) return@withContext true

        try {
            if (id > 0) {
                val response = NetworkClient.apiService.deleteTeacher(id)
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "deleteTeacher server failed: ${e.message}")
        }
        return@withContext true
    }

    // ─── CSV Student Registry Import with Fallback ──────────────────────────

    suspend fun importStudentsFromCsv(csvText: String): Pair<Int, Boolean> = withContext(Dispatchers.IO) {
        val lines = csvText.lines()
        if (lines.isEmpty()) return@withContext Pair(0, false)

        val importedStudents = mutableListOf<StudentDto>()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        var skipFirst = false
        val firstLine = lines.firstOrNull() ?: ""
        if (firstLine.contains("name", ignoreCase = true) || firstLine.contains("class", ignoreCase = true) || firstLine.contains("fees", ignoreCase = true)) {
            skipFirst = true
        }

        lines.forEachIndexed { index, line ->
            if (index == 0 && skipFirst) return@forEachIndexed
            if (line.trim().isEmpty()) return@forEachIndexed

            // Simple comma split
            val tokens = line.split(",").map { it.trim().removeSurrounding("\"").removeSurrounding("'") }
            if (tokens.size >= 3) {
                val name = tokens[0]
                val classLevel = tokens[1].toIntOrNull() ?: 10
                val fees = tokens[2].toIntOrNull() ?: 500
                val phone = tokens.getOrNull(3) ?: ""
                val parentName = tokens.getOrNull(4) ?: ""
                val joiningDate = tokens.getOrNull(5)?.takeIf { it.isNotEmpty() } ?: todayStr
                val familyGroup = tokens.getOrNull(6)?.takeIf { it.isNotEmpty() }

                if (name.isNotEmpty()) {
                    val tempId = -1 * ((System.currentTimeMillis() + index) % 1000000).toInt()
                    importedStudents.add(
                        StudentDto(
                            id = tempId,
                            name = name,
                            classLevel = classLevel,
                            fees = fees,
                            phone = phone,
                            parentName = parentName,
                            joiningDate = joiningDate,
                            familyGroup = familyGroup,
                            status = "active",
                            isSynced = false
                        )
                    )
                }
            }
        }

        if (importedStudents.isEmpty()) return@withContext Pair(0, false)

        // Save locally to cache first
        mockStudents.addAll(importedStudents)
        saveStudentsToCache(mockStudents)

        // Try syncing to the server immediately
        val syncSuccess = syncWithServer()

        if (!syncSuccess) {
            // Server down or offline: save fallback backup CSV file to local physical storage
            try {
                val backupsDir = File(context.filesDir, "backups")
                if (!backupsDir.exists()) {
                    backupsDir.mkdirs()
                }
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val backupFile = File(backupsDir, "import_fallback_$timestamp.csv")

                val csvContent = StringBuilder()
                csvContent.append("Name,Class,Fees,Phone,Parent Name,Joining Date,Family Group\n")
                importedStudents.forEach { s ->
                    csvContent.append("\"${s.name}\",${s.classLevel},${s.fees},\"${s.phone}\",\"${s.parentName}\",\"${s.joiningDate}\",\"${s.familyGroup ?: ""}\"\n")
                }

                backupFile.writeText(csvContent.toString())
                Log.w("TuitionRepository", "Import sync failed. Offline backup CSV written to: ${backupFile.absolutePath}")
            } catch (e: Exception) {
                Log.e("TuitionRepository", "Failed to write local backup CSV file: ${e.message}", e)
            }
        }

        return@withContext Pair(importedStudents.size, syncSuccess)
    }

    // ─── Server Synchronization (Daily/Auto Sync) ───────────────────────────

    suspend fun syncWithServer(): Boolean = withContext(Dispatchers.IO) {
        Log.i("TuitionRepository", "Starting database sync with Neon Postgres...")
        var allSuccess = true

        try {
            // 1. Sync teachers created or updated offline
            val unsyncedTeachers = mockTeachers.filter { !it.isSynced }.toList()
            for (teacher in unsyncedTeachers) {
                val teacherId = teacher.id
                if (teacherId == null || teacherId < 0) {
                    try {
                        val response = NetworkClient.apiService.createTeacher(teacher.copy(id = null, isSynced = false))
                        if (response.isSuccessful) {
                            val serverTeacher = response.body()
                            if (serverTeacher != null && serverTeacher.id != null) {
                                val idx = mockTeachers.indexOfFirst { it.id == teacherId }
                                if (idx != -1) {
                                    mockTeachers[idx] = serverTeacher.copy(isSynced = true)
                                }
                            } else {
                                allSuccess = false
                            }
                        } else {
                            allSuccess = false
                        }
                    } catch (e: Exception) {
                        Log.e("TuitionRepository", "Failed to sync new teacher: ${e.message}")
                        allSuccess = false
                    }
                } else {
                    try {
                        val response = NetworkClient.apiService.updateTeacher(teacherId, teacher.copy(isSynced = false))
                        if (response.isSuccessful) {
                            val idx = mockTeachers.indexOfFirst { it.id == teacherId }
                            if (idx != -1) {
                                mockTeachers[idx] = teacher.copy(isSynced = true)
                            }
                        } else {
                            allSuccess = false
                        }
                    } catch (e: Exception) {
                        Log.e("TuitionRepository", "Failed to sync updated teacher: ${e.message}")
                        allSuccess = false
                    }
                }
            }
            saveTeachersToCache(mockTeachers)

            // 2. Sync students who were created or updated offline
            val unsyncedStudents = mockStudents.filter { !it.isSynced }.toList()
            for (student in unsyncedStudents) {
                val studentId = student.id
                if (studentId == null || studentId < 0) {
                    try {
                        val response = NetworkClient.apiService.createStudent(student.copy(id = null, isSynced = false))
                        if (response.isSuccessful) {
                            val serverStudent = response.body()
                            if (serverStudent != null && serverStudent.id != null) {
                                val serverId = serverStudent.id
                                val idx = mockStudents.indexOfFirst { it.id == studentId }
                                if (idx != -1) {
                                    mockStudents[idx] = serverStudent.copy(isSynced = true)
                                }
                                if (studentId != null) {
                                    val affectedPayments = mockPayments.filter { it.studentId == studentId }
                                    affectedPayments.forEach { payment ->
                                        val pIdx = mockPayments.indexOfFirst { it.id == payment.id }
                                        if (pIdx != -1) {
                                            mockPayments[pIdx] = payment.copy(studentId = serverId)
                                        }
                                    }
                                }
                            } else {
                                allSuccess = false
                            }
                        } else {
                            allSuccess = false
                        }
                    } catch (e: Exception) {
                        Log.e("TuitionRepository", "Failed to sync new student: ${e.message}")
                        allSuccess = false
                    }
                } else {
                    try {
                        val response = NetworkClient.apiService.updateStudent(studentId, student.copy(isSynced = false))
                        if (response.isSuccessful) {
                            val idx = mockStudents.indexOfFirst { it.id == studentId }
                            if (idx != -1) {
                                mockStudents[idx] = student.copy(isSynced = true)
                            }
                        } else {
                            allSuccess = false
                        }
                    } catch (e: Exception) {
                        Log.e("TuitionRepository", "Failed to sync updated student: ${e.message}")
                        allSuccess = false
                    }
                }
            }
            saveStudentsToCache(mockStudents)

            // 3. Sync payments recorded offline
            val unsyncedPayments = mockPayments.filter { !it.isSynced }.toList()
            for (payment in unsyncedPayments) {
                if (payment.studentId > 0) {
                    try {
                        val response = NetworkClient.apiService.createPayment(payment.copy(id = null, isSynced = false))
                        if (response.isSuccessful) {
                            val serverPayment = response.body()
                            if (serverPayment != null) {
                                val idx = mockPayments.indexOfFirst { it.id == payment.id }
                                if (idx != -1) {
                                    mockPayments[idx] = serverPayment.copy(isSynced = true)
                                }
                            } else {
                                allSuccess = false
                            }
                        } else {
                            allSuccess = false
                        }
                    } catch (e: Exception) {
                        Log.e("TuitionRepository", "Failed to sync payment: ${e.message}")
                        allSuccess = false
                    }
                } else {
                    Log.w("TuitionRepository", "Skipping payment sync because student ID ${payment.studentId} is not synced yet.")
                    allSuccess = false
                }
            }
            savePaymentsToCache(mockPayments)

            // 4. Finally, pull from server to get any remote updates if everything is synced
            if (allSuccess) {
                val teacherResponse = NetworkClient.apiService.getTeachers()
                if (teacherResponse.isSuccessful) {
                    val list = teacherResponse.body() ?: emptyList()
                    mockTeachers.clear()
                    mockTeachers.addAll(list.map { it.copy(isSynced = true) })
                    saveTeachersToCache(mockTeachers)
                }

                val studentResponse = NetworkClient.apiService.getStudents()
                if (studentResponse.isSuccessful) {
                    val list = studentResponse.body() ?: emptyList()
                    mockStudents.clear()
                    mockStudents.addAll(list.map { it.copy(isSynced = true) })
                    saveStudentsToCache(mockStudents)
                }

                val paymentResponse = NetworkClient.apiService.getPayments()
                if (paymentResponse.isSuccessful) {
                    val list = paymentResponse.body() ?: emptyList()
                    mockPayments.clear()
                    mockPayments.addAll(list.map { it.copy(isSynced = true) })
                    savePaymentsToCache(mockPayments)
                }
            }
        } catch (e: Exception) {
            Log.e("TuitionRepository", "General sync failure: ${e.message}", e)
            allSuccess = false
        }

        return@withContext allSuccess
    }
}
