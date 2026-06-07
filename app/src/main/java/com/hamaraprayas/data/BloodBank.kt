package com.hamaraprayas.data

data class BloodBank(
    val id: Long,
    val name: String,
    val lat: Double,
    val lon: Double,
    val address: String?,
    val phone: String?
)
