package com.trainer.app.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.trainer.app.HomeActivity
import com.trainer.app.R
import com.trainer.app.helpers.UserManagement

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val emailEt = findViewById<EditText>(R.id.et_email)
        val passEt  = findViewById<EditText>(R.id.et_password)
        val userEt  = findViewById<EditText>(R.id.et_username)
        val btn     = findViewById<Button>(R.id.btn_register)

        btn.setOnClickListener {
            val email    = emailEt.text.toString().trim()
            val pass     = passEt.text.toString()
            val username = userEt.text.toString().trim()
            if (email.isEmpty() || pass.isEmpty() || username.isEmpty()) {
                Toast.makeText(this, "Fill all fields!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            UserManagement.register(this, email, pass, username) { success, error ->
                if (success) {
                    Toast.makeText(this, "Register successful!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, error ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
