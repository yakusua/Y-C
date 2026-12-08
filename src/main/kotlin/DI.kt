package com.example

import com.example.db.OrderDAO
import com.example.db.ProductDAO
import com.example.repository.FakeOrdersRepository
import com.example.repository.FakeProductsRepository
import com.example.repository.FakeUsersRepository
import com.example.repository.OrderDAORepository
import com.example.repository.OrderRepository
import com.example.repository.ProductDAORepository
import com.example.repository.ProductsRepository
import com.example.repository.UserDaoRepository
import com.example.repository.UserRepository
import com.example.service.OrderService
import com.example.service.ProductService
import com.example.service.UserService
import com.example.usecase.LoginUseCase
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*

fun Application.configureDependencyInjection() {

    dependencies {
//        provide<UserRepository> { FakeUsersRepository() }
//        provide<OrderRepository> { FakeOrdersRepository() }
//        provide<ProductsRepository> { FakeProductsRepository() }
         provide<UserRepository> { UserDaoRepository() }
         provide<OrderRepository> { OrderDAORepository() }
         provide<ProductsRepository> { ProductDAORepository() }

        provide(::OrderService)
        provide(::UserService)
        provide(::ProductService)
        provide(::LoginUseCase)
    }

}
