package com.example

import com.example.repository.FakeOrdersRepository
import com.example.repository.FakeProductsRepository
import com.example.repository.FakeUsersRepository
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.plugins.di.dependencies
import io.ktor.server.testing.*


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
        this.install(ContentNegotiation) {
            json()
        }
    }
}
