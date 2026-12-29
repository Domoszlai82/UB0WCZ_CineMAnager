package hu.domoszlai.cinemamanager.models

// Moziterem adatainak tárolása
data class Hall(

    val id: Long = 0,
    val name: String,
    val rowCount: Int,
    val seatsPerRow: Int

) {

    // Terem teljes befogadóképessége
    val capacity: Int
        get() = rowCount * seatsPerRow
}
