package com.example.practice_recycularview

object SampleData {
    private val names = listOf(
        "Asha", "Bala", "Chitra", "Deepak", "Elan",
        "Farah", "Gokul", "Hema", "Imran", "Janani"
    )
    val contacts: List<Contact> = (1..1000).map { i ->
        Contact(
            id = i,
            name = "${names[(i - 1) % names.size]} $i",
            phone = if(i%5==0) "" else "98400 ${10000 + i}",
            email = "example$i@gmail.com",
            isFavorite = i % 7 == 0
        )
    }
}