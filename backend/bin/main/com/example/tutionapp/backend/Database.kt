package com.example.tutionapp.backend

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.transactions.transaction

object Students : Table("students") {
    val id = integer("id").autoIncrement()
    val name = text("name")
    val parentName = text("parent_name")
    val phone = varchar("phone", 20)
    val fees = integer("fees")
    val joiningDate = varchar("joining_date", 10) // Format: YYYY-MM-DD
    val status = varchar("status", 10).default("active") // "active" | "inactive"
    val classLevel = integer("class_level").default(10)
    val familyGroup = varchar("family_group", 100).nullable()

    override val primaryKey = PrimaryKey(id)
}

object FeePayments : Table("fee_payments") {
    val id = integer("id").autoIncrement()
    val studentId = integer("student_id").references(Students.id, onDelete = ReferenceOption.CASCADE)
    val amount = integer("amount")
    val month = varchar("month", 7) // Format: YYYY-MM
    val paymentDate = varchar("payment_date", 10) // Format: YYYY-MM-DD
    val paymentMethod = varchar("payment_method", 20) // "Cash" | "UPI" | "Bank Transfer"
    val remarks = text("remarks").nullable()

    override val primaryKey = PrimaryKey(id)
}

object Teachers : Table("teachers") {
    val id = integer("id").autoIncrement()
    val name = text("name")
    val salary = integer("salary")
    val phone = varchar("phone", 20)
    val status = varchar("status", 10).default("active") // "active" | "inactive"

    override val primaryKey = PrimaryKey(id)
}

object DbSettings {
    fun init(databaseUrl: String) {
        val hikariConfig = parseNeonDatabaseUrl(databaseUrl)
        val dataSource = HikariDataSource(hikariConfig)
        Database.connect(dataSource)

        transaction {
            // Automatically create tables if they don't exist
            SchemaUtils.create(Students, FeePayments, Teachers)

            
            // Run migration SQL statements to add new columns to an existing database if not present
            exec("ALTER TABLE students ADD COLUMN IF NOT EXISTS class_level INTEGER DEFAULT 10;")
            exec("ALTER TABLE students ALTER COLUMN class_level TYPE INTEGER USING (coalesce(nullif(regexp_replace(class_level::text, '[^0-9]', '', 'g'), ''), '10')::integer);")
            exec("ALTER TABLE students ALTER COLUMN class_level SET DEFAULT 10;")
            exec("ALTER TABLE students ADD COLUMN IF NOT EXISTS family_group VARCHAR(100);")
        }
    }

    private fun parseNeonDatabaseUrl(rawUrl: String): HikariConfig {
        val url = rawUrl.trim().removeSurrounding("'").removeSurrounding("\"")
        val config = HikariConfig()
        config.driverClassName = "org.postgresql.Driver"
        
        // Add pool constraints for Neon serverless database limits
        config.maximumPoolSize = 5
        config.minimumIdle = 1
        config.idleTimeout = 600000
        config.connectionTimeout = 30000

        if (url.startsWith("postgres://") || url.startsWith("postgresql://")) {
            val cleanUrl = url.substringAfter("://")
            val credentialsAndRest = cleanUrl.split("@")
            if (credentialsAndRest.size == 2) {
                val credentials = credentialsAndRest[0].split(":")
                val rest = credentialsAndRest[1]
                val user = credentials[0]
                val password = credentials.getOrNull(1) ?: ""

                val hostAndDb = rest.split("?")
                val mainHostDb = hostAndDb[0]
                val queryParams = hostAndDb.getOrNull(1) ?: "sslmode=require"

                config.jdbcUrl = "jdbc:postgresql://$mainHostDb?$queryParams"
                config.username = user
                config.password = password
            } else {
                config.jdbcUrl = url.replace("postgres://", "jdbc:postgresql://").replace("postgresql://", "jdbc:postgresql://")
            }
        } else {
            config.jdbcUrl = url
        }
        return config
    }
}
