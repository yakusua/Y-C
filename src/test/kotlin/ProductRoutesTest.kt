package com.example

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*
import com.example.model.*
import com.example.model.Garment
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

class ProductRoutesTest {

    @Test
    fun testGetAllProducts() = testApplication {
        application {
            configureTestApp()
        }

        val client = defaultClient()
        val token = getJWTToken("camilo@mail.com")

        val response = client.get("/products"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("["))
    }

    @Test
    fun testGetProductByIdFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("camilo@mail.com")


        val response = client.get("/products/1"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("id"))
    }

    @Test
    fun testGetProductByIdNotFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("camilo@mail.com")


        val response = client.get("/products/999"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun testGarmentSerialization() {
        val garment = Garment(10, "Zapatos", "Zapatos deportivos", 5, 100.0, "seda")

        val module = SerializersModule {
            polymorphic(Product::class) {
                subclass(Garment::class)
            }
        }
        val customJson = Json {
            serializersModule = module
            classDiscriminator = "type"
            prettyPrint = true
        }

        val jsonString = customJson.encodeToString(Product.serializer(), garment)
        println(jsonString)
    }

    @Test
    fun testPostProduct() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")


        val newProduct = Garment(10, "Zapatos", "Zapatos deportivos", 5, 100.0,"seda")


        val response = client.post("/products") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(Json.encodeToString(Product.serializer(), newProduct))
        }

        assertEquals(HttpStatusCode.Created, response.status)
    }

    @Test
    fun testDeleteProduct() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.delete("/products/1"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertTrue(response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.NotFound)
    }
}
