package com.trainer.app.helpers

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.trainer.app.AppDatabase
import com.trainer.app.models.User
import com.trainer.app.models.UserDao
import com.trainer.app.models.Workout
import com.trainer.app.utils.NetworkUtils
import kotlinx.coroutines.tasks.await
import java.util.Date
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

object UserManagement {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private const val PREFS = "user_prefs"
    private const val KEY_USERNAME = "username"
    private const val KEY_UID = "uid"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun dao(context: Context) = AppDatabase.getInstance(context).userDao()

    /**
     * Guest mode: creează/returnează user "guest" în Room (fără parolă).
     */
    suspend fun guestLogin(context: Context): User {
        val userDao = dao(context)
        val existing = userDao.getUser("guest")

        // salvăm în prefs numele de utilizator
        prefs(context).edit {
            putString(KEY_USERNAME, "Guest")
        }

        if (existing != null) {
            // deja există, îl returnăm
            return existing
        }

        // dacă nu există, construim lista de Workout pentru ultimele 7 zile
        val counts = listOf(1, 7, 0, 2, 4, 4, 10)
        val workouts = mutableListOf<Workout>()
        val cal = Calendar.getInstance()
        for ((index, cnt) in counts.withIndex()) {
            // index 0 -> 6 zile în urmă, index 6 -> azi
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, index - 6)
            workouts.add(Workout(cal.time, cnt))
        }

        // creăm un nou User cu aceste workouts
        val guest = User(
            username = "guest",
            workouts = workouts
        )
        userDao.insert(guest)
        return guest
    }


    /**
     * Adaugă antrenament: dacă e guest -> Room, altfel -> Firebase + Room sync.
     */
    suspend fun addWorkout(context: Context) {
        val current = auth.currentUser
        if (current == null || current.isAnonymous) {
            addWorkoutGuest(context)
        } else {
            if (NetworkUtils.isOnline(context)) {
                addWorkoutFirestore()
            } else {
                Toast.makeText(context, "Connection unavailable. Check internet connection.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun addWorkoutGuest(context: Context) {
        val date = Date()
        val userDao = dao(context)
        val user = userDao.getUser("guest") ?: return
        val list = user.workouts.toMutableList()
        val idx = list.indexOfFirst { it.date == date }
        if (idx >= 0) list[idx].count++ else list.add(Workout(date, 1))
        userDao.update(user.copy(workouts = list))
    }

    private suspend fun addWorkoutFirestore() {
        val date = Date()
        val user = auth.currentUser
            ?: throw IllegalStateException("User must be logged in to add workout")
        val uid = user.uid
        val ref = firestore.collection("users").document(uid)

        firestore.runTransaction { tx ->
            val snapshot = tx.get(ref)
            val workouts = snapshot.get("workouts") as? List<Map<String, Any>> ?: emptyList()
            val dateStr = date.time.toString()
            val mapMut = workouts.toMutableList()
            val idx = mapMut.indexOfFirst { it["date"] == dateStr }

            if (idx >= 0) {
                val cnt = (mapMut[idx]["count"] as Long).toInt() + 1
                mapMut[idx] = mapOf("date" to dateStr, "count" to cnt)
            } else {
                mapMut.add(mapOf("date" to dateStr, "count" to 1))
            }

            tx.set(ref, mapOf("workouts" to mapMut), SetOptions.merge())
        }.await()
    }

    suspend fun getWorkouts(ctx: Context): List<Workout> {
        val user = auth.currentUser
        return if (user != null && !user.isAnonymous && NetworkUtils.isOnline(ctx)) {
            // online; fetch from Firestore
            val doc = firestore.collection("users").document(user.uid).get().await()
            (doc.get("workouts") as? List<Map<String,Any>>)?.map {
                Workout(Date((it["date"] as String).toLong()), (it["count"] as Long).toInt())
            } ?: emptyList()
        } else {
            dao(ctx).getUser("guest")?.workouts ?: emptyList()
        }
    }

    /**
     * Înregistrează user în Firebase + salvează username în SharedPreferences.
     */
    fun register(
        context: Context,
        email: String,
        password: String,
        username: String,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        if (!NetworkUtils.isOnline(context)) {
            Toast.makeText(context, "Connection unavailable.", Toast.LENGTH_LONG).show()
            onResult(false, "Offline")
            return
        }
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser!!.uid
                    // creează doc în Firestore
                    firestore.collection("users").document(uid)
                        .set(mapOf("username" to username, "workouts" to emptyList<Map<String, Any>>()))
                    prefs(context).edit {
                        putString(KEY_USERNAME, username).putString(
                            KEY_UID,
                            uid
                        )
                    }
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message)
                }
            }
    }

    /**
     * Loghează user în Firebase + salvează username în SharedPreferences.
     */
    fun login(
        context: Context,
        email: String,
        password: String,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        if (!NetworkUtils.isOnline(context)) {
            Toast.makeText(context, "Connection unavailable.", Toast.LENGTH_LONG).show()
            onResult(false, "Offline")
            return
        }
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // obține username din Firestore
                    val uid = auth.currentUser!!.uid
                    firestore.collection("users").document(uid).get()
                        .addOnSuccessListener { doc ->
                            val uname = doc.getString("username") ?: ""
                            prefs(context).edit {
                                putString(KEY_USERNAME, uname).putString(
                                    KEY_UID,
                                    uid
                                )
                            }
                            onResult(true, null)
                        }
                        .addOnFailureListener { e -> onResult(false, e.message) }
                } else {
                    onResult(false, task.exception?.message)
                }
            }
    }
}
