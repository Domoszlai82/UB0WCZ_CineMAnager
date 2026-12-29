package hu.domoszlai.cinemamanager.models

// Egy mozivetítés adatainak tárolása
data class Screening(

    val id: Long,
    val movieId: Long,
    val hallId: Long,
    val startTime: Long,
    val endTime: Long,
    val cleaningMinutes: Int,
    val ticketPrice: Int,

    // Kapcsolódó táblákból lekérdezett adatok
    val movieTitle: String,
    val hallName: String,
    val capacity: Int,
    val reservedSeats: Int

) {

    // Szabad ülőhelyek száma
    val freeSeats: Int
        get() = capacity - reservedSeats

    // Terem felszabadulásának időpontja
    val availableFrom: Long
        get() = endTime + cleaningMinutes * 60_000L
}
