package com.example

import com.example.model.Garment
import com.example.model.Product
import com.example.repository.FakeOrdersRepository
import com.example.repository.FakeProductsRepository
import com.example.repository.FakeUsersRepository
import com.example.repository.OrderDAORepository
import com.example.repository.OrderRepository
import com.example.repository.ProductDAORepository
import com.example.repository.ProductsRepository
import com.example.repository.UserDaoRepository
import com.example.repository.UserRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.di.dependencies
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass


suspend fun Application.configureTestApp() {
    dependencies {
        provide<UserRepository>{FakeUsersRepository()}
        provide<OrderRepository>{ FakeOrdersRepository() }
        provide<ProductsRepository>{ FakeProductsRepository() }
    }
    configureSerialization()
    configureStatusPages()
    configureSecurity()
    configureRouting()

}
fun ApplicationTestBuilder.defaultClient(): HttpClient {
    return createClient {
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
        this.install(ContentNegotiation) {
            json(customJson)
        }
    }
}
//class ServerTest {
//
//
//}
