package com.example

import com.example.model.Garment
import com.example.model.Product
import io.github.cdimascio.dotenv.dotenv
import io.ktor.server.application.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

val dotenv = dotenv()

fun Application.configureSerialization() {
    val module = SerializersModule {
        polymorphic(Product::class) {
            subclass(Garment::class)
        }
    }

    val customJson = Json {
        serializersModule = module
        classDiscriminator = "type"
        prettyPrint = true
        ignoreUnknownKeys = true
    }
    install(ContentNegotiation) {
        json(customJson)
    }
}