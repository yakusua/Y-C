package com.example

import com.example.db.withTransaction
import com.example.model.Product
import com.example.repository.ProductDAORepository
import com.example.repository.ProductImageDAORepository
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ProductRoutesTest {

    @Test
    fun adminCanUploadAndRetrieveAWebpProductImage() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(product)
        val webp = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0, 0, 0, 0, 'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte()
        )

        val upload = defaultClient().post("/products/${product.id}/image") {
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(MultiPartFormDataContent(formData {
                append("image", webp, Headers.build {
                    append(HttpHeaders.ContentType, "image/webp")
                    append(HttpHeaders.ContentDisposition, "filename=\"product.webp\"")
                })
            }))
        }

        assertEquals(HttpStatusCode.Created, upload.status, upload.body<String>())
        val response = defaultClient().get("/products/${product.id}/image")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(webp.toList(), response.body<ByteArray>().toList())
    }

    @Test
    fun uploadedProductImagesAreReturnedInUploadOrder() = testApplication {
        startTestApp()
        val product = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(product)
        val locations = listOf("first.webp", "second.webp")
        withTransaction {
            ProductImageDAORepository().appendAll(product.id, locations)
        }

        val positions = defaultClient().get("/products/${product.id}/images")
        assertEquals(HttpStatusCode.OK, positions.status)
        assertEquals(listOf(0, 1), positions.body<List<Int>>())
        val persisted = withTransaction { ProductImageDAORepository().imagesForProduct(product.id) }
        assertEquals(locations, persisted.map { it.location })
    }

    @Test
    fun adminCanReorderProductImages() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(product)
        val locations = listOf("first.webp", "second.webp", "third.webp")
        withTransaction {
            ProductImageDAORepository().appendAll(product.id, locations)
        }

        val response = defaultClient().put("/products/${product.id}/images/order") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(listOf(2, 0, 1))
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
        val persisted = withTransaction { ProductImageDAORepository().imagesForProduct(product.id) }
        assertEquals(listOf("third.webp", "first.webp", "second.webp"), persisted.map { it.location })
        assertEquals(listOf(0, 1, 2), persisted.map { it.position })

        val invalidOrder = defaultClient().put("/products/${product.id}/images/order") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(listOf(0, 0, 2))
        }
        assertEquals(HttpStatusCode.BadRequest, invalidOrder.status)
    }

    @Test
    fun productImageUploadRejectsNonWebpFiles() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(product)

        val response = defaultClient().post("/products/${product.id}/image") {
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(MultiPartFormDataContent(formData {
                append("image", byteArrayOf(1, 2, 3), Headers.build {
                    append(HttpHeaders.ContentType, "image/png")
                    append(HttpHeaders.ContentDisposition, "filename=\"product.png\"")
                })
            }))
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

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
