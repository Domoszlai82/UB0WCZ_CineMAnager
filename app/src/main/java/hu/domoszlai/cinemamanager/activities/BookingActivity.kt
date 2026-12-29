package hu.domoszlai.cinemamanager.activities

import android.app.DatePickerDialog
import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

import hu.domoszlai.cinemamanager.R
import hu.domoszlai.cinemamanager.database.DatabaseHelper
import hu.domoszlai.cinemamanager.models.Screening
import hu.domoszlai.cinemamanager.models.Seat

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt


class BookingActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    // Grafikus elemek
    private lateinit var btnDate: Button
    private lateinit var btnSelectScreening: Button
    private lateinit var btnConfirmBooking: Button

    private lateinit var tvScreeningDetails: TextView
    private lateinit var tvSeatAvailability: TextView
    private lateinit var tvSelectedSeats: TextView
    private lateinit var tvTicketCount: TextView
    private lateinit var tvTotalPrice: TextView

    private lateinit var seatContainer: LinearLayout


    // Színbeállítások
    private val gold = Color.parseColor("#E7B85B")
    private val gray = Color.parseColor("#B1B5BF")
    private val green = Color.parseColor("#347C5C")
    private val red = Color.parseColor("#A94448")
    private val dark = Color.parseColor("#11141B")


    // Dátum- és időkezelés
    private val zone = ZoneId.systemDefault()

    private val dateFormat =
        DateTimeFormatter.ofPattern("yyyy.MM.dd.")

    private val timeFormat =
        DateTimeFormatter.ofPattern("HH:mm")

    private val dateTimeFormat =
        DateTimeFormatter.ofPattern("yyyy.MM.dd. HH:mm")

    private var selectedDate = LocalDate.now(zone)


    // Vetítések és ülőhelyek
    private var screenings = listOf<Screening>()

    private var selectedScreening: Screening? = null

    private var seats = listOf<Seat>()

    private val selectedSeatIds = mutableSetOf<Long>()


    // ==================================================
    // ACTIVITY LETREHOZASA
    // ==================================================

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        supportActionBar?.hide()

        setContentView(R.layout.activity_booking)

        window.statusBarColor = dark
        window.navigationBarColor = dark

        dbHelper = DatabaseHelper(this)


        // Grafikus elemek hozzárendelése
        btnDate =
            findViewById(R.id.btnBookingDate)

        btnSelectScreening =
            findViewById(R.id.btnSelectScreening)

        btnConfirmBooking =
            findViewById(R.id.btnConfirmBooking)

        tvScreeningDetails =
            findViewById(R.id.tvScreeningDetails)

        tvSeatAvailability =
            findViewById(R.id.tvSeatAvailability)

        tvSelectedSeats =
            findViewById(R.id.tvSelectedSeats)

        tvTicketCount =
            findViewById(R.id.tvTicketCount)

        tvTotalPrice =
            findViewById(R.id.tvTotalPrice)

        seatContainer =
            findViewById(R.id.seatContainer)


        // Vissza a főmenübe
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }


        // Dátum kiválasztása
        btnDate.setOnClickListener {
            showDatePicker()
        }


        // Vetítés kiválasztása
        btnSelectScreening.setOnClickListener {
            showScreeningSelector()
        }


        // Foglalás véglegesítése
        btnConfirmBooking.setOnClickListener {
            showBookingDialog()
        }
    }


    override fun onResume() {

        super.onResume()

        refreshDay(selectedScreening?.id)
    }


    // ==================================================
    // DATUM KIVALASZTASA
    // ==================================================

    private fun showDatePicker() {

        val today = LocalDate.now(zone)

        val lastDay = today.plusDays(13)

        val initialDate =
            selectedDate.coerceIn(today, lastDay)

        val dialog = DatePickerDialog(

            this,

            { _, year, month, day ->

                selectedDate = LocalDate.of(
                    year,
                    month + 1,
                    day
                )

                refreshDay()
            },

            initialDate.year,

            initialDate.monthValue - 1,

            initialDate.dayOfMonth
        )


        // A 14 napos időszak beállítása
        dialog.datePicker.minDate =
            today.atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()

        dialog.datePicker.maxDate =
            lastDay.plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli() - 1L

        dialog.show()
    }


    // ==================================================
    // VETITESEK BETOLTESE
    // ==================================================

    private fun refreshDay(
        preferredScreeningId: Long? = null
    ) {

        val today = LocalDate.now(zone)

        selectedDate = selectedDate.coerceIn(
            today,
            today.plusDays(13)
        )

        btnDate.text =
            selectedDate.format(dateFormat)


        // Csak a még el nem kezdődött vetítések
        val now = System.currentTimeMillis()

        screenings = dbHelper
            .getScreenings(selectedDate)
            .filter {
                it.startTime > now
            }


        // Korábbi kiválasztások törlése
        selectedSeatIds.clear()

        seatContainer.removeAllViews()


        // Nincs foglalható vetítés
        if (screenings.isEmpty()) {

            selectedScreening = null

            seats = emptyList()

            btnSelectScreening.text =
                "Nincs foglalható vetítés"

            btnSelectScreening.isEnabled = false

            btnSelectScreening.alpha = 0.5f

            tvScreeningDetails.text =
                "Válassz másik dátumot a naptárban!"

            refreshSummary()

            return
        }


        btnSelectScreening.isEnabled = true

        btnSelectScreening.alpha = 1f


        // Vetítés automatikus kiválasztása
        val screening = screenings.firstOrNull {
            it.id == preferredScreeningId
        } ?: screenings.first()


        selectScreening(screening)
    }


    // Vetítések kiválasztása listából
    private fun showScreeningSelector() {

        if (screenings.isEmpty()) {
            return
        }

        val labels = screenings.map {

            "${formatTime(it.startTime)} – " +
                    "${it.movieTitle}\n" +
                    "${it.hallName} | " +
                    "${it.freeSeats} szabad hely"

        }.toTypedArray()


        AlertDialog.Builder(this)

            .setTitle("Vetítés kiválasztása")

            .setItems(labels) { _, position ->

                selectScreening(
                    screenings[position]
                )
            }

            .setNegativeButton("Mégse", null)

            .show()
    }


    // Egy vetítés kiválasztása
    private fun selectScreening(
        screening: Screening
    ) {

        selectedScreening = screening

        selectedSeatIds.clear()


        // Vetítés adatainak megjelenítése
        btnSelectScreening.text =

            "${screening.movieTitle}\n" +

                    formatTime(screening.startTime)


        tvScreeningDetails.text =

            "${screening.hallName}\n" +

                    "Vetítés: " +
                    formatDateTime(screening.startTime) +
                    " – " +
                    formatDateTime(screening.endTime) +
                    "\n" +

                    "Jegyár: " +
                    formatPrice(
                        screening.ticketPrice.toLong()
                    ) + " / fő"


        // Ülőhelyek lekérdezése
        seats = dbHelper.getSeatsForScreening(
            screening.id
        )


        renderSeats()

        refreshSummary()
    }


    // ==================================================
    // GRAFIKUS ULOHELYEK
    // ==================================================

    private fun renderSeats() {

        seatContainer.removeAllViews()

        if (seats.isEmpty()) {

            val message = TextView(this).apply {

                text = "Nincsenek elérhető ülőhelyek."

                textSize = 15f

                setTextColor(gray)
            }

            seatContainer.addView(message)

            return
        }


        // Ülőhelyek soronkénti csoportosítása
        val groupedSeats = seats

            .groupBy { it.rowNumber }

            .toSortedMap()


        val maxSeatNumber =
            seats.maxOf { it.seatNumber }


        // Ülőhelyek fejlécének számozása
        val header = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            createSeatLabel("", 28)
        )

        for (number in 1..maxSeatNumber) {

            header.addView(
                createSeatLabel(
                    number.toString(),
                    48
                )
            )
        }

        seatContainer.addView(header)


        // Ülőhelyek létrehozása soronként
        for ((rowNumber, rowSeats) in groupedSeats) {

            val row = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL

                gravity = Gravity.CENTER_VERTICAL
            }


            // Sor betűjele: A, B, C...
            val rowLetter =
                ('A' + (rowNumber - 1)).toString()


            row.addView(
                createSeatLabel(rowLetter, 28)
            )


            for (number in 1..maxSeatNumber) {

                val seat = rowSeats.firstOrNull {
                    it.seatNumber == number
                }

                if (seat != null) {

                    row.addView(
                        createSeatButton(seat)
                    )

                } else {

                    row.addView(
                        createSeatLabel("", 48)
                    )
                }
            }

            seatContainer.addView(row)
        }
    }


    // Sor- és oszlopfeliratok
    private fun createSeatLabel(
        value: String,
        width: Int
    ): TextView {

        return TextView(this).apply {

            text = value

            textSize = 12f

            setTextColor(gray)

            gravity = Gravity.CENTER

            layoutParams =
                LinearLayout.LayoutParams(
                    dp(width),
                    dp(28)
                )
        }
    }


    // Kattintható ülőhely létrehozása
    private fun createSeatButton(
        seat: Seat
    ): AppCompatButton {

        val button = AppCompatButton(this).apply {

            textSize = 12f

            isAllCaps = false

            setTypeface(null, Typeface.BOLD)

            minWidth = 0
            minimumWidth = 0

            minHeight = 0
            minimumHeight = 0

            setPadding(0, 0, 0, 0)

            gravity = Gravity.CENTER

            backgroundTintList = null

            supportBackgroundTintList = null

            stateListAnimator = null

            layoutParams =
                LinearLayout.LayoutParams(
                    dp(44),
                    dp(44)
                ).apply {

                    setMargins(
                        dp(2),
                        dp(2),
                        dp(2),
                        dp(2)
                    )
                }
        }


        updateSeatButton(button, seat)


        // Foglalt ülőhely nem választható
        button.isEnabled = !seat.isReserved


        // Kiválasztás vagy visszavonás
        button.setOnClickListener {

            if (seat.isReserved) {
                return@setOnClickListener
            }

            if (selectedSeatIds.contains(seat.id)) {

                selectedSeatIds.remove(seat.id)

            } else {

                selectedSeatIds.add(seat.id)
            }

            updateSeatButton(button, seat)

            refreshSummary()
        }

        return button
    }


    // Ülőhely állapotának megjelenítése
    private fun updateSeatButton(
        button: AppCompatButton,
        seat: Seat
    ) {

        val isSelected =
            selectedSeatIds.contains(seat.id)


        val backgroundColor = when {

            seat.isReserved -> red

            isSelected -> gold

            else -> green
        }


        val seatBackground =
            GradientDrawable().apply {

                setColor(backgroundColor)

                cornerRadius = dp(6).toFloat()

                setStroke(
                    dp(1),
                    Color.parseColor("#666666")
                )
            }


        button.background = seatBackground

        button.backgroundTintList = null

        button.supportBackgroundTintList = null


        // Ülőhely felirata
        button.text = when {

            seat.isReserved -> "×"

            isSelected -> "✓"

            else -> seat.seatNumber.toString()
        }


        button.setTextColor(

            if (isSelected) {
                dark
            } else {
                Color.WHITE
            }
        )


        // Ülőhely akadálymentes megnevezése
        val state = when {

            seat.isReserved -> "foglalt"

            isSelected -> "kiválasztott"

            else -> "szabad"
        }

        button.contentDescription =
            "${seat.label} ülőhely, $state"
    }


    // ==================================================
    // FOGLALASI OSSZESITO
    // ==================================================

    private fun refreshSummary() {

        val screening = selectedScreening

        val freeSeats = seats.count {
            !it.isReserved
        }


        // Szabad ülőhelyek száma
        tvSeatAvailability.text =

            "Szabad helyek: $freeSeats / ${seats.size}"


        // Kiválasztott ülőhelyek
        val selected = seats.filter {

            selectedSeatIds.contains(it.id)
        }


        val labels = selected

            .map { it.label }

            .joinToString(", ")


        tvSelectedSeats.text =

            "Kiválasztott helyek: " +

                    if (labels.isEmpty()) {
                        "nincs"
                    } else {
                        labels
                    }


        // Jegyek száma
        tvTicketCount.text =

            "Jegyek száma: ${selected.size} db"


        // Fizetendő összeg
        val totalPrice =

            (screening?.ticketPrice ?: 0)
                .toLong() * selected.size


        tvTotalPrice.text =
            formatPrice(totalPrice)


        // Foglalás gomb engedélyezése
        val canBook =

            screening != null &&

                    selected.isNotEmpty() &&

                    screening.startTime >
                    System.currentTimeMillis()


        btnConfirmBooking.isEnabled = canBook

        btnConfirmBooking.alpha =

            if (canBook) 1f else 0.4f
    }


    // ==================================================
    // FOGLALAS VEGLEGESITESE
    // ==================================================

    private fun showBookingDialog() {

        val screening =
            selectedScreening ?: return


        val selected = seats.filter {

            selectedSeatIds.contains(it.id)
        }


        if (selected.isEmpty()) {

            showError(
                "Legalább egy ülőhelyet válassz ki!"
            )

            return
        }


        val seatLabels = selected

            .map { it.label }

            .joinToString(", ")


        val totalPrice =

            screening.ticketPrice.toLong() *
                    selected.size


        // Adatfelviteli ablak
        val form = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(12)
            )
        }


        // Foglalás összesítése
        val tvSummary = TextView(this).apply {

            text =

                "${screening.movieTitle}\n\n" +

                        "${screening.hallName}\n" +

                        formatDateTime(
                            screening.startTime
                        ) + "\n\n" +

                        "Ülőhelyek: $seatLabels\n" +

                        "Jegyek száma: ${selected.size} db\n\n" +

                        "Fizetendő: " +
                        formatPrice(totalPrice)

            textSize = 16f

            setPadding(0, 0, 0, dp(16))
        }


        // Foglaló neve
        val etName = EditText(this).apply {

            hint = "Foglaló neve"

            inputType =
                InputType.TYPE_CLASS_TEXT or
                        InputType.TYPE_TEXT_FLAG_CAP_WORDS

            setSingleLine(true)
        }


        form.addView(tvSummary)

        form.addView(etName)


        val scrollView = ScrollView(this).apply {

            addView(form)
        }


        val dialog = AlertDialog.Builder(this)

            .setTitle("Foglalás véglegesítése")

            .setView(scrollView)

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Foglalás", null)

            .create()


        dialog.show()


        // Foglalás mentése
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val name =
                    etName.text.toString().trim()


                if (name.isBlank()) {

                    etName.error =
                        "Add meg a foglaló nevét!"

                    return@setOnClickListener
                }


                try {

                    // Foglalás mentése az adatbázisba
                    val result = dbHelper.addReservation(

                        screeningId = screening.id,

                        customerName = name,

                        seatIds = selected.map {
                            it.id
                        }
                    )


                    dialog.dismiss()


                    // Foglalt ülőhelyek frissítése
                    refreshDay(screening.id)


                    // Sikeres foglalás visszaigazolása
                    AlertDialog.Builder(this)

                        .setTitle("Sikeres foglalás!")

                        .setMessage(

                            "Foglalási azonosító:\n" +

                                    "${result.bookingCode}\n\n" +

                                    "Foglaló: ${result.customerName}\n\n" +

                                    "Film: ${screening.movieTitle}\n" +

                                    "Terem: ${screening.hallName}\n" +

                                    "Időpont: " +
                                    formatDateTime(
                                        screening.startTime
                                    ) + "\n\n" +

                                    "Ülőhelyek: $seatLabels\n" +

                                    "Jegyek száma: ${result.seatCount}\n\n" +

                                    "Fizetendő: " +
                                    formatPrice(
                                        result.totalPrice
                                    )
                        )

                        .setPositiveButton("OK", null)

                        .show()


                } catch (e: IllegalArgumentException) {

                    dialog.dismiss()

                    refreshDay(screening.id)

                    showError(
                        e.message ?: "Érvénytelen adat!"
                    )

                } catch (e: IllegalStateException) {

                    dialog.dismiss()

                    refreshDay(screening.id)

                    showError(
                        e.message ?: "A foglalás sikertelen!"
                    )

                } catch (e: SQLiteException) {

                    dialog.dismiss()

                    refreshDay(screening.id)

                    showError(
                        "Adatbázis-hiba: ${e.message}"
                    )
                }
            }
    }


    // ==================================================
    // KIEGESZITO FUGGVENYEK
    // ==================================================

    // Időpont formázása
    private fun formatTime(
        timestamp: Long
    ): String {

        return Instant.ofEpochMilli(timestamp)

            .atZone(zone)

            .format(timeFormat)
    }


    // Dátum és időpont formázása
    private fun formatDateTime(
        timestamp: Long
    ): String {

        return Instant.ofEpochMilli(timestamp)

            .atZone(zone)

            .format(dateTimeFormat)
    }


    // Ár formázása magyar formátumban
    private fun formatPrice(
        price: Long
    ): String {

        val formatter =
            NumberFormat.getIntegerInstance(
                Locale("hu", "HU")
            )

        return formatter.format(price) + " Ft"
    }


    // Hibaüzenet megjelenítése
    private fun showError(message: String) {

        AlertDialog.Builder(this)

            .setTitle("Figyelmeztetés")

            .setMessage(message)

            .setPositiveButton("OK", null)

            .show()
    }


    // DP érték átalakítása képponttá
    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).roundToInt()
    }


    // Adatbázis bezárása
    override fun onDestroy() {

        if (::dbHelper.isInitialized) {

            dbHelper.close()
        }

        super.onDestroy()
    }
}
