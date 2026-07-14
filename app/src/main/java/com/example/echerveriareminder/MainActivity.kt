package com.example.echerveriareminder

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var intervalValueEdit: EditText
    private lateinit var intervalUnitSpinner: Spinner
    private lateinit var currentSettingText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        intervalValueEdit = findViewById(R.id.interval_value_edit)
        intervalUnitSpinner = findViewById(R.id.interval_unit_spinner)
        currentSettingText = findViewById(R.id.current_setting_text)

        val unitAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.interval_units,
            android.R.layout.simple_spinner_item
        )
        unitAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        intervalUnitSpinner.adapter = unitAdapter

        prefillCurrentInterval()

        findViewById<android.widget.Button>(R.id.save_button).setOnClickListener {
            saveInterval()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCurrentSettingLabel()
    }

    private fun prefillCurrentInterval() {
        val currentDays = WateringPrefs.getIntervalDays(this)
        // Show it in weeks if it divides evenly, otherwise fall back to days.
        if (currentDays % 7 == 0) {
            intervalValueEdit.setText((currentDays / 7).toString())
            intervalUnitSpinner.setSelection(1) // Weeks
        } else {
            intervalValueEdit.setText(currentDays.toString())
            intervalUnitSpinner.setSelection(0) // Days
        }
        updateCurrentSettingLabel()
    }

    private fun updateCurrentSettingLabel() {
        val currentDays = WateringPrefs.getIntervalDays(this)
        currentSettingText.text = getString(R.string.current_setting_format, currentDays)
    }

    private fun saveInterval() {
        val rawValue = intervalValueEdit.text.toString().trim().toIntOrNull()
        if (rawValue == null || rawValue <= 0) {
            Toast.makeText(this, R.string.interval_invalid, Toast.LENGTH_SHORT).show()
            return
        }

        val isWeeks = intervalUnitSpinner.selectedItemPosition == 1
        val days = if (isWeeks) rawValue * 7 else rawValue

        WateringPrefs.saveIntervalDays(this, days)
        WaterWidget.requestUpdate(this)

        updateCurrentSettingLabel()
        Toast.makeText(this, R.string.interval_saved, Toast.LENGTH_SHORT).show()
    }
}