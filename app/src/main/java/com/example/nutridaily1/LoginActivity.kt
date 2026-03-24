package com.example.nutridaily1

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        // ── Window insets ──────────────────────────────
        val mainView = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ── View references ────────────────────────────
        val loginButton    = findViewById<Button>(R.id.loginButton)
        val emailInput     = findViewById<EditText>(R.id.emailInput)
        val passwordInput  = findViewById<EditText>(R.id.passwordInput)
        val togglePassword = findViewById<ImageButton>(R.id.togglePassword)
        val forgotPassword = findViewById<TextView>(R.id.forgotPassword)
        val signUpLink     = findViewById<TextView>(R.id.signUpLink)
        val tabLogin       = findViewById<TextView>(R.id.tabLogin)
        val tabSignUp      = findViewById<TextView>(R.id.tabSignUp)
        val errorMessage   = findViewById<TextView>(R.id.errorMessage)

        // ── Login button → navigate to HomeActivity ────
        // CHANGED: specific error message for each empty field case
        loginButton.setOnClickListener {
            val email    = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()

            when {
                email.isEmpty() && password.isEmpty() -> {
                    errorMessage.text       = "Please enter your email and password"
                    errorMessage.visibility = View.VISIBLE
                }
                email.isEmpty() -> {
                    errorMessage.text       = "Please enter your email"
                    errorMessage.visibility = View.VISIBLE
                }
                password.isEmpty() -> {
                    errorMessage.text       = "Please enter your password"
                    errorMessage.visibility = View.VISIBLE
                }
                else -> {
                    errorMessage.visibility = View.GONE
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish() // prevents going back to login on back press
                }
            }
        }

        // ── Password show / hide toggle ────────────────
        var isPasswordVisible = false
        togglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                // Show password
                passwordInput.inputType =
                    android.text.InputType.TYPE_CLASS_TEXT or
                            android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                togglePassword.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            } else {
                // Hide password
                passwordInput.inputType =
                    android.text.InputType.TYPE_CLASS_TEXT or
                            android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
                togglePassword.setImageResource(android.R.drawable.ic_menu_view)
            }
            // Move cursor to end after toggling
            passwordInput.setSelection(passwordInput.text.length)
        }

        // ── Forgot password (placeholder) ─────────────
        forgotPassword.setOnClickListener {
            errorMessage.text       = "Password reset coming soon!"
            errorMessage.visibility = View.VISIBLE
        }

        // ── Sign up link (placeholder) ─────────────────
        signUpLink.setOnClickListener {
            errorMessage.text       = "Sign Up screen coming soon!"
            errorMessage.visibility = View.VISIBLE
        }

        // ── Tab switching (visual only for now) ────────
        tabSignUp.setOnClickListener {
            signUpLink.performClick()
        }

        tabLogin.setOnClickListener {
            errorMessage.visibility = View.GONE
        }
    }
}