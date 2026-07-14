package com.example.echerveriareminder

import android.content.Context

object WateringPrefs {

    //Time Stamp Saving to later calculate the progress
    private const val PREFS_NAME = "watering_prefs"
    private const val KEY_LAST_WATERED = "last_watered"

    fun saveLastWatered(context: Context, timeMillis: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_WATERED, timeMillis).apply()
    }

    fun getLastWatered(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_WATERED, 0L)
    }

    // Tripple Tapping to reset

    private const val KEY_LAST_TAP_TIME = "last_tap_time"
    private const val KEY_TAP_COUNT = "tap_count"

    fun getLastTapTime(context: Context): Long = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_LAST_TAP_TIME, 0L)

    fun saveLastTapTime(context: Context, time: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_TAP_TIME, time).apply()
    }

    fun getTapCount(context: Context): Int = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt(KEY_TAP_COUNT, 0)

    fun saveTapCount(context: Context, count: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_TAP_COUNT, count).apply()
    }

    // Configurable watering interval (in days)

    private const val KEY_INTERVAL_DAYS = "interval_days"
    private const val DEFAULT_INTERVAL_DAYS = 21 // hardcoded default value

    fun getIntervalDays(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_INTERVAL_DAYS, DEFAULT_INTERVAL_DAYS)
    }

    fun saveIntervalDays(context: Context, days: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_INTERVAL_DAYS, days).apply()
    }

}