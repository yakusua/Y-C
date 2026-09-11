package com.example

fun getEnv(name: String): String =
    System.getenv(name)
        ?: dotenv[name]
        ?: error("Missing required database setting: $name")