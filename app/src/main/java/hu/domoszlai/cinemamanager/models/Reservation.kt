package hu.domoszlai.cinemamanager.models

// Egy foglalás teljes adatainak tárolása
data class Reservation(

    val id: Long,
    val screeningId: Long,
    val customerName: String,
    val createdAt: Long,

    // Vetítés adatai
    val movieTitle: String,
    val hallName: String,
    val startTime: Long,
    val endTime: Long,
    val ticketPrice: Int,

    // Lefoglalt ülőhelyek
    val seatLabels: List<String>

) {

    // Foglalási azonosító
    val bookingCode: String
        get() = "CM-" +
                id.toString().padStart(6, '0')


    // Lefoglalt jegyek száma
    val seatCount: Int
        get() = seatLabels.size


    // Fizetendő összeg
    val totalPrice: Long
        get() = ticketPrice.toLong() * seatCount


    // Aktuális-e még a foglalás?
    val isUpcoming: Boolean
        get() = startTime > System.currentTimeMillis()


    // Befejeződött-e már a vetítés?
    val isFinished: Boolean
        get() = endTime <= System.currentTimeMillis()
}
