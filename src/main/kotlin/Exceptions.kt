package com.example

sealed class AppException(
    message: String
) : RuntimeException(message)

class ValidationException(
    message: String
) : AppException(message)

class ResourceNotFoundException(
    message: String
) : AppException(message)

class InsufficientStockException(
    message: String
) : AppException(message)