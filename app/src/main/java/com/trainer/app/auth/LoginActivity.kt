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

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val emailEt = findViewById<EditText>(R.id.et_email)
        val passEt  = findViewById<EditText>(R.id.et_password)
        val btn     = findViewById<Button>(R.id.btn_login)

        btn.setOnClickListener {
            val email = emailEt.text.toString().trim()
            val pass  = passEt.text.toString()
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Completează toate câmpurile", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            UserManagement.login(this, email, pass) { success, error ->
                if (success) {
                    // după login, poți sincroniza sau direct porni Home
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, error ?: "Error", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
