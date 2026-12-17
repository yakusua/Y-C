package com.example

import com.example.db.CartDAO
import com.example.db.UserDAO
import com.example.db.withTransaction
import com.example.model.Cart
import com.example.model.CartItemQuantityRequest
import com.example.model.CartItemRequest
import com.example.repository.ProductDAORepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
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

class CartRoutesTest {

    @Test
    fun getCartCreatesOneEmptyCartWithZeroTotal() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val client = defaultClient()

        val firstResponse = client.getCart(token)
        val firstCart = firstResponse.body<Cart>()
        val secondResponse = client.getCart(token)
        val secondCart = secondResponse.body<Cart>()

        assertEquals(HttpStatusCode.OK, firstResponse.status)
        assertEquals(HttpStatusCode.OK, secondResponse.status)
        assertEquals(firstCart.id, secondCart.id)
        assertEquals(0.0, firstCart.total)
        assertTrue(firstCart.items.isEmpty())
        assertEquals(1, withTransaction { CartDAO.all().count() })
    }

    @Test
    fun cartRoutesRequireAuthentication() = testApplication {
        startTestApp()

        val response = defaultClient().get("/cart")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun userCanOnlyReadAndModifyTheirOwnCart() = testApplication {
        startTestApp()
        val ownerToken = getJWTToken("camilo@mail.com")
        val otherUserId = withTransaction {
            UserDAO.new {
                name = "Other user"
                mail = "other@mail.com"
                phoneNumber = "111111111"
                password = "test-password"
            }.id.value
        }
        val otherToken = getJWTToken("other@mail.com")
        val client = defaultClient()
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)
        client.addCartItem(ownerToken, product.id, 2)

        val otherCartResponse = client.getCart(otherToken)
        val otherCart = otherCartResponse.body<Cart>()
        val unauthorizedUpdate = client.put("/cart/items/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $otherToken")
            contentType(ContentType.Application.Json)
            setBody(CartItemQuantityRequest(4))
        }
        val unauthorizedDelete = client.delete("/cart/items/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $otherToken")
        }
        val ownerCart = client.getCart(ownerToken).body<Cart>()

        assertEquals(HttpStatusCode.OK, otherCartResponse.status)
        assertEquals(otherUserId, otherCart.user.id)
        assertTrue(otherCart.items.isEmpty())
        assertEquals(HttpStatusCode.NotFound, unauthorizedUpdate.status)
        assertEquals(HttpStatusCode.NotFound, unauthorizedDelete.status)
        assertEquals(2, ownerCart.items.single().quantity)
    }

    @Test
    fun addingProductCreatesCartItemAndCalculatesTotal() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)

        val response = defaultClient().addCartItem(token, product.id, 2)

        assertEquals(HttpStatusCode.Created, response.status)
        val cart = response.body<Cart>()
        assertEquals(2, cart.items.single().quantity)
        assertEquals(product.id, cart.items.single().product.id)
        assertEquals(51.0, cart.total)
    }

    @Test
    fun addingMissingOrInvalidProductAndQuantityIsRejected() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val client = defaultClient()
        val validProduct = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(validProduct)

        val missingProduct = client.addCartItem(token, 999999, 1)
        val invalidProductId = client.addCartItem(token, 0, 1)
        val zeroQuantity = client.addCartItem(token, validProduct.id, 0)
        val negativeQuantity = client.addCartItem(token, validProduct.id, -1)
        val decimalQuantity = client.post("/cart/items") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody("""{"productId":${validProduct.id},"quantity":1.5}""")
        }

        assertEquals(HttpStatusCode.NotFound, missingProduct.status)
        assertEquals(HttpStatusCode.BadRequest, invalidProductId.status)
        assertEquals(HttpStatusCode.BadRequest, zeroQuantity.status)
        assertEquals(HttpStatusCode.BadRequest, negativeQuantity.status)
        assertEquals(HttpStatusCode.BadRequest, decimalQuantity.status)
    }

    @Test
    fun addingMoreThanAvailableStockIsRejected() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)

        val response = defaultClient().addCartItem(token, product.id, product.stock + 1)

        assertEquals(HttpStatusCode.Conflict, response.status)
        assertTrue(defaultClient().getCart(token).body<Cart>().items.isEmpty())
    }

    @Test
    fun addingAnItemAgainAccumulatesQuantityButCannotExceedStock() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)
        val client = defaultClient()

        assertEquals(HttpStatusCode.Created, client.addCartItem(token, product.id, 5).status)
        val exceedingAdd = client.addCartItem(token, product.id, 4)
        val cart = client.addCartItem(token, product.id, 2).body<Cart>()

        assertEquals(HttpStatusCode.Conflict, exceedingAdd.status)
        assertEquals(7, cart.items.single().quantity)
        assertEquals(178.5, cart.total)
    }

    @Test
    fun deletingAnItemRemovesItAndRecalculatesTotal() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val client = defaultClient()
        val jeans = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        val shoes = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(jeans)
        assertNotNull(shoes)
        client.addCartItem(token, jeans.id, 2)
        client.addCartItem(token, shoes.id, 1)

        val response = client.delete("/cart/items/${jeans.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val cart = response.body<Cart>()

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(listOf(shoes.id), cart.items.map { it.product.id })
        assertEquals(40.0, cart.total)
    }

    @Test
    fun totalMatchesTheCurrentItemsInTheCart() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val client = defaultClient()
        val jeans = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        val shoes = withTransaction { ProductDAORepository().productByTitle("Unused shoes") }
        assertNotNull(jeans)
        assertNotNull(shoes)
        client.addCartItem(token, jeans.id, 2)
        client.addCartItem(token, shoes.id, 1)

        val cart = client.getCart(token).body<Cart>()
        val calculatedTotal = cart.items.sumOf { it.product.price * it.quantity }

        assertEquals(91.0, cart.total)
        assertEquals(calculatedTotal, cart.total)
    }

    @Test
    fun cartShowsUpdatedProductInformationAndPrice() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val client = defaultClient()
        val originalProduct = withTransaction {
            ProductDAORepository().productByTitle("Available jeans")
        }
        assertNotNull(originalProduct)
        client.addCartItem(token, originalProduct.id, 2)
        val updatedProduct = originalProduct.copy(
            title = "Updated jeans",
            description = "Updated product description",
            stock = 12,
            price = 30.25,
        )
        withTransaction { ProductDAORepository().updateProduct(updatedProduct) }

        val cart = client.getCart(token).body<Cart>()
        val cartProduct = cart.items.single().product

        assertEquals("Updated jeans", cartProduct.title)
        assertEquals("Updated product description", cartProduct.description)
        assertEquals(12, cartProduct.stock)
        assertEquals(30.25, cartProduct.price)
        assertEquals(60.5, cart.total)
    }

    @Test
    fun changingAnItemQuantityUpdatesTheCartTotal() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)
        val client = defaultClient()
        client.addCartItem(token, product.id, 2)

        val response = client.put("/cart/items/${product.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(CartItemQuantityRequest(3))
        }
        val cart = response.body<Cart>()

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(3, cart.items.single().quantity)
        assertEquals(76.5, cart.total)
    }

    @Test
    fun clearingCartRemovesAllItemsAndReturnsZeroTotal() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)
        val client = defaultClient()
        client.addCartItem(token, product.id, 2)

        val response = client.delete("/cart") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val cart = response.body<Cart>()

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(cart.items.isEmpty())
        assertEquals(0.0, cart.total)
    }

    private suspend fun HttpClient.getCart(token: String) =
        get("/cart") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

    private suspend fun HttpClient.addCartItem(token: String, productId: Int, quantity: Int) =
        post("/cart/items") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(CartItemRequest(productId, quantity))
        }
}
