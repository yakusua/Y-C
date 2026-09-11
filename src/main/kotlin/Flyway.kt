package com.example

import io.ktor.server.application.Application
import org.flywaydb.core.Flyway

fun Application.configureFlyway() {
    val dbUrl = getEnv("DB_URL")
    val dbUser = getEnv("DB_USER")
    val dbPassword = getEnv("DB_PASSWORD")

    val flyway = Flyway.configure()
        .dataSource(dbUrl, dbUser, dbPassword)
        .locations("classpath:db/migration")
        .load()

    flyway.migrate()
}