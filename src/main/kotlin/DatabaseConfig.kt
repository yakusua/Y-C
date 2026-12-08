package com.example

fun getEnv(name: String): String =
    System.getProperty(name)
        ?: System.getenv(name)
        ?: dotenv[name]
        ?: error("Missing required setting: $name")