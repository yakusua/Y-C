package com.example

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*


fun Application.configureSecurity() {
    install(Authentication) {
        jwt("jwt-auth") {
            realm = "access to the store"
            verifier(
                JWT
                    .require(Algorithm.HMAC256(getEnv("JWT_SECRET")))
                    .withAudience("tienda_audience")
                    .withIssuer("tienda_server")
                    .build()
            )
            validate { credential ->
                if (credential.payload.getClaim("userId").asInt() != null) {
                    JWTPrincipal(credential.payload)
                } else null
            }
        }
    }
}
