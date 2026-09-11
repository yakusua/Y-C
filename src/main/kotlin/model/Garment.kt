package com.example.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal

@Serializable
data class Garment(
    override var id: Int,
    override var title: String,
    override var description: String?,
    override var stock: Int,
    override var price: Double,
    val materialTextile: String
) : Product