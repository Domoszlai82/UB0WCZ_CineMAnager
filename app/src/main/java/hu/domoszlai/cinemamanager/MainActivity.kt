package hu.domoszlai.cinemamanager

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

import hu.domoszlai.cinemamanager.database.DatabaseHelper

import hu.domoszlai.cinemamanager.activities.MoviesActivity
import hu.domoszlai.cinemamanager.activities.HallsActivity
import hu.domoszlai.cinemamanager.activities.ScreeningsActivity

import hu.domoszlai.cinemamanager.activities.ReservationsActivity
import hu.domoszlai.cinemamanager.activities.BookingActivity


class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper


    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        supportActionBar?.hide()

        setContentView(R.layout.activity_main)

        window.statusBarColor =
            Color.parseColor("#11141B")

        window.navigationBarColor =
            Color.parseColor("#11141B")


        // Adatbázis megnyitása
        dbHelper = DatabaseHelper(this)

        dbHelper.writableDatabase


        // MENÜGOMBOK HOZZÁRENDELÉSE

        val btnMovies =
            findViewById<Button>(R.id.btnMovies)

        val btnHalls =
            findViewById<Button>(R.id.btnHalls)

        val btnScreenings =
            findViewById<Button>(R.id.btnScreenings)

        val btnBooking =
            findViewById<Button>(R.id.btnBooking)

        val btnReservations =
            findViewById<Button>(R.id.btnReservations)


        // 1. FILMADATBAZIS
        btnMovies.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    MoviesActivity::class.java
                )
            )
        }


        // 2. MOZITERMEK
        btnHalls.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    HallsActivity::class.java
                )
            )
        }


        // 3. MOZIMUSOR
        btnScreenings.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ScreeningsActivity::class.java
                )
            )
        }


        // 4. HELYFOGLALAS
        btnBooking.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    BookingActivity::class.java
                )
            )
        }


        // 5. FOGLALASOK
        btnReservations.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    ReservationsActivity::class.java
                )
            )
        }

    }


    // Ideiglenes tesztüzenet
    private fun showMessage(message: String) {

        Toast.makeText(

            this,

            message,

            Toast.LENGTH_SHORT

        ).show()
    }


    // Adatbázis bezárása
    override fun onDestroy() {

        if (::dbHelper.isInitialized) {

            dbHelper.close()
        }

        super.onDestroy()
    }
}
