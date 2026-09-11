package com.example

import io.ktor.server.application.*
import org.jetbrains.exposed.v1.jdbc.Database



fun Application.configureExposed() {
    val dbUrl = getEnv("DB_URL")
    val dbUser = getEnv("DB_USER")
    val dbPassword = getEnv("DB_PASSWORD")

    Database.connect(
        url = dbUrl,
        driver = "org.postgresql.Driver",
        user = dbUser,
        password = dbPassword,
    )
}
