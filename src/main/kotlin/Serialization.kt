package com.example

import io.github.cdimascio.dotenv.dotenv
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*


val dotenv = dotenv {
    ignoreIfMissing = true
}

fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json()
    }
}