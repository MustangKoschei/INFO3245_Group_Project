package com.example.info3245groupproject

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.activity.ComponentActivity
import com.example.info3245groupproject.backend.ValidationException
import com.example.info3245groupproject.backend.container

/** Separate account creation screen. Accounts are stored locally in the app's SQLite database. */
class RegisterActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val username = findViewById<EditText>(R.id.etRegisterUsername)
        val password = findViewById<EditText>(R.id.etRegisterPassword)
        val confirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val createAccount = findViewById<Button>(R.id.btnCreateAccount)
        val backToLogin = findViewById<Button>(R.id.btnBackToLogin)

        backToLogin.setOnClickListener { finish() }

        createAccount.setOnClickListener {
            launchWithErrors(createAccount, backToLogin) {
                val typedPassword = password.text.toString()
                if (typedPassword != confirmPassword.text.toString()) {
                    throw ValidationException("The passwords do not match.")
                }

                val user = container.authService.register(username.text.toString(), typedPassword)
                signIn(user.id)

                // Clear the login/registration screens from the back stack after successful signup.
                val intent = Intent(this@RegisterActivity, TripsActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intent)
            }
        }
    }
}
