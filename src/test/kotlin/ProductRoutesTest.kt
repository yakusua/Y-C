package com.example

import com.example.db.withTransaction
import com.example.model.Product
import com.example.repository.ProductDAORepository
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProductRoutesTest {

    @Test
    fun getAllProductsReturnsPersistedProducts() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")

        val response = defaultClient().get("/products") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val products = response.body<List<Product>>()
        assertEquals(3, products.size)
        assertTrue(products.any { it.title == "Seeded shirt" })
        assertTrue(products.any { it.title == "Available jeans" })
        assertTrue(products.any { it.title == "Unused shoes" })
    }

    @Test
    fun getProductByIdReturnsPersistedProduct() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction {
            ProductDAORepository().productByTitle("Seeded shirt")
        }
        assertNotNull(product)

        val response = defaultClient().get("/products/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(product, response.body<Product>())
    }

    @Test
    fun getProductByIdReturnsNotFoundForMissingProduct() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")

        val response = defaultClient().get("/products/999999") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun postProductPersistsItInTheDatabase() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val newProduct = Product(0, "Test shoes", "Running shoes", 5, 100.0)

        val response = defaultClient().post("/products") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(newProduct)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val persisted = withTransaction {
            ProductDAORepository().productByTitle("Test shoes")
        }
        assertNotNull(persisted)
        assertEquals(5, persisted.stock)
        assertEquals(100.0, persisted.price)
    }

    @Test
    fun deletingProductUsedByAnOrderIsRejected() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val product = withTransaction {
            ProductDAORepository().productByTitle("Seeded shirt")
        }
        assertNotNull(product)

        val response = defaultClient().delete("/products/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertNotNull(withTransaction { ProductDAORepository().productById(product.id) })
    }

    @Test
    fun deletingUnusedProductRemovesItFromTheDatabase() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val product = withTransaction {
            ProductDAORepository().productByTitle("Unused shoes")
        }
        assertNotNull(product)

        val response = defaultClient().delete("/products/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
        assertEquals(null, withTransaction { ProductDAORepository().productById(product.id) })
    }
}
