package com.example.routes

import com.example.model.Order
import com.example.model.User
import com.example.repository.OrderRepository
import com.example.repository.UserRepository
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

fun Route.ordersRoutes(ordersRepository: OrderRepository, userRepository: UserRepository) {
    authenticate ("jwt-auth") {
        route("/orders") {
            get {
                val principal = call.principal<JWTPrincipal>()
                val role = principal!!.payload.getClaim("role").asString()
                val userMail = principal.payload.getClaim("mail").asString()

                if (role == "USER") {
                    call.respond(ordersRepository.orderByUser(userRepository.userByMail(userMail) as User))
                    return@get
                }
                if (role == "ADMIN") {
                    call.respond(ordersRepository.allOrders())
                }
            }

            get("/{id}") {

                val principal = call.principal<JWTPrincipal>()
                val role = principal!!.payload.getClaim("role").asString()
                val userMail = principal.payload.getClaim("mail").asString()

                if (role == "USER") {
                    val id = call.parameters["id"]?.toIntOrNull()
                    if (id == null) {
                        call.respond(HttpStatusCode.BadRequest)
                        return@get
                    }
                    val order = ordersRepository
                        .orderByUser(userRepository.userByMail(userMail) as User)
                        .find{it.id == id}
                    if (order == null) {
                        call.respond(HttpStatusCode.NotFound)
                    } else {
                        call.respond(order)
                    }
                }


                if (role == "ADMIN") {
                    val id = call.parameters["id"]?.toIntOrNull()
                    if (id == null) {
                        call.respond(HttpStatusCode.BadRequest)
                        return@get
                    }
                    val order = ordersRepository.orderById(id)
                    if (order == null) {
                        call.respond(HttpStatusCode.NotFound)
                    } else {
                        call.respond(order)
                    }
                }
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
                    val user : User = userRepository.userByMail(mail) as User
                    val order = call.receive<Order>()
                    ordersRepository.addOrder(order, user )
                    call.respond(HttpStatusCode.Created)
                } catch (ex: IllegalStateException) {
                    call.respond(HttpStatusCode.BadRequest)
                }
            }

            delete("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@delete
                }
                if (ordersRepository.removeOrder(id)) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}