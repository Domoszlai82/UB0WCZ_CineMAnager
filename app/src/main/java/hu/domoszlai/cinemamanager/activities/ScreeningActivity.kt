package hu.domoszlai.cinemamanager.activities

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import hu.domoszlai.cinemamanager.R
import hu.domoszlai.cinemamanager.database.DatabaseHelper
import hu.domoszlai.cinemamanager.models.Screening
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt


class ScreeningsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    private lateinit var btnDate: Button
    private lateinit var btnPreviousDay: Button
    private lateinit var btnNextDay: Button

    private lateinit var tvSelectedDay: TextView
    private lateinit var tvScreeningCount: TextView
    private lateinit var screeningContainer: LinearLayout

    // Színbeállítások
    private val gold = Color.parseColor("#E7B85B")
    private val gray = Color.parseColor("#B1B5BF")
    private val green = Color.parseColor("#81CBA5")
    private val red = Color.parseColor("#E58383")

    // Dátum- és időkezelés
    private val zone = ZoneId.systemDefault()
    private val locale = Locale("hu", "HU")

    private var selectedDate = LocalDate.now()

    private val dateFormat =
        DateTimeFormatter.ofPattern("yyyy.MM.dd.")

    private val dayFormat =
        DateTimeFormatter.ofPattern(
            "EEEE",
            locale
        )

    private val timeFormat =
        DateTimeFormatter.ofPattern("HH:mm")

    private val dateTimeFormat =
        DateTimeFormatter.ofPattern("MM.dd. HH:mm")


    // ==================================================
    // ACTIVITY LETREHOZASA
    // ==================================================

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        supportActionBar?.hide()

        setContentView(R.layout.activity_screenings)

        window.statusBarColor =
            Color.parseColor("#11141B")

        window.navigationBarColor =
            Color.parseColor("#11141B")

        dbHelper = DatabaseHelper(this)

        // Grafikus elemek hozzárendelése
        btnDate = findViewById(R.id.btnDate)

        btnPreviousDay =
            findViewById(R.id.btnPreviousDay)

        btnNextDay =
            findViewById(R.id.btnNextDay)

        tvSelectedDay =
            findViewById(R.id.tvSelectedDay)

        tvScreeningCount =
            findViewById(R.id.tvScreeningCount)

        screeningContainer =
            findViewById(R.id.screeningContainer)


        // Vissza a főmenübe
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }


        // Dátum kiválasztása naptárból
        btnDate.setOnClickListener {

            showDatePicker(selectedDate) { date ->

                selectedDate = date

                refreshScreenings()
            }
        }


        // Előző nap
        btnPreviousDay.setOnClickListener {

            if (selectedDate > LocalDate.now()) {

                selectedDate =
                    selectedDate.minusDays(1)

                refreshScreenings()
            }
        }


        // Következő nap
        btnNextDay.setOnClickListener {

            if (
                selectedDate <
                LocalDate.now().plusDays(13)
            ) {

                selectedDate =
                    selectedDate.plusDays(1)

                refreshScreenings()
            }
        }


        // Új vetítés hozzáadása
        findViewById<Button>(R.id.btnAddScreening)
            .setOnClickListener {

                showScreeningDialog()
            }
    }


    override fun onResume() {

        super.onResume()

        // Műsor frissítése visszatéréskor
        refreshScreenings()
    }


    // ==================================================
    // DATUM KIVALASZTASA
    // ==================================================

    private fun showDatePicker(
        currentDate: LocalDate,
        onSelected: (LocalDate) -> Unit
    ) {

        val today = LocalDate.now()

        val lastDay = today.plusDays(13)

        val initialDate =
            currentDate.coerceIn(today, lastDay)

        val dialog = DatePickerDialog(

            this,

            { _, year, month, day ->

                val date = LocalDate.of(
                    year,
                    month + 1,
                    day
                )

                onSelected(date)
            },

            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth
        )

        // Első kiválasztható nap
        dialog.datePicker.minDate =
            today.atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()

        // Utolsó kiválasztható nap
        dialog.datePicker.maxDate =
            lastDay.plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli() - 1L

        dialog.show()
    }


    // ==================================================
    // VETITESEK LISTAZASA
    // ==================================================

    private fun refreshScreenings() {

        val today = LocalDate.now()

        val lastDay = today.plusDays(13)

        selectedDate =
            selectedDate.coerceIn(today, lastDay)

        // Dátum megjelenítése
        btnDate.text =
            selectedDate.format(dateFormat)

        tvSelectedDay.text =
            selectedDate.format(dayFormat)
                .replaceFirstChar {
                    it.uppercase(locale)
                }

        // Lapozógombok engedélyezése
        btnPreviousDay.isEnabled =
            selectedDate > today

        btnNextDay.isEnabled =
            selectedDate < lastDay

        btnPreviousDay.alpha =
            if (btnPreviousDay.isEnabled) 1f else 0.4f

        btnNextDay.alpha =
            if (btnNextDay.isEnabled) 1f else 0.4f


        // Vetítések lekérdezése
        val screenings =
            dbHelper.getScreenings(selectedDate)

        screeningContainer.removeAllViews()

        tvScreeningCount.text =
            "Vetítések száma: ${screenings.size}"


        // Üres moziműsor
        if (screenings.isEmpty()) {

            val empty = TextView(this).apply {

                text =
                    "Erre a napra még nincs vetítés."

                setTextColor(gray)

                textSize = 16f

                setPadding(
                    dp(12),
                    dp(20),
                    dp(12),
                    dp(20)
                )
            }

            screeningContainer.addView(empty)

            return
        }


        // Vetítési kártyák létrehozása
        for (screening in screenings) {

            addScreeningCard(screening)
        }
    }


    // ==================================================
    // EGY VETITES GRAFIKUS MEGJELENITESE
    // ==================================================

    private fun addScreeningCard(
        screening: Screening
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


        // Film címe
        val title = TextView(this).apply {

            text = screening.movieTitle

            textSize = 20f

            setTextColor(gold)

            setTypeface(null, Typeface.BOLD)
        }

        card.addView(title)


        // Vetítési időpont
        val start =
            formatTime(screening.startTime)

        val end =
            formatTime(screening.endTime)

        card.addView(
            createInfoText(
                "Vetítés: $start – $end",
                Color.WHITE
            )
        )


        // Moziterem
        card.addView(
            createInfoText(
                screening.hallName,
                gray
            )
        )


        // Takarítás
        card.addView(
            createInfoText(
                "Takarítás: " +
                        "${screening.cleaningMinutes} perc",
                gray
            )
        )

        card.addView(
            createInfoText(
                "Terem felszabadul: " +
                        formatTime(
                            screening.availableFrom
                        ),
                gray
            )
        )


        // Jegyár
        card.addView(
            createInfoText(
                "Jegyár: ${screening.ticketPrice} Ft / fő",
                gold
            )
        )


        // Szabad ülőhelyek
        val seatColor =
            if (screening.freeSeats > 0) {
                green
            } else {
                red
            }

        card.addView(
            createInfoText(
                "Szabad helyek: " +
                        "${screening.freeSeats} / " +
                        "${screening.capacity}",
                seatColor
            )
        )


        // Elkezdődött-e már a vetítés?
        val started =
            screening.startTime <=
                    System.currentTimeMillis()

        val editable =
            !started &&
                    screening.reservedSeats == 0


        // Állapot megjelenítése
        if (started) {

            card.addView(
                createInfoText(
                    "A vetítés már elkezdődött.",
                    red
                )
            )

        } else if (screening.reservedSeats > 0) {

            card.addView(
                createInfoText(
                    "Lefoglalt ülőhelyek: " +
                            screening.reservedSeats,
                    gold
                )
            )
        }


        // Módosítás és törlés gombok
        val buttonRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            setPadding(0, dp(12), 0, 0)
        }

        val btnEdit =
            createCardButton("Módosítás", gold)

        val btnDelete =
            createCardButton("Törlés", red)

        btnEdit.isEnabled = editable
        btnDelete.isEnabled = editable

        btnEdit.alpha =
            if (editable) 1f else 0.4f

        btnDelete.alpha =
            if (editable) 1f else 0.4f

        btnEdit.setOnClickListener {

            showScreeningDialog(screening)
        }

        btnDelete.setOnClickListener {

            confirmDelete(screening)
        }

        buttonRow.addView(btnEdit)
        buttonRow.addView(btnDelete)

        card.addView(buttonRow)

        screeningContainer.addView(card)
    }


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


    // Kártyagombok létrehozása
    private fun createCardButton(
        label: String,
        color: Int
    ): AppCompatButton {

        return AppCompatButton(this).apply {

            text = label

            textSize = 14f

            isAllCaps = false

            setTextColor(color)

            setBackgroundResource(
                R.drawable.menu_button
            )

            backgroundTintList = null

            supportBackgroundTintList = null

            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            ).apply {

                setMargins(dp(4), 0, dp(4), 0)
            }
        }
    }


    // ==================================================
    // UJ VETITES ES MODOSITAS
    // ==================================================

    private fun showScreeningDialog(
        screening: Screening? = null
    ) {

        val movies = dbHelper.getMovies()

        val halls = dbHelper.getHalls()


        // Szükséges adatok ellenőrzése
        if (movies.isEmpty()) {

            showMessage(
                "Először adj hozzá filmeket!"
            )

            return
        }

        if (halls.isEmpty()) {

            showMessage(
                "Először hozz létre mozitermet!"
            )

            return
        }


        // Adatfelviteli felület
        val form = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(12)
            )
        }


        // ----------------------------------------------
        // Film kiválasztása
        // ----------------------------------------------

        val spMovie = Spinner(this)

        val movieAdapter = ArrayAdapter(

            this,

            android.R.layout.simple_spinner_item,

            movies.map {
                "${it.title} (${it.duration} perc)"
            }
        )

        movieAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spMovie.adapter = movieAdapter

        if (screening != null) {

            val index = movies.indexOfFirst {
                it.id == screening.movieId
            }

            spMovie.setSelection(
                index.coerceAtLeast(0)
            )
        }


        // ----------------------------------------------
        // Terem kiválasztása
        // ----------------------------------------------

        val spHall = Spinner(this)

        val hallAdapter = ArrayAdapter(

            this,

            android.R.layout.simple_spinner_item,

            halls.map {
                "${it.name} (${it.capacity} fő)"
            }
        )

        hallAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spHall.adapter = hallAdapter

        if (screening != null) {

            val index = halls.indexOfFirst {
                it.id == screening.hallId
            }

            spHall.setSelection(
                index.coerceAtLeast(0)
            )
        }


        // ----------------------------------------------
        // Vetítés dátuma és kezdési időpontja
        // ----------------------------------------------

        var date =
            screening?.let {

                Instant.ofEpochMilli(it.startTime)
                    .atZone(zone)
                    .toLocalDate()

            } ?: selectedDate

        var time =
            screening?.let {

                Instant.ofEpochMilli(it.startTime)
                    .atZone(zone)
                    .toLocalTime()

            } ?: LocalTime.of(14, 0)


        // Dátum kiválasztó gomb
        val btnScreeningDate = Button(this).apply {

            isAllCaps = false

            text = date.format(dateFormat)
        }


        // Időpont kiválasztó gomb
        val btnTime = Button(this).apply {

            isAllCaps = false

            text = time.format(timeFormat)
        }


        // ----------------------------------------------
        // Takarítási idő
        // ----------------------------------------------

        val etCleaning = EditText(this).apply {

            inputType =
                InputType.TYPE_CLASS_NUMBER

            setSingleLine(true)

            setText(
                screening?.cleaningMinutes
                    ?.toString() ?: "20"
            )
        }


        // ----------------------------------------------
        // Jegyár
        // ----------------------------------------------

        val etPrice = EditText(this).apply {

            inputType =
                InputType.TYPE_CLASS_NUMBER

            setSingleLine(true)

            setText(
                screening?.ticketPrice
                    ?.toString() ?: "2500"
            )
        }


        // ----------------------------------------------
        // Automatikus időpontszámítás
        // ----------------------------------------------

        val tvCalculated = TextView(this).apply {

            textSize = 16f

            setTextColor(
                Color.parseColor("#347C5C")
            )

            setTypeface(null, Typeface.BOLD)

            setPadding(
                0,
                dp(16),
                0,
                dp(8)
            )
        }


        // Vetítés végének és takarításának számítása
        fun updateCalculatedTime() {

            val movie =
                movies.getOrNull(
                    spMovie.selectedItemPosition
                ) ?: return

            val cleaning =
                etCleaning.text.toString()
                    .toIntOrNull()

            if (
                cleaning == null ||
                cleaning !in 0..60
            ) {

                tvCalculated.text =
                    "Érvénytelen takarítási idő!"

                return
            }

            val start = date.atTime(time)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()

            val end =
                start + movie.duration * 60_000L

            val available =
                end + cleaning * 60_000L

            tvCalculated.text =

                "Játékidő: ${movie.duration} perc\n\n" +

                        "Vetítés vége: " +
                        formatTime(end) + "\n\n" +

                        "Terem felszabadul: " +
                        formatTime(available)
        }


        // Dátumválasztás eseménykezelése
        btnScreeningDate.setOnClickListener {

            showDatePicker(date) { newDate ->

                date = newDate

                btnScreeningDate.text =
                    date.format(dateFormat)

                updateCalculatedTime()
            }
        }


        // Időpontválasztás eseménykezelése
        btnTime.setOnClickListener {

            TimePickerDialog(

                this,

                { _, hour, minute ->

                    time = LocalTime.of(
                        hour,
                        minute
                    )

                    btnTime.text =
                        time.format(timeFormat)

                    updateCalculatedTime()
                },

                time.hour,

                time.minute,

                true

            ).show()
        }


        // Film kiválasztásakor újraszámoljuk az időt
        spMovie.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    updateCalculatedTime()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }


        // Takarítási idő változásának figyelése
        etCleaning.addTextChangedListener(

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

                    updateCalculatedTime()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )


        // ----------------------------------------------
        // Grafikus elemek elhelyezése
        // ----------------------------------------------

        form.addView(createLabel("Film *"))
        form.addView(spMovie)

        form.addView(createLabel("Moziterem *"))
        form.addView(spHall)

        form.addView(createLabel("Vetítés dátuma *"))
        form.addView(btnScreeningDate)

        form.addView(createLabel("Kezdési időpont *"))
        form.addView(btnTime)

        form.addView(
            createLabel("Takarítási idő (perc) *")
        )
        form.addView(etCleaning)

        form.addView(createLabel("Jegyár (Ft) *"))
        form.addView(etPrice)

        form.addView(tvCalculated)

        updateCalculatedTime()


        // Görgethető adatfelviteli ablak
        val scrollView = ScrollView(this).apply {

            addView(form)
        }


        // Adatfelviteli párbeszédablak
        val dialog = AlertDialog.Builder(this)

            .setTitle(

                if (screening == null) {
                    "Új vetítés hozzáadása"
                } else {
                    "Vetítés módosítása"
                }
            )

            .setView(scrollView)

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Mentés", null)

            .create()

        dialog.show()


        // ==================================================
        // VETITES MENTESE
        // ==================================================

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val cleaning =
                    etCleaning.text.toString()
                        .toIntOrNull()

                val price =
                    etPrice.text.toString()
                        .toIntOrNull()


                // Takarítási idő ellenőrzése
                if (
                    cleaning == null ||
                    cleaning !in 0..60
                ) {

                    etCleaning.error =
                        "0-60 perc adható meg!"

                    return@setOnClickListener
                }


                // Jegyár ellenőrzése
                if (price == null || price < 0) {

                    etPrice.error =
                        "Érvénytelen jegyár!"

                    return@setOnClickListener
                }


                // Kiválasztott film és terem
                val movie =
                    movies[spMovie.selectedItemPosition]

                val hall =
                    halls[spHall.selectedItemPosition]


                // Időbélyeg létrehozása
                val startTime = date.atTime(time)

                    .atZone(zone)

                    .toInstant()

                    .toEpochMilli()


                try {

                    if (screening == null) {

                        // Új vetítés mentése
                        dbHelper.addScreening(

                            movieId = movie.id,

                            hallId = hall.id,

                            startTime = startTime,

                            ticketPrice = price,

                            cleaningMinutes = cleaning
                        )

                        showMessage(
                            "Vetítés sikeresen létrehozva!"
                        )

                    } else {

                        // Vetítés módosítása
                        val success =
                            dbHelper.updateScreening(

                                screeningId = screening.id,

                                movieId = movie.id,

                                hallId = hall.id,

                                startTime = startTime,

                                ticketPrice = price,

                                cleaningMinutes = cleaning
                            )

                        if (!success) {

                            showMessage(
                                "A vetítés nem található!"
                            )

                            dialog.dismiss()

                            refreshScreenings()

                            return@setOnClickListener
                        }

                        showMessage(
                            "Vetítés sikeresen módosítva!"
                        )
                    }


                    // Sikeres mentés
                    selectedDate = date

                    dialog.dismiss()

                    refreshScreenings()


                } catch (e: IllegalArgumentException) {

                    showError(
                        e.message ?: "Érvénytelen adat!"
                    )

                } catch (e: IllegalStateException) {

                    // Például időpontütközés
                    showError(
                        e.message ?: "A vetítés nem menthető!"
                    )

                } catch (e: SQLiteException) {

                    showError(
                        "Adatbázis-hiba: ${e.message}"
                    )
                }
            }
    }


    // ==================================================
    // VETITES TORLESE
    // ==================================================

    private fun confirmDelete(
        screening: Screening
    ) {

        AlertDialog.Builder(this)

            .setTitle("Vetítés törlése")

            .setMessage(

                "Biztosan törlöd ezt a vetítést?\n\n" +

                        screening.movieTitle + "\n" +

                        screening.hallName + "\n" +

                        formatTime(screening.startTime)
            )

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Törlés") { _, _ ->

                try {

                    if (
                        dbHelper.deleteScreening(
                            screening.id
                        )
                    ) {

                        showMessage(
                            "Vetítés sikeresen törölve!"
                        )

                    } else {

                        showMessage(
                            "A vetítés nem található!"
                        )
                    }

                    refreshScreenings()

                } catch (e: IllegalStateException) {

                    showError(
                        e.message ?: "A vetítés nem törölhető!"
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

    // Dátum és időpont formázása
    private fun formatTime(
        timestamp: Long
    ): String {

        return Instant.ofEpochMilli(timestamp)

            .atZone(zone)

            .format(dateTimeFormat)
    }


    // Adatmező feliratának létrehozása
    private fun createLabel(
        label: String
    ): TextView {

        return TextView(this).apply {

            text = label

            textSize = 14f

            setTypeface(null, Typeface.BOLD)

            setPadding(0, dp(12), 0, dp(4))
        }
    }


    // Rövid üzenet megjelenítése
    private fun showMessage(
        message: String
    ) {

        Toast.makeText(

            this,

            message,

            Toast.LENGTH_LONG

        ).show()
    }


    // Hibaüzenet megjelenítése
    private fun showError(
        message: String
    ) {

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
