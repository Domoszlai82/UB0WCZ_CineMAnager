
package hu.domoszlai.cinemamanager.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.sqlite.SQLiteConstraintException

import hu.domoszlai.cinemamanager.models.Movie
import hu.domoszlai.cinemamanager.models.Hall
import hu.domoszlai.cinemamanager.models.Screening

import java.time.LocalDate
import java.time.ZoneId
import java.text.Collator
import java.util.Locale

import hu.domoszlai.cinemamanager.models.Seat
import hu.domoszlai.cinemamanager.models.BookingResult

import hu.domoszlai.cinemamanager.models.Reservation


class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "cinema.db", null, 1) {


    // ==================================================
    // 1. ADATBAZIS KONFIGURALASA
    // ==================================================

    override fun onConfigure(db: SQLiteDatabase) {

        super.onConfigure(db)

        // Idegen kulcsok ellenőrzésének bekapcsolása
        db.setForeignKeyConstraintsEnabled(true)
    }


    // ==================================================
    // 2. ADATTABLAK LETREHOZASA
    // ==================================================

    override fun onCreate(db: SQLiteDatabase) {


        // ----------------------------------------------
        // FILMEK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE movies (

                id INTEGER PRIMARY KEY AUTOINCREMENT,

                title TEXT NOT NULL
                    CHECK(length(trim(title)) > 0),

                genre TEXT NOT NULL
                    CHECK(length(trim(genre)) > 0),

                duration INTEGER NOT NULL
                    CHECK(duration > 0),

                age_rating INTEGER NOT NULL
                    CHECK(age_rating IN (0, 6, 12, 16, 18)),

                main_actor TEXT

            )
            """.trimIndent()
        )


        // ----------------------------------------------
        // MOZITERMEK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE halls (

                id INTEGER PRIMARY KEY AUTOINCREMENT,

                name TEXT NOT NULL UNIQUE
                    CHECK(length(trim(name)) > 0),

                row_count INTEGER NOT NULL
                    CHECK(row_count > 0),

                seats_per_row INTEGER NOT NULL
                    CHECK(seats_per_row > 0)

            )
            """.trimIndent()
        )


        // ----------------------------------------------
        // ULOHELYEK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE seats (

                id INTEGER PRIMARY KEY AUTOINCREMENT,

                hall_id INTEGER NOT NULL,

                row_number INTEGER NOT NULL
                    CHECK(row_number > 0),

                seat_number INTEGER NOT NULL
                    CHECK(seat_number > 0),

                FOREIGN KEY(hall_id)
                    REFERENCES halls(id)
                    ON DELETE CASCADE,

                UNIQUE(hall_id, row_number, seat_number),

                UNIQUE(id, hall_id)

            )
            """.trimIndent()
        )


        // ----------------------------------------------
        // VETITESEK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE screenings (

                id INTEGER PRIMARY KEY AUTOINCREMENT,

                movie_id INTEGER NOT NULL,

                hall_id INTEGER NOT NULL,

                start_time INTEGER NOT NULL,

                end_time INTEGER NOT NULL,

                cleaning_minutes INTEGER NOT NULL
                    DEFAULT 20
                    CHECK(cleaning_minutes BETWEEN 0 AND 60),

                ticket_price INTEGER NOT NULL
                    CHECK(ticket_price >= 0),

                CHECK(end_time > start_time),

                FOREIGN KEY(movie_id)
                    REFERENCES movies(id)
                    ON DELETE RESTRICT,

                FOREIGN KEY(hall_id)
                    REFERENCES halls(id)
                    ON DELETE RESTRICT,

                UNIQUE(id, hall_id)

            )
            """.trimIndent()
        )


        // ----------------------------------------------
        // FOGLALASOK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE reservations (

                id INTEGER PRIMARY KEY AUTOINCREMENT,

                screening_id INTEGER NOT NULL,

                customer_name TEXT NOT NULL
                    CHECK(length(trim(customer_name)) > 0),

                created_at INTEGER NOT NULL,

                FOREIGN KEY(screening_id)
                    REFERENCES screenings(id)
                    ON DELETE RESTRICT,

                UNIQUE(id, screening_id)

            )
            """.trimIndent()
        )


        // ----------------------------------------------
        // LEFOGLALT ULOHELYEK TABLA
        // ----------------------------------------------

        db.execSQL(
            """
            CREATE TABLE reservation_seats (

                reservation_id INTEGER NOT NULL,

                screening_id INTEGER NOT NULL,

                seat_id INTEGER NOT NULL,

                hall_id INTEGER NOT NULL,

                PRIMARY KEY(reservation_id, seat_id),

                UNIQUE(screening_id, seat_id),

                FOREIGN KEY(reservation_id, screening_id)
                    REFERENCES reservations(id, screening_id)
                    ON DELETE CASCADE,

                FOREIGN KEY(screening_id, hall_id)
                    REFERENCES screenings(id, hall_id)
                    ON DELETE RESTRICT,

                FOREIGN KEY(seat_id, hall_id)
                    REFERENCES seats(id, hall_id)
                    ON DELETE RESTRICT

            )
            """.trimIndent()
        )


        // ==================================================
        // 3. INDEXEK LETREHOZASA
        // ==================================================

        // Filmcím szerinti keresés
        db.execSQL(
            """
            CREATE INDEX idx_movies_title
            ON movies(title)
            """.trimIndent()
        )

        // Teremhez tartozó ülőhelyek
        db.execSQL(
            """
            CREATE INDEX idx_seats_hall
            ON seats(hall_id)
            """.trimIndent()
        )

        // Vetítések dátum szerinti keresése
        db.execSQL(
            """
            CREATE INDEX idx_screenings_start
            ON screenings(start_time)
            """.trimIndent()
        )

        // Termenkénti időpontütközések ellenőrzése
        db.execSQL(
            """
            CREATE INDEX idx_screenings_hall_start
            ON screenings(hall_id, start_time)
            """.trimIndent()
        )

        // Filmhez tartozó vetítések
        db.execSQL(
            """
            CREATE INDEX idx_screenings_movie
            ON screenings(movie_id)
            """.trimIndent()
        )

        // Vetítéshez tartozó foglalások
        db.execSQL(
            """
            CREATE INDEX idx_reservations_screening
            ON reservations(screening_id)
            """.trimIndent()
        )


        // ==================================================
        // 4. ALAPERTELMEZETT MOZITERMEK
        // ==================================================

        // Nagyterem: 48 férőhely
        createHall(
            db,
            "1. terem - Nagyterem",
            6,
            8
        )

        // Kisterem: 30 férőhely
        createHall(
            db,
            "2. terem - Kisterem",
            5,
            6
        )

        // VIP terem: 24 férőhely
        createHall(
            db,
            "3. terem - VIP",
            4,
            6
        )
    }


    // ==================================================
    // 5. FILMADATBAZIS - CRUD MUVELETEK
    // ==================================================


    // Filmadatok ellenőrzése és előkészítése
    private fun movieValues(movie: Movie): ContentValues {

        require(movie.title.isNotBlank()) {
            "A film címe nem lehet üres!"
        }

        require(movie.genre.isNotBlank()) {
            "A műfaj nem lehet üres!"
        }

        require(movie.duration > 0) {
            "A játékidőnek pozitívnak kell lennie!"
        }

        require(movie.ageRating in listOf(0, 6, 12, 16, 18)) {
            "Érvénytelen korhatár!"
        }

        return ContentValues().apply {

            put("title", movie.title.trim())

            put("genre", movie.genre.trim())

            put("duration", movie.duration)

            put("age_rating", movie.ageRating)

            if (movie.mainActor.isBlank()) {

                putNull("main_actor")

            } else {

                put("main_actor", movie.mainActor.trim())
            }
        }
    }


    // ----------------------------------------------
    // CREATE - Új film hozzáadása
    // ----------------------------------------------

    fun addMovie(movie: Movie): Long {

        val db = writableDatabase

        return db.insertOrThrow(
            "movies",
            null,
            movieValues(movie)
        )
    }


    // ----------------------------------------------
    // READ - Filmek lekérdezése és keresése
    // ----------------------------------------------

    fun getMovies(
        searchText: String = ""
    ): List<Movie> {

        val movieList = mutableListOf<Movie>()

        val db = readableDatabase

        val sql = """
            SELECT id,
                   title,
                   genre,
                   duration,
                   age_rating,
                   main_actor
            FROM movies
        """.trimIndent()

        db.rawQuery(sql, null).use { cursor ->

            while (cursor.moveToNext()) {

                val movie = Movie(

                    id = cursor.getLong(0),

                    title = cursor.getString(1),

                    genre = cursor.getString(2),

                    duration = cursor.getInt(3),

                    ageRating = cursor.getInt(4),

                    mainActor = cursor.getString(5) ?: ""
                )

                movieList.add(movie)
            }
        }

        val search = searchText.trim()

        // Magyar ábécé szerinti rendezés
        val collator = Collator.getInstance(
            Locale("hu", "HU")
        )

        // Keresés cím, műfaj és főszereplő alapján
        return movieList.filter { movie ->

            movie.title.contains(
                search,
                ignoreCase = true
            ) ||

                    movie.genre.contains(
                        search,
                        ignoreCase = true
                    ) ||

                    movie.mainActor.contains(
                        search,
                        ignoreCase = true
                    )

        }.sortedWith(
            Comparator<Movie> { first, second ->

                collator.compare(
                    first.title,
                    second.title
                )
            }
        )
    }


    // ----------------------------------------------
    // Filmhez tartozó vetítések ellenőrzése
    // ----------------------------------------------

    private fun movieHasScreenings(
        db: SQLiteDatabase,
        movieId: Long
    ): Boolean {

        val sql = """
            SELECT id
            FROM screenings
            WHERE movie_id = ?
            LIMIT 1
        """.trimIndent()

        return db.rawQuery(
            sql,
            arrayOf(movieId.toString())
        ).use { cursor ->

            cursor.moveToFirst()
        }
    }


    // ----------------------------------------------
    // UPDATE - Film adatainak módosítása
    // ----------------------------------------------

    fun updateMovie(movie: Movie): Boolean {

        require(movie.id > 0) {
            "Érvénytelen filmazonosító!"
        }

        val values = movieValues(movie)

        val db = writableDatabase

        db.beginTransaction()

        try {

            // Eredeti játékidő lekérdezése
            val oldDuration = db.rawQuery(

                "SELECT duration FROM movies WHERE id = ?",

                arrayOf(movie.id.toString())

            ).use { cursor ->

                if (cursor.moveToFirst()) {

                    cursor.getInt(0)

                } else {

                    null
                }

            } ?: return false


            // Ha a filmhez már tartozik vetítés,
            // a játékidő nem módosítható.
            if (oldDuration != movie.duration) {

                require(
                    !movieHasScreenings(db, movie.id)
                ) {

                    "A filmhez vetítés tartozik, ezért " +
                            "a játékideje nem módosítható!"
                }
            }


            // Film adatainak módosítása
            val updatedRows = db.update(

                "movies",

                values,

                "id = ?",

                arrayOf(movie.id.toString())
            )

            if (updatedRows != 1) {

                return false
            }

            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    // ----------------------------------------------
    // DELETE - Film törlése
    // ----------------------------------------------

    fun deleteMovie(movieId: Long): Boolean {

        val db = writableDatabase

        db.beginTransaction()

        try {

            // Vetítéssel rendelkező film védelme
            if (movieHasScreenings(db, movieId)) {

                throw SQLiteConstraintException(
                    "A filmhez vetítés tartozik!"
                )
            }

            val deletedRows = db.delete(

                "movies",

                "id = ?",

                arrayOf(movieId.toString())
            )

            if (deletedRows != 1) {

                return false
            }

            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    // ==================================================
    // 6. MOZITERMEK - CRUD MUVELETEK
    // ==================================================


    // Teremadatok ellenőrzése
    private fun hallValues(hall: Hall): ContentValues {

        require(hall.name.isNotBlank()) {
            "A terem neve nem lehet üres!"
        }

        require(hall.rowCount in 1..10) {
            "A sorok száma 1 és 10 között lehet!"
        }

        require(hall.seatsPerRow in 1..12) {
            "Soronként 1-12 ülőhely adható meg!"
        }

        return ContentValues().apply {

            put("name", hall.name.trim())

            put("row_count", hall.rowCount)

            put("seats_per_row", hall.seatsPerRow)
        }
    }


    // ----------------------------------------------
    // Ülőhelyek automatikus létrehozása
    // ----------------------------------------------

    private fun createSeats(
        db: SQLiteDatabase,
        hallId: Long,
        rows: Int,
        seatsPerRow: Int
    ) {

        for (row in 1..rows) {

            for (seat in 1..seatsPerRow) {

                val values = ContentValues().apply {

                    put("hall_id", hallId)

                    put("row_number", row)

                    put("seat_number", seat)
                }

                db.insertOrThrow(
                    "seats",
                    null,
                    values
                )
            }
        }
    }


    // ----------------------------------------------
    // Moziterem és ülőhelyeinek létrehozása
    // ----------------------------------------------

    private fun createHall(
        db: SQLiteDatabase,
        name: String,
        rows: Int,
        seatsPerRow: Int
    ): Long {

        val hall = Hall(

            name = name,

            rowCount = rows,

            seatsPerRow = seatsPerRow
        )

        val hallId = db.insertOrThrow(

            "halls",

            null,

            hallValues(hall)
        )

        // Ülőhelyek automatikus generálása
        createSeats(

            db,

            hallId,

            rows,

            seatsPerRow
        )

        return hallId
    }


    // ----------------------------------------------
    // CREATE - Új moziterem hozzáadása
    // ----------------------------------------------

    fun addHall(hall: Hall): Long {

        val db = writableDatabase

        db.beginTransaction()

        try {

            val hallId = createHall(

                db,

                hall.name,

                hall.rowCount,

                hall.seatsPerRow
            )

            db.setTransactionSuccessful()

            return hallId

        } finally {

            db.endTransaction()
        }
    }


    // ----------------------------------------------
    // READ - Mozitermek lekérdezése és keresése
    // ----------------------------------------------

    fun getHalls(
        searchText: String = ""
    ): List<Hall> {

        val hallList = mutableListOf<Hall>()

        val db = readableDatabase

        val sql = """
            SELECT id,
                   name,
                   row_count,
                   seats_per_row
            FROM halls
            ORDER BY id
        """.trimIndent()

        db.rawQuery(sql, null).use { cursor ->

            while (cursor.moveToNext()) {

                val hall = Hall(

                    id = cursor.getLong(0),

                    name = cursor.getString(1),

                    rowCount = cursor.getInt(2),

                    seatsPerRow = cursor.getInt(3)
                )

                hallList.add(hall)
            }
        }

        // Keresés teremnév alapján
        return hallList.filter { hall ->

            hall.name.contains(

                searchText.trim(),

                ignoreCase = true
            )
        }
    }


    // ----------------------------------------------
    // Teremhez tartozó vetítések ellenőrzése
    // ----------------------------------------------

    private fun hallHasScreenings(
        db: SQLiteDatabase,
        hallId: Long
    ): Boolean {

        val sql = """
            SELECT id
            FROM screenings
            WHERE hall_id = ?
            LIMIT 1
        """.trimIndent()

        return db.rawQuery(

            sql,

            arrayOf(hallId.toString())

        ).use { cursor ->

            cursor.moveToFirst()
        }
    }


    // ----------------------------------------------
    // UPDATE - Moziterem módosítása
    // ----------------------------------------------

    fun updateHall(hall: Hall): Boolean {

        require(hall.id > 0) {
            "Érvénytelen teremazonosító!"
        }

        val values = hallValues(hall)

        val db = writableDatabase

        db.beginTransaction()

        try {

            // Eredeti teremméret lekérdezése
            val oldSize = db.rawQuery(

                """
                SELECT row_count, seats_per_row
                FROM halls
                WHERE id = ?
                """.trimIndent(),

                arrayOf(hall.id.toString())

            ).use { cursor ->

                if (cursor.moveToFirst()) {

                    Pair(

                        cursor.getInt(0),

                        cursor.getInt(1)
                    )

                } else {

                    null
                }

            } ?: return false


            // Megváltozott-e a terem mérete?
            val sizeChanged =

                oldSize.first != hall.rowCount ||

                        oldSize.second != hall.seatsPerRow


            // Vetítéssel rendelkező terem védelme
            if (sizeChanged) {

                check(
                    !hallHasScreenings(db, hall.id)
                ) {

                    "A teremhez vetítés tartozik, " +
                            "ezért a mérete nem módosítható!"
                }
            }


            // Terem adatainak módosítása
            val updatedRows = db.update(

                "halls",

                values,

                "id = ?",

                arrayOf(hall.id.toString())
            )

            if (updatedRows != 1) {

                return false
            }


            // Ülőhelyek újragenerálása
            if (sizeChanged) {

                db.delete(

                    "seats",

                    "hall_id = ?",

                    arrayOf(hall.id.toString())
                )

                createSeats(

                    db,

                    hall.id,

                    hall.rowCount,

                    hall.seatsPerRow
                )
            }

            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    // ----------------------------------------------
    // DELETE - Moziterem törlése
    // ----------------------------------------------

    fun deleteHall(hallId: Long): Boolean {

        val db = writableDatabase

        db.beginTransaction()

        try {

            // Vetítéssel rendelkező terem védelme
            if (hallHasScreenings(db, hallId)) {

                throw SQLiteConstraintException(
                    "A teremhez vetítés tartozik!"
                )
            }

            // Az ON DELETE CASCADE az ülőhelyeket
            // automatikusan törli.
            val deletedRows = db.delete(

                "halls",

                "id = ?",

                arrayOf(hallId.toString())
            )

            if (deletedRows != 1) {

                return false
            }

            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    // ==================================================
    // 7. MOZIMUSOR - CRUD MUVELETEK
    // ==================================================


    // ----------------------------------------------
    // Film játékidejének lekérdezése
    // ----------------------------------------------

    private fun getMovieDuration(
        db: SQLiteDatabase,
        movieId: Long
    ): Int {

        return db.rawQuery(

            "SELECT duration FROM movies WHERE id = ?",

            arrayOf(movieId.toString())

        ).use { cursor ->

            require(cursor.moveToFirst()) {
                "A kiválasztott film nem található!"
            }

            cursor.getInt(0)
        }
    }


    // ----------------------------------------------
    // Terem létezésének ellenőrzése
    // ----------------------------------------------

    private fun hallExists(
        db: SQLiteDatabase,
        hallId: Long
    ): Boolean {

        return db.rawQuery(

            "SELECT id FROM halls WHERE id = ?",

            arrayOf(hallId.toString())

        ).use { cursor ->

            cursor.moveToFirst()
        }
    }


    // ----------------------------------------------
    // Vetítések időpontütközésének ellenőrzése
    // ----------------------------------------------

    private fun hasScreeningConflict(
        db: SQLiteDatabase,
        hallId: Long,
        startTime: Long,
        availableFrom: Long,
        excludedId: Long = 0
    ): Boolean {

        val sql = """
            SELECT id
            FROM screenings
            WHERE hall_id = ?
              AND id != ?
              AND start_time < ?
              AND (
                  end_time + cleaning_minutes * 60000
              ) > CAST(? AS INTEGER)
            LIMIT 1
        """.trimIndent()

        return db.rawQuery(

            sql,

            arrayOf(

                hallId.toString(),

                excludedId.toString(),

                availableFrom.toString(),

                startTime.toString()
            )

        ).use { cursor ->

            cursor.moveToFirst()
        }
    }


    // ----------------------------------------------
    // Vetítés módosíthatóságának ellenőrzése
    // ----------------------------------------------

    private fun checkScreeningEditable(
        db: SQLiteDatabase,
        screeningId: Long
    ): Boolean {

        val sql = """
            SELECT start_time,

                   EXISTS(
                       SELECT 1
                       FROM reservations
                       WHERE screening_id = screenings.id
                   )

            FROM screenings
            WHERE id = ?
        """.trimIndent()

        return db.rawQuery(

            sql,

            arrayOf(screeningId.toString())

        ).use { cursor ->

            if (!cursor.moveToFirst()) {

                false

            } else {

                // Elkezdődött vetítés védelme
                check(
                    cursor.getLong(0) >
                            System.currentTimeMillis()
                ) {
                    "A vetítés már elkezdődött!"
                }

                // Lefoglalt vetítés védelme
                check(cursor.getInt(1) == 0) {
                    "A vetítéshez foglalás tartozik!"
                }

                true
            }
        }
    }


    // ----------------------------------------------
    // Vetítés mentése vagy módosítása
    // ----------------------------------------------

    private fun saveScreening(
        screeningId: Long,
        movieId: Long,
        hallId: Long,
        startTime: Long,
        ticketPrice: Int,
        cleaningMinutes: Int
    ): Long {

        val now = System.currentTimeMillis()

        val zone = ZoneId.systemDefault()

        // A 14 napos időszak felső határa
        val limit = LocalDate.now(zone)

            .plusDays(14)

            .atStartOfDay(zone)

            .toInstant()

            .toEpochMilli()


        // ------------------------------------------
        // Megadott adatok ellenőrzése
        // ------------------------------------------

        require(startTime >= now) {

            "Múltbeli időpontra nem hozható létre vetítés!"
        }

        require(startTime < limit) {

            "Csak 14 napra előre tervezhető vetítés!"
        }

        require(ticketPrice >= 0) {

            "A jegyár nem lehet negatív!"
        }

        require(cleaningMinutes in 0..60) {

            "A takarítási idő 0-60 perc lehet!"
        }


        val db = writableDatabase

        db.beginTransaction()

        try {

            // Meglévő vetítés módosíthatósága
            if (screeningId != 0L) {

                if (
                    !checkScreeningEditable(
                        db,
                        screeningId
                    )
                ) {

                    return 0L
                }
            }


            // Film játékidejének lekérdezése
            val duration = getMovieDuration(

                db,

                movieId
            )

            require(duration > 0) {
                "Érvénytelen játékidő!"
            }


            // Terem ellenőrzése
            require(hallExists(db, hallId)) {

                "A kiválasztott terem nem található!"
            }


            // --------------------------------------
            // Időpontok automatikus kiszámítása
            // --------------------------------------

            // Film befejezésének időpontja
            val endTime =

                startTime + duration * 60_000L


            // Terem felszabadulásának időpontja
            val availableFrom =

                endTime + cleaningMinutes * 60_000L


            // --------------------------------------
            // Időpontütközés vizsgálata
            // --------------------------------------

            check(

                !hasScreeningConflict(

                    db,

                    hallId,

                    startTime,

                    availableFrom,

                    screeningId
                )

            ) {

                "Ebben a teremben a megadott időpont " +
                        "ütközik egy másik vetítéssel " +
                        "vagy annak takarítási idejével!"
            }


            // --------------------------------------
            // Adatok előkészítése
            // --------------------------------------

            val values = ContentValues().apply {

                put("movie_id", movieId)

                put("hall_id", hallId)

                put("start_time", startTime)

                put("end_time", endTime)

                put("cleaning_minutes", cleaningMinutes)

                put("ticket_price", ticketPrice)
            }


            val result: Long


            // --------------------------------------
            // Új vagy meglévő vetítés mentése
            // --------------------------------------

            if (screeningId == 0L) {

                // Új vetítés
                result = db.insertOrThrow(

                    "screenings",

                    null,

                    values
                )

            } else {

                // Meglévő vetítés módosítása
                val updatedRows = db.update(

                    "screenings",

                    values,

                    "id = ?",

                    arrayOf(screeningId.toString())
                )

                if (updatedRows != 1) {

                    return 0L
                }

                result = screeningId
            }

            db.setTransactionSuccessful()

            return result

        } finally {

            db.endTransaction()
        }
    }


    // ----------------------------------------------
    // CREATE - Új vetítés hozzáadása
    // ----------------------------------------------

    fun addScreening(
        movieId: Long,
        hallId: Long,
        startTime: Long,
        ticketPrice: Int,
        cleaningMinutes: Int = 20
    ): Long {

        return saveScreening(

            0L,

            movieId,

            hallId,

            startTime,

            ticketPrice,

            cleaningMinutes
        )
    }


    // ----------------------------------------------
    // READ - Vetítések lekérdezése
    // ----------------------------------------------

    fun getScreenings(
        date: LocalDate? = null
    ): List<Screening> {

        val screeningList = mutableListOf<Screening>()

        val db = readableDatabase

        var sql = """
            SELECT

                s.id,

                s.movie_id,

                s.hall_id,

                s.start_time,

                s.end_time,

                s.cleaning_minutes,

                s.ticket_price,

                m.title,

                h.name,

                (
                    SELECT COUNT(*)
                    FROM seats
                    WHERE hall_id = h.id
                ),

                (
                    SELECT COUNT(*)
                    FROM reservation_seats
                    WHERE screening_id = s.id
                )

            FROM screenings s

            INNER JOIN movies m
                ON s.movie_id = m.id

            INNER JOIN halls h
                ON s.hall_id = h.id

        """.trimIndent()


        var args: Array<String>? = null


        // ------------------------------------------
        // Szűrés a kiválasztott napra
        // ------------------------------------------

        if (date != null) {

            val zone = ZoneId.systemDefault()

            // Kiválasztott nap kezdete
            val dayStart = date

                .atStartOfDay(zone)

                .toInstant()

                .toEpochMilli()


            // Következő nap kezdete
            val dayEnd = date.plusDays(1)

                .atStartOfDay(zone)

                .toInstant()

                .toEpochMilli()


            sql += """

                WHERE s.start_time >= ?
                  AND s.start_time < ?

            """.trimIndent().let { "\n$it" }


            args = arrayOf(

                dayStart.toString(),

                dayEnd.toString()
            )
        }


        // Vetítések időrendi rendezése
        sql += "\nORDER BY s.start_time, s.hall_id"


        // ------------------------------------------
        // Lekérdezés végrehajtása
        // ------------------------------------------

        db.rawQuery(sql, args).use { cursor ->

            while (cursor.moveToNext()) {

                val screening = Screening(

                    id = cursor.getLong(0),

                    movieId = cursor.getLong(1),

                    hallId = cursor.getLong(2),

                    startTime = cursor.getLong(3),

                    endTime = cursor.getLong(4),

                    cleaningMinutes = cursor.getInt(5),

                    ticketPrice = cursor.getInt(6),

                    movieTitle = cursor.getString(7),

                    hallName = cursor.getString(8),

                    capacity = cursor.getInt(9),

                    reservedSeats = cursor.getInt(10)
                )

                screeningList.add(screening)
            }
        }

        return screeningList
    }


    // ----------------------------------------------
    // UPDATE - Vetítés módosítása
    // ----------------------------------------------

    fun updateScreening(
        screeningId: Long,
        movieId: Long,
        hallId: Long,
        startTime: Long,
        ticketPrice: Int,
        cleaningMinutes: Int = 20
    ): Boolean {

        require(screeningId > 0) {

            "Érvénytelen vetítésazonosító!"
        }

        return saveScreening(

            screeningId,

            movieId,

            hallId,

            startTime,

            ticketPrice,

            cleaningMinutes

        ) == screeningId
    }


    // ----------------------------------------------
    // DELETE - Vetítés törlése
    // ----------------------------------------------

    fun deleteScreening(
        screeningId: Long
    ): Boolean {

        val db = writableDatabase

        db.beginTransaction()

        try {

            // Vetítés módosíthatóságának ellenőrzése
            if (
                !checkScreeningEditable(
                    db,
                    screeningId
                )
            ) {

                return false
            }


            // Vetítés törlése
            val deletedRows = db.delete(

                "screenings",

                "id = ?",

                arrayOf(screeningId.toString())
            )

            if (deletedRows != 1) {

                return false
            }

            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    // ==================================================
    // 8. ADATBAZIS VERZIOVALTASANAK KEZELESE
    // ==================================================


// ==================================================
// HELYFOGLALAS - ADATBAZIS MUVELETEK
// ==================================================


// ----------------------------------------------
// Egy vetítés ülőhelyeinek lekérdezése
// ----------------------------------------------

    fun getSeatsForScreening(
        screeningId: Long
    ): List<Seat> {

        val seatList = mutableListOf<Seat>()

        val db = readableDatabase

        val sql = """
        SELECT
            s.id,
            s.hall_id,
            s.row_number,
            s.seat_number,

            CASE
                WHEN rs.seat_id IS NULL THEN 0
                ELSE 1
            END AS is_reserved

        FROM seats s

        INNER JOIN screenings sc
            ON sc.hall_id = s.hall_id

        LEFT JOIN reservation_seats rs
            ON rs.seat_id = s.id
            AND rs.screening_id = sc.id

        WHERE sc.id = ?

        ORDER BY s.row_number, s.seat_number

    """.trimIndent()


        db.rawQuery(
            sql,
            arrayOf(screeningId.toString())
        ).use { cursor ->

            while (cursor.moveToNext()) {

                val seat = Seat(

                    id = cursor.getLong(0),

                    hallId = cursor.getLong(1),

                    rowNumber = cursor.getInt(2),

                    seatNumber = cursor.getInt(3),

                    isReserved = cursor.getInt(4) == 1
                )

                seatList.add(seat)
            }
        }

        return seatList
    }


// ----------------------------------------------
// Ülőhely foglalhatóságának ellenőrzése
// ----------------------------------------------

    private fun isSeatAvailable(
        db: SQLiteDatabase,
        screeningId: Long,
        hallId: Long,
        seatId: Long
    ): Boolean {

        val sql = """
        SELECT s.id
        FROM seats s

        WHERE s.id = ?
          AND s.hall_id = ?

          AND NOT EXISTS (

              SELECT 1
              FROM reservation_seats rs

              WHERE rs.seat_id = s.id
                AND rs.screening_id = ?
          )

        LIMIT 1

    """.trimIndent()

        return db.rawQuery(

            sql,

            arrayOf(
                seatId.toString(),
                hallId.toString(),
                screeningId.toString()
            )

        ).use { cursor ->

            cursor.moveToFirst()
        }
    }


// ----------------------------------------------
// Új helyfoglalás létrehozása
// ----------------------------------------------

    fun addReservation(
        screeningId: Long,
        customerName: String,
        seatIds: List<Long>
    ): BookingResult {

        val name = customerName.trim()

        // Megadott adatok ellenőrzése
        require(screeningId > 0) {
            "Érvénytelen vetítésazonosító!"
        }

        require(name.isNotBlank()) {
            "A foglaló neve nem lehet üres!"
        }

        require(seatIds.isNotEmpty()) {
            "Legalább egy ülőhelyet ki kell választani!"
        }

        require(seatIds.distinct().size == seatIds.size) {
            "Egy ülőhely csak egyszer választható ki!"
        }


        val db = writableDatabase

        // Tranzakció indítása
        db.beginTransaction()

        try {

            // --------------------------------------
            // Vetítés adatainak lekérdezése
            // --------------------------------------

            val screeningData = db.rawQuery(

                """
                SELECT hall_id, start_time, ticket_price
                FROM screenings
                WHERE id = ?
            """.trimIndent(),

                arrayOf(screeningId.toString())

            ).use { cursor ->

                require(cursor.moveToFirst()) {
                    "A kiválasztott vetítés nem található!"
                }

                Triple(
                    cursor.getLong(0),
                    cursor.getLong(1),
                    cursor.getInt(2)
                )
            }

            val hallId = screeningData.first

            val startTime = screeningData.second

            val ticketPrice = screeningData.third


            // Elkezdődött vetítésre nem lehet foglalni
            check(startTime > System.currentTimeMillis()) {

                "A vetítés már elkezdődött!"
            }


            // --------------------------------------
            // Kiválasztott ülőhelyek ellenőrzése
            // --------------------------------------

            for (seatId in seatIds) {

                check(
                    isSeatAvailable(
                        db,
                        screeningId,
                        hallId,
                        seatId
                    )
                ) {

                    "A kiválasztott ülőhelyek egyike " +
                            "már foglalt vagy érvénytelen!"
                }
            }


            // --------------------------------------
            // Foglalás létrehozása
            // --------------------------------------

            val reservationValues = ContentValues().apply {

                put("screening_id", screeningId)

                put("customer_name", name)

                put("created_at", System.currentTimeMillis())
            }

            val reservationId = db.insertOrThrow(

                "reservations",

                null,

                reservationValues
            )


            // --------------------------------------
            // Kiválasztott ülőhelyek mentése
            // --------------------------------------

            for (seatId in seatIds) {

                val seatValues = ContentValues().apply {

                    put("reservation_id", reservationId)

                    put("screening_id", screeningId)

                    put("seat_id", seatId)

                    put("hall_id", hallId)
                }

                db.insertOrThrow(

                    "reservation_seats",

                    null,

                    seatValues
                )
            }


            // --------------------------------------
            // Fizetendő összeg kiszámítása
            // --------------------------------------

            val totalPrice =
                ticketPrice.toLong() * seatIds.size


            // Foglalás eredményének összeállítása
            val result = BookingResult(

                reservationId = reservationId,

                customerName = name,

                screeningId = screeningId,

                seatCount = seatIds.size,

                totalPrice = totalPrice
            )


            // Sikeres tranzakció
            db.setTransactionSuccessful()

            return result

        } finally {

            // Tranzakció lezárása
            db.endTransaction()
        }
    }


// ==================================================
// FOGLALASOK KEZELESE
// ==================================================


// ----------------------------------------------
// Foglalások lekérdezése és keresése
// ----------------------------------------------

    fun getReservations(
        searchText: String = ""
    ): List<Reservation> {

        val db = readableDatabase

        val reservationMap =
            linkedMapOf<Long, Reservation>()


        // Több adattábla összekapcsolása
        val sql = """
        SELECT

            r.id,
            r.screening_id,
            r.customer_name,
            r.created_at,

            m.title,
            h.name,

            sc.start_time,
            sc.end_time,
            sc.ticket_price,

            s.row_number,
            s.seat_number

        FROM reservations r

        INNER JOIN screenings sc
            ON r.screening_id = sc.id

        INNER JOIN movies m
            ON sc.movie_id = m.id

        INNER JOIN halls h
            ON sc.hall_id = h.id

        INNER JOIN reservation_seats rs
            ON r.id = rs.reservation_id

        INNER JOIN seats s
            ON rs.seat_id = s.id

        ORDER BY
            r.created_at DESC,
            r.id DESC,
            s.row_number,
            s.seat_number

    """.trimIndent()


        // Lekérdezés végrehajtása
        db.rawQuery(sql, null).use { cursor ->

            while (cursor.moveToNext()) {

                val reservationId =
                    cursor.getLong(0)


                // Ülőhely megnevezésének előállítása
                val rowNumber =
                    cursor.getInt(9)

                val seatNumber =
                    cursor.getInt(10)

                val rowLetter =
                    ('A' + (rowNumber - 1)).toString()

                val seatLabel =
                    "$rowLetter$seatNumber"


                // Meglévő foglalás keresése
                val existing =
                    reservationMap[reservationId]


                if (existing == null) {

                    // Új foglalás létrehozása
                    val reservation = Reservation(

                        id = reservationId,

                        screeningId =
                        cursor.getLong(1),

                        customerName =
                        cursor.getString(2),

                        createdAt =
                        cursor.getLong(3),

                        movieTitle =
                        cursor.getString(4),

                        hallName =
                        cursor.getString(5),

                        startTime =
                        cursor.getLong(6),

                        endTime =
                        cursor.getLong(7),

                        ticketPrice =
                        cursor.getInt(8),

                        seatLabels =
                        listOf(seatLabel)
                    )

                    reservationMap[reservationId] =
                        reservation

                } else {

                    // Újabb ülőhely hozzáadása
                    // ugyanahhoz a foglaláshoz
                    reservationMap[reservationId] =

                        existing.copy(

                            seatLabels =
                            existing.seatLabels +
                                    seatLabel
                        )
                }
            }
        }


        // ------------------------------------------
        // Keresés a foglalások között
        // ------------------------------------------

        val search = searchText.trim()

        return reservationMap.values.filter {
                reservation ->

            reservation.customerName.contains(
                search,
                ignoreCase = true
            ) ||

                    reservation.movieTitle.contains(
                        search,
                        ignoreCase = true
                    ) ||

                    reservation.hallName.contains(
                        search,
                        ignoreCase = true
                    ) ||

                    reservation.bookingCode.contains(
                        search,
                        ignoreCase = true
                    ) ||

                    reservation.id.toString() == search
        }
    }


// ----------------------------------------------
// Egy konkrét foglalás lekérdezése
// ----------------------------------------------

    fun getReservationById(
        reservationId: Long
    ): Reservation? {

        return getReservations().firstOrNull {

            it.id == reservationId
        }
    }


// ----------------------------------------------
// Foglalás lemondása
// ----------------------------------------------

    fun cancelReservation(
        reservationId: Long
    ): Boolean {

        require(reservationId > 0) {

            "Érvénytelen foglalási azonosító!"
        }


        val db = writableDatabase

        db.beginTransaction()

        try {

            // --------------------------------------
            // Foglalás és vetítés ellenőrzése
            // --------------------------------------

            val startTime = db.rawQuery(

                """
                SELECT sc.start_time

                FROM reservations r

                INNER JOIN screenings sc
                    ON r.screening_id = sc.id

                WHERE r.id = ?

            """.trimIndent(),

                arrayOf(reservationId.toString())

            ).use { cursor ->

                if (cursor.moveToFirst()) {

                    cursor.getLong(0)

                } else {

                    null
                }

            } ?: return false


            // Elkezdődött vetítés foglalása
            // már nem mondható le
            check(
                startTime > System.currentTimeMillis()
            ) {

                "A vetítés már elkezdődött, " +
                        "ezért a foglalás nem mondható le!"
            }


            // --------------------------------------
            // Foglalás törlése
            // --------------------------------------

            // Az ON DELETE CASCADE automatikusan
            // törli a kapcsolódó reservation_seats
            // rekordokat is.

            val deletedRows = db.delete(

                "reservations",

                "id = ?",

                arrayOf(reservationId.toString())
            )


            if (deletedRows != 1) {

                return false
            }


            db.setTransactionSuccessful()

            return true

        } finally {

            db.endTransaction()
        }
    }


    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        // A meglévő adatokat nem töröljük automatikusan.
        // Később itt kezeljük az adatbázis módosításait.

        throw IllegalStateException(

            "Nincs adatbázis-migráció: " +
                    "$oldVersion -> $newVersion"
        )
    }
}
