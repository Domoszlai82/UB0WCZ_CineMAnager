package hu.domoszlai.cinemamanager.activities

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import hu.domoszlai.cinemamanager.R
import hu.domoszlai.cinemamanager.database.DatabaseHelper
import hu.domoszlai.cinemamanager.models.Movie
import kotlin.math.roundToInt

class MoviesActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    private lateinit var etSearch: EditText
    private lateinit var tvMovieCount: TextView
    private lateinit var movieContainer: LinearLayout

    // Az alkalmazás színei
    private val gold = Color.parseColor("#E7B85B")
    private val gray = Color.parseColor("#B1B5BF")
    private val red = Color.parseColor("#E58383")

    // Választható műfajok
    private val genres = listOf(
        "Akció",
        "Animáció",
        "Dokumentumfilm",
        "Dráma",
        "Fantasy",
        "Horror",
        "Kaland",
        "Krimi",
        "Romantikus",
        "Sci-fi",
        "Thriller",
        "Történelmi",
        "Vígjáték",
        "Western",
        "Egyéb"
    )

    // Választható korhatárok
    private val ageRatings = listOf(0, 6, 12, 16, 18)


    // Activity létrehozása
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supportActionBar?.hide()
        setContentView(R.layout.activity_movies)

        window.statusBarColor =
            Color.parseColor("#11141B")

        window.navigationBarColor =
            Color.parseColor("#11141B")

        // Adatbázis-kezelő létrehozása
        dbHelper = DatabaseHelper(this)

        // Grafikus elemek hozzárendelése
        etSearch = findViewById(R.id.etSearch)

        tvMovieCount = findViewById(R.id.tvMovieCount)

        movieContainer = findViewById(R.id.movieContainer)

        // Vissza a főmenübe
        findViewById<Button>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        // Új film hozzáadása
        findViewById<Button>(R.id.btnAddMovie)
            .setOnClickListener {
                showMovieDialog()
            }

        // Automatikus keresés gépelés közben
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
                    refreshMovies()
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )

        // Filmek betöltése
        refreshMovies()
    }


    // =============================================
    // FILMEK LISTÁZÁSA ÉS KERESÉSE
    // =============================================

    private fun refreshMovies() {

        val searchText = etSearch.text.toString()

        val movies = dbHelper.getMovies(searchText)

        // Korábbi listaelemek törlése
        movieContainer.removeAllViews()

        // Találatok számának megjelenítése
        tvMovieCount.text =
            if (searchText.isBlank()) {
                "Filmek száma: ${movies.size}"
            } else {
                "Találatok száma: ${movies.size}"
            }

        // Üres adatbázis vagy nincs találat
        if (movies.isEmpty()) {

            val emptyMessage = TextView(this).apply {

                text = if (searchText.isBlank()) {
                    "Még nincs film az adatbázisban."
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

            movieContainer.addView(emptyMessage)
            return
        }

        // Filmkártyák létrehozása
        for (movie in movies) {
            addMovieCard(movie)
        }
    }


    // Egy film grafikus megjelenítése
    private fun addMovieCard(movie: Movie) {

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

        // Film címe
        val title = TextView(this).apply {
            text = movie.title
            setTextColor(gold)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        // Korhatár szövege
        val ageText = if (movie.ageRating == 0) {
            "Korhatár nélkül"
        } else {
            "${movie.ageRating}+"
        }

        // Műfaj, játékidő, korhatár
        val details = TextView(this).apply {

            text = "${movie.genre} • " +
                    "${movie.duration} perc • $ageText"

            setTextColor(Color.WHITE)
            textSize = 14f

            setPadding(0, dp(8), 0, dp(4))
        }

        // Főszereplő
        val actor = TextView(this).apply {

            text = if (movie.mainActor.isBlank()) {
                "Főszereplő: nincs megadva"
            } else {
                "Főszereplő: ${movie.mainActor}"
            }

            setTextColor(gray)
            textSize = 14f
        }

        // Módosítás és törlés gombok
        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, 0)
        }

        val btnEdit = createCardButton(
            "Módosítás",
            gold
        )

        val btnDelete = createCardButton(
            "Törlés",
            red
        )

        btnEdit.setOnClickListener {
            showMovieDialog(movie)
        }

        btnDelete.setOnClickListener {
            confirmDelete(movie)
        }

        buttonRow.addView(btnEdit)
        buttonRow.addView(btnDelete)

        // Elemek hozzáadása a filmkártyához
        card.addView(title)
        card.addView(details)
        card.addView(actor)
        card.addView(buttonRow)

        movieContainer.addView(card)
    }


    // Filmkártyán található gomb létrehozása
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
    // FILM FELVITELE ÉS MÓDOSÍTÁSA
    // =============================================

    private fun showMovieDialog(movie: Movie? = null) {

        val form = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(8)
            )
        }

        // Film címe
        val etTitle = EditText(this).apply {
            hint = "Film címe"
            setSingleLine(true)
            setText(movie?.title ?: "")
        }

        // Műfaj kiválasztása
        val availableGenres =
            if (movie != null && movie.genre !in genres) {
                genres + movie.genre
            } else {
                genres
            }

        val spGenre = Spinner(this)

        val genreAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            availableGenres
        )

        genreAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spGenre.adapter = genreAdapter

        if (movie != null) {
            spGenre.setSelection(
                availableGenres.indexOf(movie.genre)
            )
        }

        // Játékidő
        val etDuration = EditText(this).apply {

            hint = "Játékidő percben"
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)

            setText(movie?.duration?.toString() ?: "")
        }

        // Korhatár kiválasztása
        val spAge = Spinner(this)

        val ageLabels = listOf(
            "Korhatár nélkül",
            "6 év",
            "12 év",
            "16 év",
            "18 év"
        )

        val ageAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            ageLabels
        )

        ageAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spAge.adapter = ageAdapter

        spAge.setSelection(
            ageRatings.indexOf(movie?.ageRating ?: 0)
                .coerceAtLeast(0)
        )

        // Főszereplő
        val etActor = EditText(this).apply {
            hint = "Főszereplő neve"
            setSingleLine(true)
            setText(movie?.mainActor ?: "")
        }

        // Adatmezők elhelyezése
        form.addView(createLabel("Film címe *"))
        form.addView(etTitle)

        form.addView(createLabel("Műfaj *"))
        form.addView(spGenre)

        form.addView(createLabel("Játékidő (perc) *"))
        form.addView(etDuration)

        form.addView(createLabel("Korhatár *"))
        form.addView(spAge)

        form.addView(createLabel("Főszereplő"))
        form.addView(etActor)

        // Görgethető adatfelviteli ablak
        val scrollView = ScrollView(this).apply {
            addView(form)
        }

        val dialog = AlertDialog.Builder(this)

            .setTitle(
                if (movie == null) {
                    "Új film hozzáadása"
                } else {
                    "Film módosítása"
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

                val title =
                    etTitle.text.toString().trim()

                val duration =
                    etDuration.text.toString().toIntOrNull()

                // Kötelező mezők ellenőrzése
                if (title.isBlank()) {

                    etTitle.error =
                        "Add meg a film címét!"

                    return@setOnClickListener
                }

                if (duration == null || duration <= 0) {

                    etDuration.error =
                        "Adj meg pozitív játékidőt!"

                    return@setOnClickListener
                }

                // Filmobjektum összeállítása
                val newMovie = Movie(

                    id = movie?.id ?: 0L,

                    title = title,

                    genre = spGenre.selectedItem.toString(),

                    duration = duration,

                    ageRating =
                    ageRatings[spAge.selectedItemPosition],

                    mainActor =
                    etActor.text.toString().trim()
                )

                try {

                    // Új film vagy meglévő módosítása
                    if (movie == null) {

                        dbHelper.addMovie(newMovie)

                        showMessage("Film sikeresen mentve!")

                    } else {

                        val success =
                            dbHelper.updateMovie(newMovie)

                        if (!success) {
                            showMessage(
                                "A film nem található!"
                            )
                            dialog.dismiss()
                            refreshMovies()
                            return@setOnClickListener
                        }

                        showMessage("Film sikeresen módosítva!")
                    }

                    dialog.dismiss()

                    // Filmlista frissítése
                    refreshMovies()

                } catch (e: SQLiteException) {

                    showMessage("Adatbázis-hiba: ${e.message}")

                } catch (e: IllegalArgumentException) {

                    showMessage(
                        e.message ?: "Érvénytelen adat!"
                    )
                }
            }
    }


    // Adatmezők feliratának létrehozása
    private fun createLabel(label: String): TextView {

        return TextView(this).apply {

            text = label
            textSize = 14f
            setTypeface(null, Typeface.BOLD)

            setPadding(0, dp(12), 0, dp(4))
        }
    }


    // =============================================
    // FILM TÖRLÉSE
    // =============================================

    private fun confirmDelete(movie: Movie) {

        AlertDialog.Builder(this)

            .setTitle("Film törlése")

            .setMessage(
                "Biztosan törlöd a következő filmet?\n\n" +
                        movie.title
            )

            .setNegativeButton("Mégse", null)

            .setPositiveButton("Törlés") { _, _ ->

                try {

                    if (dbHelper.deleteMovie(movie.id)) {

                        showMessage("Film sikeresen törölve!")

                    } else {

                        showMessage("A film nem található!")
                    }

                    refreshMovies()

                } catch (e: SQLiteConstraintException) {

                    showMessage(
                        "A film nem törölhető, mert " +
                                "vetítés tartozik hozzá!"
                    )

                } catch (e: SQLiteException) {

                    showMessage("Adatbázis-hiba: ${e.message}")
                }
            }

            .show()
    }


    // Rövid üzenet megjelenítése
    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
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
