package hu.domoszlai.cinemamanager.models

// Egy film adatainak tárolására szolgáló osztály
data class Movie(

    val id: Long = 0,
    val title: String,
    val genre: String,
    val duration: Int,
    val ageRating: Int,
    val mainActor: String = ""

)