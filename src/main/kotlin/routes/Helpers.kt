package com.example.routes

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

fun ApplicationCall.requireAdmin(): Boolean {
    val principal = this.principal<JWTPrincipal>() ?: return false
    val role = principal.payload.getClaim("role")?.asString()
    return role == "ADMIN"
}

