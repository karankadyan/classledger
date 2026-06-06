package com.example.tutionapp.backend

import com.auth0.jwk.JwkProviderBuilder
import io.github.cdimascio.dotenv.dotenv
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.delete
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.net.URL
import java.util.concurrent.TimeUnit

@Serializable
data class StudentDto(
    val id: Int? = null,
    val name: String,
    val parentName: String,
    val phone: String,
    val fees: Int,
    val joiningDate: String, // Format: YYYY-MM-DD
    val status: String = "active" // "active" | "inactive"
)

@Serializable
data class PaymentDto(
    val id: Int? = null,
    val studentId: Int,
    val amount: Int,
    val month: String, // Format: YYYY-MM
    val paymentDate: String, // Format: YYYY-MM-DD
    val paymentMethod: String, // "Cash" | "UPI" | "Bank Transfer"
    val remarks: String? = null
)

object Env {
    private val dotenvCurrent = try {
        dotenv {
            directory = "."
            ignoreIfMissing = true
        }
    } catch (e: Exception) {
        null
    }

    private val dotenvParent = try {
        dotenv {
            directory = ".."
            ignoreIfMissing = true
        }
    } catch (e: Exception) {
        null
    }

    fun get(key: String): String? {
        return dotenvCurrent?.get(key)
            ?: dotenvParent?.get(key)
            ?: System.getenv(key)
    }
}

fun main() {
    val port = Env.get("PORT")?.toIntOrNull() ?: 8080
    embeddedServer(Netty, port = port, module = Application::module).start(wait = true)
}

fun Application.module() {
    val databaseUrl = Env.get("DATABASE_URL") ?: throw IllegalStateException("DATABASE_URL environment variable is missing!")
    val clerkIssuer = Env.get("CLERK_ISSUER") ?: throw IllegalStateException("CLERK_ISSUER environment variable is missing!")

    // Normalize Clerk Issuer (should start with https:// and remove trailing slash)
    val normalizedIssuer = if (!clerkIssuer.startsWith("http")) "https://$clerkIssuer" else clerkIssuer
    val cleanIssuer = normalizedIssuer.removeSuffix("/")
    val clerkJwksUrl = "$cleanIssuer/.well-known/jwks.json"

    // Initialize Database
    DbSettings.init(databaseUrl)

    // Install JSON Content Negotiation
    install(ContentNegotiation) {
        json()
    }

    // Configure JWK Provider for Clerk token signature validation
    val jwkProvider = JwkProviderBuilder(URL(clerkJwksUrl))
        .cached(10, 24, TimeUnit.HOURS)
        .rateLimited(10, 1, TimeUnit.MINUTES)
        .build()

    // Install Authentication with Clerk JWT
    install(Authentication) {
        jwt("auth-clerk") {
            verifier(jwkProvider, cleanIssuer) {
                acceptLeeway(3)
            }
            validate { credential ->
                val payload = credential.payload
                if (payload.issuer == cleanIssuer && payload.subject != null) {
                    JWTPrincipal(payload)
                } else {
                    null
                }
            }
        }
    }

    routing {
        // Health check endpoint (public)
        get("/health") {
            call.respond(mapOf("status" to "healthy"))
        }

        // Authenticated routes
        authenticate("auth-clerk") {
            // Student CRUD
            get("/api/students") {
                val studentsList = transaction {
                    Students.selectAll().map {
                        StudentDto(
                            id = it[Students.id],
                            name = it[Students.name],
                            parentName = it[Students.parentName],
                            phone = it[Students.phone],
                            fees = it[Students.fees],
                            joiningDate = it[Students.joiningDate],
                            status = it[Students.status]
                        )
                    }
                }
                call.respond(studentsList)
            }

            post("/api/students") {
                val student = call.receive<StudentDto>()
                val insertedId = transaction {
                    Students.insert {
                        it[name] = student.name
                        it[parentName] = student.parentName
                        it[phone] = student.phone
                        it[fees] = student.fees
                        it[joiningDate] = student.joiningDate
                        it[status] = student.status
                    }[Students.id]
                }
                call.respond(HttpStatusCode.Created, student.copy(id = insertedId))
            }

            put("/api/students/{id}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: return@put call.respond(HttpStatusCode.BadRequest, "Invalid ID")
                val student = call.receive<StudentDto>()
                transaction {
                    Students.update({ Students.id eq id }) {
                        it[name] = student.name
                        it[parentName] = student.parentName
                        it[phone] = student.phone
                        it[fees] = student.fees
                        it[joiningDate] = student.joiningDate
                        it[status] = student.status
                    }
                }
                call.respond(HttpStatusCode.OK)
            }

            delete("/api/students/{id}") {
                val id = call.parameters["id"]?.toIntOrNull() ?: return@delete call.respond(HttpStatusCode.BadRequest, "Invalid ID")
                transaction {
                    Students.deleteWhere { Students.id eq id }
                }
                call.respond(HttpStatusCode.OK)
            }

            // Fee Payments API
            get("/api/payments") {
                val paymentsList = transaction {
                    FeePayments.selectAll().map {
                        PaymentDto(
                            id = it[FeePayments.id],
                            studentId = it[FeePayments.studentId],
                            amount = it[FeePayments.amount],
                            month = it[FeePayments.month],
                            paymentDate = it[FeePayments.paymentDate],
                            paymentMethod = it[FeePayments.paymentMethod],
                            remarks = it[FeePayments.remarks]
                        )
                    }
                }
                call.respond(paymentsList)
            }

            post("/api/payments") {
                val payment = call.receive<PaymentDto>()
                val insertedId = transaction {
                    FeePayments.insert {
                        it[studentId] = payment.studentId
                        it[amount] = payment.amount
                        it[month] = payment.month
                        it[paymentDate] = payment.paymentDate
                        it[paymentMethod] = payment.paymentMethod
                        it[remarks] = payment.remarks
                    }[FeePayments.id]
                }
                call.respond(HttpStatusCode.Created, payment.copy(id = insertedId))
            }
        }
    }
}
