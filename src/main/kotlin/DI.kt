package com.example

import com.example.repository.*
import com.example.service.OrderService
import com.example.service.ProductService
import com.example.usecase.DeleteUserUseCase
import com.example.usecase.LoginUseCase
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*

fun Application.configureDependencyInjection() {

    dependencies {
        provide<UserRepository> { UserDaoRepository() }
        provide<OrderRepository> { OrderDAORepository() }
        provide<ProductsRepository> { ProductDAORepository() }

        provide(::OrderService)
        provide(::ProductService)
        provide(::LoginUseCase)
        provide {
            DeleteUserUseCase(
                resolve<OrderRepository>(),
                resolve<UserRepository>(),
                resolve<OrderService>(),
            )
        }
    }

}
