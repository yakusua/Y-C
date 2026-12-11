package com.example.routes

import com.example.service.AuthService
import com.example.model.LoginRequest
import com.example.model.RegisterRequest
import com.example.usecase.LoginResult
import com.example.usecase.LoginUseCase
import com.example.model.User
import com.example.model.RequestValidation
import com.example.repository.UserRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import io.ktor.server.routing.route
fun Route.authRoutes(usersRepository: UserRepository, loginUseCase: LoginUseCase) {
    route("/auth") {
        post("/login") {
            val loginRequest = call.receive<LoginRequest>()
            when (val result = loginUseCase.execute(loginRequest)) {
                LoginResult.InvalidRequest ->
                    call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid login data"))
                LoginResult.InvalidCredentials ->
                    call.respond(HttpStatusCode.Unauthorized, mapOf("error" to "Invalid credentials"))
                LoginResult.TooManyAttempts ->
                    call.respond(HttpStatusCode.TooManyRequests, mapOf("error" to "Too many login attempts"))
                is LoginResult.Authenticated ->
                    call.respond(mapOf("token" to result.token))
            }
        }

        post("/register") {
            val registerRequest = call.receive<RegisterRequest>()
            try {
                RequestValidation.validateRegister(registerRequest)
            } catch (cause: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, mapOf("error" to "Invalid registration data"))
                return@post
            }

            val email = registerRequest.email.lowercase().trim()
            if (usersRepository.userByMail(email) != null) {
                call.respond(HttpStatusCode.Conflict, mapOf("error" to "Email is already registered"))
                return@post
            }

            val hashedPassword = AuthService.hashPassword(registerRequest.password)
            val user = User(
                id = 0,
                name = registerRequest.name.trim(),
                mail = email,
                phoneNumber = registerRequest.phoneNumber.trim(),
                password = hashedPassword,
            )
            usersRepository.addUser(user)
            call.respond(HttpStatusCode.Created, mapOf("message" to "User registered"))
        }
    }
}
