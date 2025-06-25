package com.trainer.app.auth

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.trainer.app.R
import com.trainer.app.helpers.UserManagement
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import com.trainer.app.HomeActivity

class ProfileActivity : AppCompatActivity() {
    private lateinit var barChart: BarChart

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser

        val usernameView = findViewById<TextView>(R.id.profile_username)
        val emailView = findViewById<TextView>(R.id.profile_email)
        barChart = findViewById(R.id.workoutChart)
        lifecycleScope.launch {
            val workouts = UserManagement.getWorkouts(this@ProfileActivity)
            showLast7DaysChart(workouts)
        }

        val prefs = getSharedPreferences("user_prefs", MODE_PRIVATE)
        val username = prefs.getString("username", "Guest")
        val email = currentUser?.email ?: "guest@example.com"

        usernameView.text = "$username"
        emailView.text = "$email"
    }



    private fun showLast7DaysChart(workouts: List<com.trainer.app.models.Workout>) {
        val cal = Calendar.getInstance()
        val dayNameFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dateKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

        val dateKeys = mutableListOf<String>()
        val labels   = mutableListOf<String>()
        for (i in 6 downTo 0) {
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            dateKeys.add(dateKeyFormat.format(cal.time))
            labels.add(dayNameFormat.format(cal.time))
        }

        val counts = MutableList(7) { 0 }

        workouts.forEach { w ->
            val key = dateKeyFormat.format(w.date)
            val idx = dateKeys.indexOf(key)
            if (idx >= 0) {
                counts[idx] += w.count
            }
        }

        val entries = counts.mapIndexed { idx, cnt ->
            BarEntry(idx.toFloat(), cnt.toFloat())
        }

        val dataSet = BarDataSet(entries, "Workouts/day").apply {
            color = Color.parseColor("#009688")
            valueTextColor = Color.WHITE
            valueTextSize = 12f
        }
        val barData = BarData(dataSet).apply {
            barWidth = 0.6f
        }

        barChart.apply {
            data = barData
            description.isEnabled = false
            setFitBars(true)

            axisLeft.apply {
                granularity = 1f
                axisMinimum = 0f
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return value.toInt().toString()
                    }
                }
                textColor = Color.WHITE
                setDrawGridLines(false)
            }
            axisRight.isEnabled = false

            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                granularity = 1f
                valueFormatter = IndexAxisValueFormatter(labels)
                textColor = Color.WHITE
                setDrawGridLines(false)
            }

            legend.textColor = Color.WHITE
            invalidate()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        startActivity(
            Intent(this, HomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }

}
