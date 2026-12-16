package com.example

import com.example.repository.*
import com.example.service.CartService
import com.example.service.OrderService
import com.example.service.ProductService
import com.example.usecase.DeleteUserUseCase
import com.example.usecase.LoginUseCase
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*

fun Application.configureDependencyInjection() {

    dependencies {
        provide<UserRepository> { UserDaoRepository() }
        provide<CartRepository> { CartDAORepository() }
        provide<OrderRepository> { OrderDAORepository() }
        provide<ProductsRepository> { ProductDAORepository() }

        provide(::CartService)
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
