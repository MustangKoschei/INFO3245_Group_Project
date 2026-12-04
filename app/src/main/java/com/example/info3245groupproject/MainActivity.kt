package com.example.info3245groupproject

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.container

/** The first screen: log in or create an account. Skipped when someone is already signed in. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (signedInUserId() != null) {
            openTrips()
            return
        }
        setContentView(R.layout.activity_main)

        val username = findViewById<EditText>(R.id.etUsername)
        val password = findViewById<EditText>(R.id.etPassword)
        val login = findViewById<Button>(R.id.btnLogin)
        val register = findViewById<Button>(R.id.btnRegister)

        login.setOnClickListener {
            launchWithErrors(login, register) {
                val user = container.authService.login(username.text.toString(), password.text.toString())
                signIn(user.id)
                openTrips()
            }
        }

        register.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun openTrips() {
        startActivity(Intent(this, TripsActivity::class.java))
        finish()
    }
}
