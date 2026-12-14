package com.example

import io.ktor.server.application.*
import org.jetbrains.exposed.v1.jdbc.Database
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource


fun Application.configureExposed() {

    val hikariConfig = HikariConfig().apply {
        driverClassName = "org.postgresql.Driver"
        jdbcUrl = getEnv("DB_URL")
        username = getEnv("DB_USER")
        password = getEnv("DB_PASSWORD")

        maximumPoolSize = 10
        minimumIdle = 2
    }

    val dataSource = HikariDataSource(hikariConfig)

    Database.connect(dataSource)
}
