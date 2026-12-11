package com.example.routes

import com.example.model.Order
import com.example.model.OrderRequest
import com.example.model.User
import com.example.repository.OrderRepository
import com.example.repository.UserRepository
import com.example.service.OrderService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlin.text.toIntOrNull

fun Route.ordersRoutes(ordersRepository: OrderRepository, userRepository: UserRepository, orderService: OrderService) {
    authenticate ("jwt-auth") {
        route("/orders") {
            get {
                val principal = call.principal<JWTPrincipal>()!!
                val role = principal.payload.getClaim("role").asString()
                val mail = principal.payload.getClaim("mail").asString()

                when (role) {
                    "ADMIN" -> call.respond(ordersRepository.allOrders())
                    "USER" -> {
                        val user = userRepository.userByMail(mail) as? User
                            ?: return@get call.respond(HttpStatusCode.NotFound)
                        call.respond(ordersRepository.orderByUser(user))
                    }
                    else -> call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                }
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest)
                val order = ordersRepository.orderById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound)

                if (call.requireAdmin()) return@get call.respond(order)

                val mail = call.principal<JWTPrincipal>()!!.payload.getClaim("mail").asString()
                val user = userRepository.userByMail(mail) as? User
                val owns = user != null && ordersRepository.orderByUser(user).any { it.id == id }

                if (owns) call.respond(order) else call.respond(HttpStatusCode.NotFound)
            }


            post {
                try {
                    val principal = call.principal<JWTPrincipal>()
                    val role = principal!!.payload.getClaim("role").asString()
                    val mail = principal.payload.getClaim("mail").asString()

                    if (role == "ADMIN") {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                        return@post
                    }
                    val user  = userRepository.userByMail(mail) as? User
                    ?: return@post call.respond(HttpStatusCode.NotFound)
                    val order = call.receive<OrderRequest>()
                    orderService.addOrder( order, user)
                    call.respond(HttpStatusCode.Created)
                } catch (ex: IllegalArgumentException) {
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid order data"))
                } catch (ex: IllegalStateException) {
                    call.respond(HttpStatusCode.Conflict, mapOf("error" to "Insufficient stock"))
                }
            }

            delete("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                val principal = call.principal<JWTPrincipal>()
                val role = principal!!.payload.getClaim("role").asString()
                val mail = principal.payload.getClaim("mail").asString()
                val user = userRepository.userByMail(mail) as? User

                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@delete
                }

                when (role) {
                    "ADMIN" -> {

                        if (orderService.deleteOrder(id)) {
                            call.respond(HttpStatusCode.NoContent)
                        } else {
                            call.respond(HttpStatusCode.NotFound)
                        }
                    }
                    "USER" -> {
                        if (user != null){
                            val owns = ordersRepository.orderByUser(user).any { order -> order.id == id }
                            if (owns && orderService.deleteOrder(id)) {
                                call.respond(HttpStatusCode.NoContent)
                            } else {
                                call.respond(HttpStatusCode.NotFound)
                            }
                        }
                        else {
                            call.respond(HttpStatusCode.NotFound)
                        }
                    }
                    else -> call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                }
            }
        }
    }
}