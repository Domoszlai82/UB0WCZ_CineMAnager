package hu.domoszlai.cinemamanager.activities

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import hu.domoszlai.cinemamanager.R
import hu.domoszlai.cinemamanager.database.DatabaseHelper
import hu.domoszlai.cinemamanager.models.Hall
import kotlin.math.roundToInt

class HallsActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    private lateinit var etSearch: EditText
    private lateinit var tvHallCount: TextView
    private lateinit var hallContainer: LinearLayout

    // Az alkalmazás színei
    private val gold = Color.parseColor("#E7B85B")
    private val gray = Color.parseColor("#B1B5BF")
    private val green = Color.parseColor("#347C5C")
    private val red = Color.parseColor("#E58383")


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supportActionBar?.hide()
        setContentView(R.layout.activity_halls)

        window.statusBarColor =
            Color.parseColor("#11141B")

        window.navigationBarColor =
            Color.parseColor("#11141B")

        // Adatbázis-kezelő létrehozása
        dbHelper = DatabaseHelper(this)

        // Grafikus elemek hozzárendelése
        etSearch = findViewById(R.id.etHallSearch)
        tvHallCount = findViewById(R.id.tvHallCount)
        hallContainer = findViewById(R.id.hallContainer)

        // Vissza a főmenübe
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        // Új terem hozzáadása
        findViewById<Button>(R.id.btnAddHall)
            .setOnClickListener {
                showHallDialog()
            }

        // Keresés gépelés közben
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
                    refreshHalls()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )

        // Termek betöltése
        refreshHalls()
    }


    // =============================================
    // MOZITERMEK LISTÁZÁSA ÉS KERESÉSE
    // =============================================

    private fun refreshHalls() {

        val search = etSearch.text.toString()

        val halls = dbHelper.getHalls(search)

        hallContainer.removeAllViews()

        // Férőhelyek összesítése
        val totalCapacity = halls.sumOf {
            it.capacity
        }

        tvHallCount.text =
            "${halls.size} moziterem • " +
                    "$totalCapacity férőhely"

        // Üres lista kezelése
        if (halls.isEmpty()) {

            val emptyMessage = TextView(this).apply {

                text = if (search.isBlank()) {
                    "Még nincs moziterem az adatbázisban."
                } else {
                    "Nincs megfelelő találat."
                }

                setTextColor(gray)
                textSize = 16f

                setPadding(
                    dp(12),
                    dp(20),
                    dp(12),
                    dp(20)
                )
            }

            hallContainer.addView(emptyMessage)
            return
        }

        // Teremkártyák létrehozása
        for (hall in halls) {
            addHallCard(hall)
        }
    }


    // Egy moziterem grafikus megjelenítése
    private fun addHallCard(hall: Hall) {

        val card = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setBackgroundResource(R.drawable.menu_button)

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

        // Terem neve
        val title = TextView(this).apply {

            text = hall.name
            setTextColor(gold)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        // Terem mérete és férőhelyek száma
        val details = TextView(this).apply {

            text = "${hall.rowCount} sor × " +
                    "${hall.seatsPerRow} ülőhely = " +
                    "${hall.capacity} férőhely"

            setTextColor(Color.WHITE)
            textSize = 14f

            setPadding(
                0,
                dp(8),
                0,
                dp(12)
            )
        }

        card.addView(title)
        card.addView(details)

        // Grafikus ülőhely-elrendezés
        card.addView(createSeatLayout(hall))

        // Módosítás és törlés gombok
        val buttonRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL

            setPadding(0, dp(12), 0, 0)
        }

        val btnEdit =
            createCardButton("Módosítás", gold)

        val btnDelete =
            createCardButton("Törlés", red)

        btnEdit.setOnClickListener {
            showHallDialog(hall)
        }

        btnDelete.setOnClickListener {
            confirmDelete(hall)
        }

        buttonRow.addView(btnEdit)
        buttonRow.addView(btnDelete)

        card.addView(buttonRow)

        hallContainer.addView(card)
    }


    // =============================================
    // GRAFIKUS ÜLŐHELY-ELRENDEZÉS
    // =============================================

    private fun createSeatLayout(
        hall: Hall
    ): LinearLayout {

        val layout = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(0, dp(8), 0, dp(8))
        }

        // Mozivászon
        val screen = View(this).apply {

            setBackgroundColor(gold)

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(4)
            ).apply {

                setMargins(
                    dp(24),
                    0,
                    dp(24),
                    dp(4)
                )
            }
        }

        layout.addView(screen)

        // Vászon felirat
        val screenLabel = TextView(this).apply {

            text = "VÁSZON"
            textSize = 11f
            setTextColor(gray)
            gravity = Gravity.CENTER

            setPadding(0, 0, 0, dp(8))
        }

        layout.addView(screenLabel)


        // Ülőhelyek számozása
        val headerRow = LinearLayout(this).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        headerRow.addView(createRowLabel(""))

        for (seat in 1..hall.seatsPerRow) {

            val seatLabel = TextView(this).apply {

                text = seat.toString()
                textSize = 10f
                setTextColor(gray)
                gravity = Gravity.CENTER

                layoutParams =
                    LinearLayout.LayoutParams(
                        0,
                        dp(22),
                        1f
                    ).apply {
                        setMargins(dp(2), 0, dp(2), 0)
                    }
            }

            headerRow.addView(seatLabel)
        }

        layout.addView(headerRow)


        // Ülőhelyek soronkénti létrehozása
        for (row in 1..hall.rowCount) {

            val seatRow = LinearLayout(this).apply {

                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            // Sorok betűjelének előállítása: A, B, C...
            val rowLetter =
                ('A' + (row - 1)).toString()

            seatRow.addView(
                createRowLabel(rowLetter)
            )

            for (seat in 1..hall.seatsPerRow) {

                // Lekerekített zöld ülőhely
                val seatBackground =
                    GradientDrawable().apply {

                        setColor(green)

                        cornerRadius =
                            dp(4).toFloat()

                        setStroke(
                            dp(1),
                            Color.parseColor("#519B79")
                        )
                    }

                val seatView = View(this).apply {

                    background = seatBackground

                    contentDescription =
                        "$rowLetter$seat ülőhely"

                    layoutParams =
                        LinearLayout.LayoutParams(
                            0,
                            dp(22),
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

                seatRow.addView(seatView)
            }

            layout.addView(seatRow)
        }

        return layout
    }


    // Sorok betűjelének megjelenítése
    private fun createRowLabel(
        label: String
    ): TextView {

        return TextView(this).apply {

            text = label
            textSize = 11f
            setTextColor(gray)
            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                dp(24),
                dp(24)
            )
        }
    }


    // Teremkártyák gombjainak létrehozása
    private fun createCardButton(
        label: String,
        color: Int
    ): AppCompatButton {

        return AppCompatButton(this).apply {

            text = label
            isAllCaps = false
            textSize = 14f

            setTextColor(color)
            setBackgroundResource(R.drawable.menu_button)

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


    // =============================================
    // TEREM FELVITELE ÉS MÓDOSÍTÁSA
    // =============================================

    private fun showHallDialog(hall: Hall? = null) {

        val form = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(12)
            )
        }

        // Terem neve
        val etName = EditText(this).apply {

            hint = "Moziterem neve"

            setSingleLine(true)

            setText(hall?.name ?: "")
        }

        // Sorok száma
        val etRows = EditText(this).apply {

            hint = "1 - 10"

            inputType = InputType.TYPE_CLASS_NUMBER

            setSingleLine(true)

            setText(
                hall?.rowCount?.toString() ?: "6"
            )
        }

        // Ülőhelyek száma soronként
        val etSeats = EditText(this).apply {

            hint = "1 - 12"

            inputType = InputType.TYPE_CLASS_NUMBER

            setSingleLine(true)

            setText(
                hall?.seatsPerRow?.toString() ?: "8"
            )
        }

        // Számított férőhelyek megjelenítése
        val tvCapacity = TextView(this).apply {

            textSize = 18f

            setTextColor(
                Color.parseColor("#347C5C")
            )

            setTypeface(null, Typeface.BOLD)

            setPadding(0, dp(16), 0, dp(8))
        }

        // Férőhelyek automatikus kiszámítása
        fun updateCapacity() {

            val rows =
                etRows.text.toString().toIntOrNull()

            val seats =
                etSeats.text.toString().toIntOrNull()

            tvCapacity.text =
                if (
                    rows != null &&
                    seats != null &&
                    rows in 1..10 &&
                    seats in 1..12
                ) {
                    "Összes férőhely: ${rows * seats} fő"
                } else {
                    "Érvénytelen teremméret!"
                }
        }


        // Figyeljük a teremméret változását
        val sizeWatcher = object : TextWatcher {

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
                updateCapacity()
            }

            override fun afterTextChanged(
                s: Editable?
            ) {
            }
        }

        etRows.addTextChangedListener(sizeWatcher)

        etSeats.addTextChangedListener(sizeWatcher)

        updateCapacity()


        // Adatmezők elhelyezése
        form.addView(createLabel("Terem neve *"))
        form.addView(etName)

        form.addView(createLabel("Sorok száma *"))
        form.addView(etRows)

        form.addView(
            createLabel("Ülőhelyek száma soronként *")
        )
        form.addView(etSeats)

        form.addView(tvCapacity)


        // Görgethető adatfelviteli ablak
        val scrollView = ScrollView(this).apply {

            addView(form)
        }

        val dialog = AlertDialog.Builder(this)

            .setTitle(
                if (hall == null) {
                    "Új moziterem hozzáadása"
                } else {
                    "Moziterem módosítása"
                }
            )

            .setView(scrollView)

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Mentés", null)

            .create()

        dialog.show()


        // Mentés gomb eseménykezelése
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val name =
                    etName.text.toString().trim()

                val rows =
                    etRows.text.toString().toIntOrNull()

                val seats =
                    etSeats.text.toString().toIntOrNull()


                // Megadott adatok ellenőrzése
                if (name.isBlank()) {

                    etName.error =
                        "Add meg a terem nevét!"

                    return@setOnClickListener
                }

                if (rows == null || rows !in 1..10) {

                    etRows.error =
                        "A sorok száma 1-10 lehet!"

                    return@setOnClickListener
                }

                if (seats == null || seats !in 1..12) {

                    etSeats.error =
                        "Az ülőhelyek száma 1-12 lehet!"

                    return@setOnClickListener
                }


                // Teremobjektum összeállítása
                val newHall = Hall(

                    id = hall?.id ?: 0L,

                    name = name,

                    rowCount = rows,

                    seatsPerRow = seats
                )

                try {

                    if (hall == null) {

                        dbHelper.addHall(newHall)

                        showMessage(
                            "Moziterem sikeresen létrehozva!"
                        )

                    } else {

                        val success =
                            dbHelper.updateHall(newHall)

                        if (!success) {

                            showMessage(
                                "A terem nem található!"
                            )

                            dialog.dismiss()
                            refreshHalls()

                            return@setOnClickListener
                        }

                        showMessage(
                            "Moziterem sikeresen módosítva!"
                        )
                    }

                    dialog.dismiss()

                    refreshHalls()

                } catch (e: SQLiteConstraintException) {

                    showMessage(
                        "A terem nem menthető! " +
                                "Lehet, hogy a neve már létezik."
                    )

                } catch (e: SQLiteException) {

                    showMessage(
                        "Adatbázis-hiba: ${e.message}"
                    )

                } catch (e: IllegalStateException) {

                    showMessage(
                        e.message ?: "A terem nem módosítható!"
                    )

                } catch (e: IllegalArgumentException) {

                    showMessage(
                        e.message ?: "Érvénytelen adat!"
                    )
                }
            }
    }


    // Adatmezők feliratainak létrehozása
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


    // =============================================
    // MOZITEREM TÖRLÉSE
    // =============================================

    private fun confirmDelete(hall: Hall) {

        AlertDialog.Builder(this)

            .setTitle("Moziterem törlése")

            .setMessage(
                "Biztosan törlöd a következő termet?\n\n" +
                        "${hall.name}\n\n" +
                        "A teremhez tartozó " +
                        "${hall.capacity} ülőhely is törlődik."
            )

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Törlés") { _, _ ->

                try {

                    if (dbHelper.deleteHall(hall.id)) {

                        showMessage(
                            "Moziterem sikeresen törölve!"
                        )

                    } else {

                        showMessage(
                            "A terem nem található!"
                        )
                    }

                    refreshHalls()

                } catch (e: SQLiteConstraintException) {

                    showMessage(
                        "A terem nem törölhető, mert " +
                                "vetítés tartozik hozzá!"
                    )

                } catch (e: SQLiteException) {

                    showMessage(
                        "Adatbázis-hiba: ${e.message}"
                    )
                }
            }

            .show()
    }


    // Rövid üzenet megjelenítése
    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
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
