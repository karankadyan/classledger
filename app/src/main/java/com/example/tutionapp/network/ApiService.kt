package com.example.tutionapp.network

import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @GET("api/students")
    suspend fun getStudents(): Response<List<StudentDto>>

    @POST("api/students")
    suspend fun createStudent(@Body student: StudentDto): Response<StudentDto>

    @PUT("api/students/{id}")
    suspend fun updateStudent(@Path("id") id: Int, @Body student: StudentDto): Response<Unit>

    @DELETE("api/students/{id}")
    suspend fun deleteStudent(@Path("id") id: Int): Response<Unit>

    @GET("api/payments")
    suspend fun getPayments(): Response<List<PaymentDto>>

    @POST("api/payments")
    suspend fun createPayment(@Body payment: PaymentDto): Response<PaymentDto>

    @GET("api/teachers")
    suspend fun getTeachers(): Response<List<TeacherDto>>

    @POST("api/teachers")
    suspend fun createTeacher(@Body teacher: TeacherDto): Response<TeacherDto>

    @PUT("api/teachers/{id}")
    suspend fun updateTeacher(@Path("id") id: Int, @Body teacher: TeacherDto): Response<Unit>

    @DELETE("api/teachers/{id}")
    suspend fun deleteTeacher(@Path("id") id: Int): Response<Unit>
}

