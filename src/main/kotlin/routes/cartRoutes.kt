package com.example.routes

import com.example.db.withTransaction
import com.example.model.CartItemQuantityRequest
import com.example.model.CartItemRequest
import com.example.model.User
import com.example.repository.UserRepository
import com.example.service.CartService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.cartRoutes(cartService: CartService, userRepository: UserRepository) {
    authenticate("jwt-auth") {
        route("/cart") {
            get {
                val user = currentCartUser(userRepository) ?: return@get call.respond(HttpStatusCode.NotFound)
                call.respond(cartService.getCart(user))
            }

            post("/items") {
                val user = currentCartUser(userRepository) ?: return@post call.respond(HttpStatusCode.NotFound)
                val request = call.receive<CartItemRequest>()
                call.respond(HttpStatusCode.Created, cartService.addProduct(user, request.productId, request.quantity))
            }

            put("/items/{productId}") {
                val user = currentCartUser(userRepository) ?: return@put call.respond(HttpStatusCode.NotFound)
                val productId = call.parameters["productId"]?.toIntOrNull()
                    ?: return@put call.respond(HttpStatusCode.BadRequest)
                val request = call.receive<CartItemQuantityRequest>()
                call.respond(cartService.setProductQuantity(user, productId, request.quantity))
            }

            delete("/items/{productId}") {
                val user = currentCartUser(userRepository) ?: return@delete call.respond(HttpStatusCode.NotFound)
                val productId = call.parameters["productId"]?.toIntOrNull()
                    ?: return@delete call.respond(HttpStatusCode.BadRequest)
                call.respond(cartService.removeProduct(user, productId))
            }

            delete {
                val user = currentCartUser(userRepository) ?: return@delete call.respond(HttpStatusCode.NotFound)
                call.respond(cartService.clearCart(user))
            }
        }
    }
}

private suspend fun RoutingContext.currentCartUser(
    userRepository: UserRepository,
): User? {
    val mail = call.principal<JWTPrincipal>()!!.payload.getClaim("mail").asString()
    return withTransaction { userRepository.userByMail(mail) as? User }
}
