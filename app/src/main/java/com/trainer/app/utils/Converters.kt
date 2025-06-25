package com.trainer.app.utils

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.trainer.app.models.Workout
import java.util.Date

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time

    @TypeConverter
    fun fromWorkoutList(json: String?): List<Workout> {
        if (json.isNullOrEmpty()) return emptyList()
        val type = object : TypeToken<List<Workout>>() {}.type
        return gson.fromJson(json, type)
    }

    @TypeConverter
    fun workoutListToJson(list: List<Workout>?): String = gson.toJson(list)
}