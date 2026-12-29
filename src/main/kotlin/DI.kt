package com.example

import com.example.repository.*
import com.example.service.CartService
import com.example.service.OrderService
import com.example.service.FileSystemProductImageStorage
import com.example.service.ProductImageService
import com.example.service.ProductService
import com.example.usecase.DeleteUserUseCase
import com.example.usecase.LoginUseCase
import io.ktor.server.application.*
import io.ktor.server.plugins.di.*
import java.nio.file.Paths

fun Application.configureDependencyInjection() {

    dependencies {
        provide<UserRepository> { UserDaoRepository() }
        provide<CartRepository> { CartDAORepository() }
        provide<OrderRepository> { OrderDAORepository() }
        provide<ProductsRepository> { ProductDAORepository() }
        provide<ProductImageRepository> { ProductImageDAORepository() }
        provide {
            ProductImageService(
                resolve<ProductsRepository>(),
                resolve<ProductImageRepository>(),
                FileSystemProductImageStorage(
                    Paths.get(
                        System.getProperty("PRODUCT_IMAGE_STORAGE_PATH")
                            ?: System.getenv("PRODUCT_IMAGE_STORAGE_PATH")
                            ?: "product-images"
                    )
                )
            )
        }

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
