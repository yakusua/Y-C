package com.example.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
sealed interface Product {
    var id: Int
    var title: String
    var description: String?
    var stock: Int
    var price: Double
}
