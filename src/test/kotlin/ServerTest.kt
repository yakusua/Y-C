package com.example

import com.example.db.AdminDAO
import com.example.db.AdminsTable
import com.example.db.CartItemsTable
import com.example.db.CartsTable
import com.example.db.OrderDAO
import com.example.db.OrderItemDAO
import com.example.db.OrderItemsTable
import com.example.db.OrdersTable
import com.example.db.OrderShippingLocationDAO
import com.example.db.OrderShippingLocationsTable
import com.example.db.ProductDAO
import com.example.db.ProductImagesTable
import com.example.db.ProductsTable
import com.example.db.UserDAO
import com.example.db.UsersTable
import com.example.repository.CartDAORepository
import com.example.repository.CartRepository
import com.example.repository.OrderDAORepository
import com.example.repository.OrderRepository
import com.example.repository.ProductDAORepository
import com.example.repository.ProductImageDAORepository
import com.example.repository.ProductImageRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserDaoRepository
import com.example.repository.UserRepository
import com.example.service.CartService
import com.example.service.OrderService
import com.example.service.ProductService
import com.example.service.ProductImageService
import com.example.service.ProductImageStorage
import com.example.usecase.DeleteUserUseCase
import com.example.usecase.LoginUseCase
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.plugins.di.dependencies
import io.ktor.server.plugins.di.provide
import io.ktor.server.testing.ApplicationTestBuilder
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap

private val testDatabase by lazy {
    val database = Database.connect(
        url = "jdbc:h2:mem:yachay-churay-tests;DB_CLOSE_DELAY=-1",
        driver = "org.h2.Driver"
    )
    TransactionManager.defaultDatabase = database
    database
}

suspend fun Application.configureTestApp() {
    System.setProperty("JWT_SECRET", "test-only-secret")
    TransactionManager.defaultDatabase = testDatabase
    TestProductImageStorage.clear()
    transaction(testDatabase) {
        SchemaUtils.create(
            UsersTable,
            AdminsTable,
            ProductsTable,
            ProductImagesTable,
            OrdersTable,
            OrderShippingLocationsTable,
            OrderItemsTable,
            CartsTable,
            CartItemsTable
        )

        CartItemsTable.deleteAll()
        CartsTable.deleteAll()
        OrderItemsTable.deleteAll()
        OrderShippingLocationsTable.deleteAll()
        OrdersTable.deleteAll()
        ProductImagesTable.deleteAll()
        ProductsTable.deleteAll()
        AdminsTable.deleteAll()
        UsersTable.deleteAll()

        val user = UserDAO.new {
            name = "Camilo"
            mail = "camilo@mail.com"
            phoneNumber = "123456789"
            password = "test-password"
        }
        AdminDAO.new {
            name = "Admin"
            mail = "admin1@gmail.com"
            phoneNumber = "987654321"
            adminId = "admin-1"
            password = "test-password"
        }

        val orderedProduct = ProductDAO.new {
            title = "Seeded shirt"
            description = "Product used by the seeded order"
            stock = 18
            price = 10.toBigDecimal()
        }
        ProductDAO.new {
            title = "Available jeans"
            description = "Product used by order creation tests"
            stock = 8
            price = 25.5.toBigDecimal()
        }
        ProductDAO.new {
            title = "Unused shoes"
            description = "Product not referenced by an order"
            stock = 5
            price = 40.toBigDecimal()
        }

        val seededOrder = OrderDAO.new {
            this.user = user
            total = 20.toBigDecimal()
            createdAt = OffsetDateTime.now()
        }
        OrderItemDAO.new {
            order = seededOrder
            product = orderedProduct
            quantity = 2
            subtotal = 20.toBigDecimal()
        }
        OrderShippingLocationDAO.new {
            order = seededOrder
            recipientName = user.name
            addressLine = "Calle 1 # 2-3"
            neighborhood = "Centro"
            city = "Bogota"
            department = "Cundinamarca"
        }
    }

    dependencies {
        provide<UserRepository> { UserDaoRepository() }
        provide<CartRepository> { CartDAORepository() }
        provide<OrderRepository> { OrderDAORepository() }
        provide<ProductsRepository> { ProductDAORepository() }
        provide<ProductImageRepository> { ProductImageDAORepository() }
        provide<ProductImageStorage> { TestProductImageStorage }
        provide {
            ProductImageService(
                resolve<ProductsRepository>(),
                resolve<ProductImageRepository>(),
                resolve<ProductImageStorage>(),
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
    configureSerialization()
    configureStatusPages()
    configureSecurity()
    configureRouting()
}

private object TestProductImageStorage : ProductImageStorage {
    private val images = ConcurrentHashMap<String, ByteArray>()

    fun clear() = images.clear()

    override suspend fun save(image: ByteArray): String {
        val location = "${java.util.UUID.randomUUID()}.webp"
        images[location] = image
        return location
    }

    override suspend fun read(location: String): ByteArray? = images[location]

    override suspend fun delete(location: String) {
        images.remove(location)
    }
}

suspend fun ApplicationTestBuilder.startTestApp() {
    application { configureTestApp() }
    startApplication()
}

fun ApplicationTestBuilder.defaultClient(): HttpClient =
    createClient {
        install(ContentNegotiation) {
            json()
        }
    }
