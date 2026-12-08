package com.example

import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserRepository
import com.example.routes.authRoutes
import com.example.routes.ordersRoutes
import com.example.routes.productRoutes
import com.example.routes.userRoutes
import com.example.service.OrderService
import com.example.service.ProductService
import com.example.service.UserService
import com.example.usecase.LoginUseCase
import io.ktor.server.application.*
import io.ktor.server.http.content.staticResources
import io.ktor.server.routing.*
import io.ktor.server.plugins.di.dependencies

suspend fun Application.configureRouting() {
    val productsRepository = dependencies.resolve<ProductsRepository>()
    val usersRepository = dependencies.resolve<UserRepository>()
    val ordersRepository = dependencies.resolve<OrderRepository>()
    val orderService = dependencies.resolve<OrderService>()
    val userService = dependencies.resolve<UserService>()
    val productService = dependencies.resolve<ProductService>()
    val loginUseCase = dependencies.resolve<LoginUseCase>()

    routing {
        authRoutes(usersRepository, loginUseCase)

        productRoutes(productsRepository,productService)

        userRoutes(usersRepository,userService)

        ordersRoutes(ordersRepository,usersRepository, orderService)

        staticResources("/", "static", index = "index.html")
    }
}