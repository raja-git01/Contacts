package com.example.practice_recycularview

data class Contact(
    val id: Int,
    val name: String,
    val phone: String,
    val email: String,
    val isFavorite: Boolean = false
)