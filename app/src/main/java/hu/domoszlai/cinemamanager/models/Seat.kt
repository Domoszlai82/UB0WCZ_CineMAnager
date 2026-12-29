package hu.domoszlai.cinemamanager.models

// Egy moziszék adatainak tárolása
data class Seat(

    val id: Long,
    val hallId: Long,
    val rowNumber: Int,
    val seatNumber: Int,
    val isReserved: Boolean = false

) {

    // Sor betűjelének meghatározása
    val rowLetter: String
        get() = ('A' + (rowNumber - 1)).toString()

    // Ülőhely megnevezése, például A1, B4, C6
    val label: String
        get() = "$rowLetter$seatNumber"
}
