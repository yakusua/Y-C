package com.example.routes

import com.example.AuthService
import com.example.model.LoginRequest
import com.example.model.RegisterRequest
import com.example.model.Admin
import com.example.model.User
import com.example.repository.UserRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.util.Locale
import java.util.Locale.getDefault

fun Route.authRoutes(usersRepository: UserRepository) {
    route("/auth") {
        post("/login") {
            val loginRequest = call.receive<LoginRequest>()
            val user = usersRepository.userByMail(loginRequest.email)

            if ((user == null) || !AuthService.verifyPassword(loginRequest.password,  user.password )) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Invalid credentials"))
                return@post
            }

            val role = if (user is Admin) "ADMIN" else "USER"
            val token = AuthService.generateToken(user.id, user.mail,role)
            call.respond(mapOf("token" to token))
        }

        post("/register") {
            val registerRequest = call.receive<RegisterRequest>()
            val hashedPassword = AuthService.hashPassword(registerRequest.password)
            val user = User(
                id = 0,
                name = registerRequest.name,
                mail = registerRequest.email,
                phoneNumber = registerRequest.phoneNumber,
                password = hashedPassword,
            )
            usersRepository.addUser(user)
            call.respond(HttpStatusCode.Created, mapOf("message" to "User registered"))
        }
    }
}
