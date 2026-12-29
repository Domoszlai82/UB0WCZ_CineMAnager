package hu.domoszlai.cinemamanager.models

// Egy sikeres foglalás eredménye
data class BookingResult(

    val reservationId: Long,
    val customerName: String,
    val screeningId: Long,
    val seatCount: Int,
    val totalPrice: Long

) {

    // Megjeleníthető foglalási azonosító
    val bookingCode: String
        get() = "CM-" +
                reservationId.toString().padStart(6, '0')
}
