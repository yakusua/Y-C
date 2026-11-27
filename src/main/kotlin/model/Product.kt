package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class Product(
     var id: Int,
     var title: String,
     var description: String?,
     var stock: Int,
     var price: Double,
)