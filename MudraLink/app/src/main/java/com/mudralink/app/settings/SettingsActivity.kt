package com.mudralink.app.settings

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.mudralink.app.R
import com.mudralink.app.databinding.ActivitySettingsBinding
import mudraAndroidSDK.enums.LoggingSeverity
import mudraAndroidSDK.model.Mudra

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings_title)

        loadSettings()
        setupListeners()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("mudra_prefs", MODE_PRIVATE)
        binding.etEmail.setText(prefs.getString("mudra_email", ""))
        binding.switchHidOutput.isChecked = prefs.getBoolean("hid_output", true)
        binding.switchKeepScreenOn.isChecked = prefs.getBoolean("keep_screen_on", true)

        val sensitivity = prefs.getFloat("mouse_sensitivity", 1.0f)
        binding.sliderSensitivity.value = sensitivity
        binding.tvSensitivityValue.text = getString(R.string.sensitivity_value_format, sensitivity)
    }

    private fun setupListeners() {
        binding.btnSaveEmail.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isNotEmpty()) {
                getSharedPreferences("mudra_prefs", MODE_PRIVATE)
                    .edit().putString("mudra_email", email).apply()

                // Re-authenticate with new email
                Mudra.getInstance().getLicenseForEmailFromCloud(email) { success, error ->
                    runOnUiThread {
                        if (success) {
                            Toast.makeText(this, "License activated!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "License error: $error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }

        binding.switchHidOutput.setOnCheckedChangeListener { _, isChecked ->
            getSharedPreferences("mudra_prefs", MODE_PRIVATE)
                .edit().putBoolean("hid_output", isChecked).apply()
        }

        binding.switchKeepScreenOn.setOnCheckedChangeListener { _, isChecked ->
            getSharedPreferences("mudra_prefs", MODE_PRIVATE)
                .edit().putBoolean("keep_screen_on", isChecked).apply()
        }

        binding.sliderSensitivity.addOnChangeListener { _, value, _ ->
            binding.tvSensitivityValue.text = getString(R.string.sensitivity_value_format, value)
            getSharedPreferences("mudra_prefs", MODE_PRIVATE)
                .edit().putFloat("mouse_sensitivity", value).apply()
        }

        binding.btnResetSettings.setOnClickListener {
            getSharedPreferences("mudra_prefs", MODE_PRIVATE).edit().clear().apply()
            loadSettings()
            Toast.makeText(this, "Settings reset", Toast.LENGTH_SHORT).show()
        }
    }
}
