package com.trainer.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.trainer.app.auth.LoginActivity
import com.trainer.app.auth.ProfileActivity
import com.trainer.app.auth.RegisterActivity
import com.trainer.app.helpers.UserManagement
import com.trainer.app.utils.NetworkUtils
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth

    private lateinit var btnGuest: Button
    private lateinit var btnRegister: Button
    private lateinit var btnLogin: Button
    private lateinit var btnStartLogged: Button
    private lateinit var btnLogout: Button
    private lateinit var fab: FloatingActionButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        setContentView(R.layout.activity_home)

        // Elemente UI
       btnGuest = findViewById<Button>(R.id.btn_guest)
       btnRegister = findViewById<Button>(R.id.btn_register)
       btnLogin = findViewById<Button>(R.id.btn_login)
       btnStartLogged = findViewById<Button>(R.id.btn_start_logged)
       btnLogout = findViewById<Button>(R.id.btn_logout)
       fab = findViewById<FloatingActionButton>(R.id.fab_profile)
        fab.setOnClickListener {
            val user = auth.currentUser
            if (user == null) {
                // încă nu e logat → creăm guest entry în Room & SharedPrefs
                lifecycleScope.launch {
                    UserManagement.guestLogin(this@HomeActivity)
                    // apoi ducem la ProfileActivity care va prelua workouts din local
                    startActivity(Intent(this@HomeActivity, ProfileActivity::class.java))
                }
            } else {
                // deja logat cu email/password
                startActivity(Intent(this, ProfileActivity::class.java))
            }
        }

        updateUI()

        // Listeneri pentru starea neautentificat
        btnGuest.setOnClickListener {
            lifecycleScope.launch {
                UserManagement.guestLogin(this@HomeActivity)
                // după guest, mergi în ExerciseSelection
                startActivity(Intent(this@HomeActivity, ExerciseSelectionActivity::class.java))
            }
        }
        btnRegister.setOnClickListener {
            if (NetworkUtils.isOnline(this)) {
                startActivity(Intent(this, RegisterActivity::class.java))
            } else {
                toast("Connect to the internet first!")
            }
        }
        btnLogin.setOnClickListener {
            if (NetworkUtils.isOnline(this)) {
                startActivity(Intent(this, LoginActivity::class.java))
            } else {
                toast("Connect to the internet first!")
            }
        }

        // Listeneri pentru starea autentificat
        btnStartLogged.setOnClickListener {
            startActivity(Intent(this, ExerciseSelectionActivity::class.java))
        }
        btnLogout.setOnClickListener {
            auth.signOut()
            recreate()
        }
    }

    override fun onResume() {
        super.onResume()
        updateUI()
    }

    private fun toast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun updateUI() {
        val user = auth.currentUser

        if (user == null) {
            btnGuest.visibility      = Button.VISIBLE
            btnRegister.visibility   = Button.VISIBLE
            btnLogin.visibility      = Button.VISIBLE

            btnStartLogged.visibility = Button.GONE
            btnLogout.visibility      = Button.GONE
        } else {
            btnGuest.visibility       = Button.GONE
            btnRegister.visibility    = Button.GONE
            btnLogin.visibility       = Button.GONE

            btnStartLogged.visibility = Button.VISIBLE
            btnLogout.visibility      = Button.VISIBLE
        }
    }

}
