package hu.domoszlai.cinemamanager.activities

import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

import hu.domoszlai.cinemamanager.R
import hu.domoszlai.cinemamanager.database.DatabaseHelper
import hu.domoszlai.cinemamanager.models.Reservation

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt


class ReservationsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    // Grafikus elemek
    private lateinit var etSearch: EditText

    private lateinit var btnAll: AppCompatButton
    private lateinit var btnActive: AppCompatButton
    private lateinit var btnPast: AppCompatButton

    private lateinit var tvReservationCount: TextView
    private lateinit var tvReservationTotal: TextView

    private lateinit var reservationContainer: LinearLayout


    // Színbeállítások
    private val gold = Color.parseColor("#E7B85B")
    private val gray = Color.parseColor("#B1B5BF")
    private val green = Color.parseColor("#81CBA5")
    private val red = Color.parseColor("#E58383")
    private val dark = Color.parseColor("#11141B")


    // Dátum- és időkezelés
    private val zone = ZoneId.systemDefault()

    private val dateTimeFormat =
        DateTimeFormatter.ofPattern("yyyy.MM.dd. HH:mm")


    // Foglalások szűrési lehetőségei
    private enum class ReservationFilter {

        ALL,
        ACTIVE,
        PAST
    }

    private var currentFilter =
        ReservationFilter.ALL


    // ==================================================
    // ACTIVITY LETREHOZASA
    // ==================================================

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        supportActionBar?.hide()

        setContentView(R.layout.activity_reservations)

        window.statusBarColor = dark
        window.navigationBarColor = dark

        dbHelper = DatabaseHelper(this)


        // Grafikus elemek hozzárendelése
        etSearch =
            findViewById(R.id.etReservationSearch)

        btnAll =
            findViewById(R.id.btnAllReservations)

        btnActive =
            findViewById(R.id.btnActiveReservations)

        btnPast =
            findViewById(R.id.btnPastReservations)

        tvReservationCount =
            findViewById(R.id.tvReservationCount)

        tvReservationTotal =
            findViewById(R.id.tvReservationTotal)

        reservationContainer =
            findViewById(R.id.reservationContainer)


        // Vissza a főmenübe
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }


        // ----------------------------------------------
        // SZUROGOMBOK ESEMENYKEZELESE
        // ----------------------------------------------

        btnAll.setOnClickListener {

            currentFilter = ReservationFilter.ALL

            refreshReservations()
        }


        btnActive.setOnClickListener {

            currentFilter = ReservationFilter.ACTIVE

            refreshReservations()
        }


        btnPast.setOnClickListener {

            currentFilter = ReservationFilter.PAST

            refreshReservations()
        }


        // ----------------------------------------------
        // KERESES G EPELES KOZBEN
        // ----------------------------------------------

        etSearch.addTextChangedListener(

            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {

                    refreshReservations()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )


        // Korábbi szűrő visszaállítása
        savedInstanceState?.getString("filter")?.let {

            currentFilter =
                ReservationFilter.valueOf(it)
        }
    }


    override fun onResume() {

        super.onResume()

        // Foglalások frissítése visszatéréskor
        refreshReservations()
    }


    override fun onSaveInstanceState(outState: Bundle) {

        outState.putString(
            "filter",
            currentFilter.name
        )

        super.onSaveInstanceState(outState)
    }


    // ==================================================
    // FOGLALASOK LISTAZASA ES SZURESE
    // ==================================================

    private fun refreshReservations() {

        updateFilterButtons()

        val search = etSearch.text.toString()

        val now = System.currentTimeMillis()


        // Foglalások lekérdezése
        val allReservations =
            dbHelper.getReservations(search)


        // Aktuális és korábbi foglalások szűrése
        val reservations =
            when (currentFilter) {

                ReservationFilter.ALL -> {

                    allReservations
                }

                ReservationFilter.ACTIVE -> {

                    allReservations.filter {
                        it.endTime > now
                    }
                }

                ReservationFilter.PAST -> {

                    allReservations.filter {
                        it.endTime <= now
                    }
                }
            }


        // Korábbi grafikus elemek törlése
        reservationContainer.removeAllViews()


        // Jegyek számának összesítése
        val totalTickets =
            reservations.sumOf {
                it.seatCount
            }


        // Foglalások teljes jegyértéke
        val totalPrice =
            reservations.sumOf {
                it.totalPrice
            }


        // Összesítő adatok megjelenítése
        tvReservationCount.text =

            "Foglalások: ${reservations.size} • " +
                    "$totalTickets db jegy"


        tvReservationTotal.text =

            "Összesített jegyérték: " +
                    formatPrice(totalPrice)


        // Üres lista kezelése
        if (reservations.isEmpty()) {

            val empty = TextView(this).apply {

                text = when {

                    search.isNotBlank() ->
                        "Nincs megfelelő találat."

                    currentFilter ==
                            ReservationFilter.ACTIVE ->
                        "Nincs aktuális foglalás."

                    currentFilter ==
                            ReservationFilter.PAST ->
                        "Nincs korábbi foglalás."

                    else ->
                        "Még nincs foglalás az adatbázisban."
                }

                textSize = 16f

                setTextColor(gray)

                setPadding(
                    dp(12),
                    dp(20),
                    dp(12),
                    dp(20)
                )
            }

            reservationContainer.addView(empty)

            return
        }


        // Foglalási kártyák létrehozása
        for (reservation in reservations) {

            addReservationCard(reservation)
        }
    }


    // ==================================================
    // SZUROGOMBOK MEGJELENITESE
    // ==================================================

    private fun updateFilterButtons() {

        setFilterButtonStyle(
            btnAll,
            currentFilter == ReservationFilter.ALL
        )

        setFilterButtonStyle(
            btnActive,
            currentFilter == ReservationFilter.ACTIVE
        )

        setFilterButtonStyle(
            btnPast,
            currentFilter == ReservationFilter.PAST
        )
    }


    private fun setFilterButtonStyle(
        button: AppCompatButton,
        selected: Boolean
    ) {

        if (selected) {

            // Kiválasztott szűrő arany háttérrel
            val background =
                GradientDrawable().apply {

                    setColor(gold)

                    cornerRadius = dp(12).toFloat()
                }

            button.background = background

            button.setTextColor(dark)

        } else {

            // Nem kiválasztott szűrő
            button.setBackgroundResource(
                R.drawable.menu_button
            )

            button.setTextColor(gold)
        }

        button.backgroundTintList = null

        button.supportBackgroundTintList = null

        button.isSelected = selected
    }


    // ==================================================
    // FOGLALASI KARTYA LETREHOZASA
    // ==================================================

    private fun addReservationCard(
        reservation: Reservation
    ) {

        val card = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setBackgroundResource(
                R.drawable.menu_button
            )

            setPadding(
                dp(14),
                dp(14),
                dp(14),
                dp(14)
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                bottomMargin = dp(12)
            }
        }


        // ----------------------------------------------
        // FOGLALASI AZONOSITO ES ALLAPOT
        // ----------------------------------------------

        val header = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL
        }


        val tvCode = TextView(this).apply {

            text = reservation.bookingCode

            textSize = 18f

            setTextColor(gold)

            setTypeface(null, Typeface.BOLD)

            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }


        // Foglalás állapotának meghatározása
        val now = System.currentTimeMillis()

        val isUpcoming =
            reservation.startTime > now

        val isFinished =
            reservation.endTime <= now


        val tvStatus = TextView(this).apply {

            text = when {

                isFinished -> "Befejeződött"

                isUpcoming -> "Aktuális"

                else -> "Folyamatban"
            }

            setTextColor(

                when {

                    isFinished -> gray

                    isUpcoming -> green

                    else -> gold
                }
            )

            textSize = 12f
        }


        header.addView(tvCode)
        header.addView(tvStatus)

        card.addView(header)


        // ----------------------------------------------
        // FOGLALO NEVE
        // ----------------------------------------------

        val customer = TextView(this).apply {

            text = reservation.customerName

            textSize = 22f

            setTextColor(Color.WHITE)

            setTypeface(null, Typeface.BOLD)

            setPadding(0, dp(12), 0, dp(8))
        }

        card.addView(customer)

        card.addView(createDivider())


        // ----------------------------------------------
        // FILM ES VETITES ADATAI
        // ----------------------------------------------

        val movieTitle = TextView(this).apply {

            text = reservation.movieTitle

            textSize = 20f

            setTextColor(gold)

            setTypeface(null, Typeface.BOLD)

            setPadding(0, dp(10), 0, 0)
        }

        card.addView(movieTitle)


        // Moziterem
        card.addView(

            createInfoText(
                reservation.hallName,
                gray
            )
        )


        // Vetítés kezdete
        card.addView(

            createInfoText(
                "Kezdés: " +
                        formatDateTime(
                            reservation.startTime
                        ),
                Color.WHITE
            )
        )


        // Vetítés vége
        card.addView(

            createInfoText(
                "Befejezés: " +
                        formatDateTime(
                            reservation.endTime
                        ),
                gray
            )
        )


        // Jegyár
        card.addView(

            createInfoText(
                "Jegyár: " +
                        formatPrice(
                            reservation.ticketPrice.toLong()
                        ) + " / fő",
                gray
            )
        )


        // ----------------------------------------------
        // LEFOGLALT ULOHELYEK
        // ----------------------------------------------

        card.addView(

            createInfoText(
                "Lefoglalt ülőhelyek:",
                Color.WHITE
            )
        )


        card.addView(
            createSeatLabels(
                reservation.seatLabels
            )
        )


        card.addView(createDivider())


        // ----------------------------------------------
        // JEGYEK SZAMA ES TELJES AR
        // ----------------------------------------------

        val priceRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            setPadding(0, dp(10), 0, dp(10))
        }


        val tvTickets = TextView(this).apply {

            text = "${reservation.seatCount} db jegy"

            textSize = 15f

            setTextColor(gray)

            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }


        val tvPrice = TextView(this).apply {

            text =
                formatPrice(reservation.totalPrice)

            textSize = 23f

            setTextColor(gold)

            setTypeface(null, Typeface.BOLD)
        }


        priceRow.addView(tvTickets)
        priceRow.addView(tvPrice)

        card.addView(priceRow)


        // Foglalás létrehozásának időpontja
        val tvCreatedAt = TextView(this).apply {

            text =

                "Foglalva: " +
                        formatDateTime(
                            reservation.createdAt
                        )

            textSize = 12f

            setTextColor(gray)

            setPadding(0, 0, 0, dp(12))
        }

        card.addView(tvCreatedAt)


        // ----------------------------------------------
        // FOGLALAS LEMONDASA GOMB
        // ----------------------------------------------

        val btnCancel = AppCompatButton(this).apply {

            text =

                if (isUpcoming) {

                    "Foglalás lemondása"

                } else {

                    "Nem mondható le"
                }

            isAllCaps = false

            textSize = 15f

            setTextColor(red)

            setBackgroundResource(
                R.drawable.menu_button
            )

            backgroundTintList = null

            supportBackgroundTintList = null

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )


            // Elkezdődött vetítés nem mondható le
            isEnabled = isUpcoming

            alpha =
                if (isUpcoming) 1f else 0.4f
        }


        btnCancel.setOnClickListener {

            confirmCancellation(reservation)
        }


        card.addView(btnCancel)

        reservationContainer.addView(card)
    }


    // ==================================================
    // ULOHELYEK GRAFIKUS MEGJELENITESE
    // ==================================================

    private fun createSeatLabels(
        labels: List<String>
    ): LinearLayout {

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(0, dp(8), 0, dp(12))
        }


        // Egy sorban legfeljebb 6 ülőhely
        for (group in labels.chunked(6)) {

            val row = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL

                gravity = Gravity.START
            }


            for (label in group) {

                val seatBackground =
                    GradientDrawable().apply {

                        setColor(
                            Color.parseColor("#347C5C")
                        )

                        cornerRadius =
                            dp(6).toFloat()

                        setStroke(
                            dp(1),
                            Color.parseColor("#519B79")
                        )
                    }


                val seat = TextView(this).apply {

                    text = label

                    textSize = 13f

                    setTextColor(Color.WHITE)

                    setTypeface(null, Typeface.BOLD)

                    gravity = Gravity.CENTER

                    background = seatBackground

                    layoutParams =
                        LinearLayout.LayoutParams(
                            0,
                            dp(32),
                            1f
                        ).apply {

                            setMargins(
                                dp(2),
                                dp(2),
                                dp(2),
                                dp(2)
                            )
                        }
                }

                row.addView(seat)
            }


            // Üres helyek a sor végén,
            // hogy minden ülőhely azonos szélességű legyen
            repeat(6 - group.size) {

                val space = View(this)

                space.layoutParams =
                    LinearLayout.LayoutParams(
                        0,
                        dp(32),
                        1f
                    ).apply {

                        setMargins(
                            dp(2),
                            dp(2),
                            dp(2),
                            dp(2)
                        )
                    }

                row.addView(space)
            }

            container.addView(row)
        }

        return container
    }


    // ==================================================
    // FOGLALAS LEMONDASA
    // ==================================================

    private fun confirmCancellation(
        reservation: Reservation
    ) {

        AlertDialog.Builder(this)

            .setTitle("Foglalás lemondása")

            .setMessage(

                "Biztosan lemondod ezt a foglalást?\n\n" +

                        "${reservation.bookingCode}\n\n" +

                        "Foglaló: ${reservation.customerName}\n" +

                        "Film: ${reservation.movieTitle}\n" +

                        "Terem: ${reservation.hallName}\n\n" +

                        "Ülőhelyek: " +
                        reservation.seatLabels.joinToString(", ") +
                        "\n\n" +

                        "Jegyek száma: ${reservation.seatCount}\n" +

                        "Jegyérték: " +
                        formatPrice(
                            reservation.totalPrice
                        ) + "\n\n" +

                        "A foglalás törlődik, és az összes " +
                        "hozzá tartozó ülőhely felszabadul."
            )

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Lemondás") { _, _ ->

                try {

                    val success =
                        dbHelper.cancelReservation(
                            reservation.id
                        )


                    if (success) {

                        refreshReservations()

                        AlertDialog.Builder(this)

                            .setTitle(
                                "Sikeres lemondás!"
                            )

                            .setMessage(

                                "A(z) " +
                                        reservation.bookingCode +
                                        " foglalást töröltük.\n\n" +

                                        "${reservation.seatCount} " +
                                        "ülőhely felszabadult."
                            )

                            .setPositiveButton(
                                "OK",
                                null
                            )

                            .show()

                    } else {

                        refreshReservations()

                        showError(
                            "A foglalás nem található!"
                        )
                    }

                } catch (e: IllegalStateException) {

                    refreshReservations()

                    showError(

                        e.message ?:
                        "A foglalás nem mondható le!"
                    )

                } catch (e: IllegalArgumentException) {

                    showError(

                        e.message ?:
                        "Érvénytelen foglalás!"
                    )

                } catch (e: SQLiteException) {

                    showError(

                        "Adatbázis-hiba: ${e.message}"
                    )
                }
            }

            .show()
    }


    // ==================================================
    // KIEGESZITO FUGGVENYEK
    // ==================================================

    // Információs szövegek létrehozása
    private fun createInfoText(
        value: String,
        color: Int
    ): TextView {

        return TextView(this).apply {

            text = value

            textSize = 14f

            setTextColor(color)

            setPadding(0, dp(6), 0, 0)
        }
    }


    // Elválasztó vonal létrehozása
    private fun createDivider(): View {

        return View(this).apply {

            setBackgroundColor(
                Color.parseColor("#454952")
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {

                topMargin = dp(6)

                bottomMargin = dp(6)
            }
        }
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


    // Hibaüzenet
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
