package com.mudralink.app.calibration

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.mudralink.app.R
import com.mudralink.app.databinding.ActivityCalibrationBinding
import mudraAndroidSDK.cloud.model.Calibration
import mudraAndroidSDK.enums.GestureType
import mudraAndroidSDK.enums.Quality
import mudraAndroidSDK.model.Mudra
import mudraAndroidSDK.model.MudraDevice

class CalibrationActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "CalibrationActivity"
        private val CALIBRATION_GESTURES = listOf(
            GestureType.Mid_Tap,
            GestureType.Index_Tap,
            GestureType.Thumb
        )
    }

    private lateinit var binding: ActivityCalibrationBinding
    private var mudraDevice: MudraDevice? = null
    private var currentGestureIndex = 0
    private var currentGestureType: GestureType = GestureType.Mid_Tap

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalibrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.calibration_title)

        setupUI()
        findDevice()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupUI() {
        binding.btnStartCalibration.setOnClickListener {
            startCalibration()
        }
        binding.btnResetCalibration.setOnClickListener {
            resetCalibration()
        }

        updateGestureProgress()
    }

    private fun findDevice() {
        try {
            val devices = Mudra.getInstance().getBondedDevices(this)
            if (devices.isNotEmpty()) {
                mudraDevice = devices[0]
                if (mudraDevice?.isConnected != true) {
                    mudraDevice?.connectDevice(this)
                }
                updateStatus("Device ready. Tap 'Start Calibration' to begin.")
                binding.btnStartCalibration.isEnabled = true
            } else {
                showError("No bonded Mudra device found. Go back and connect first.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding device: ${e.message}")
            showError("Error: ${e.message}")
        }
    }

    private fun startCalibration() {
        val device = mudraDevice ?: return

        binding.btnStartCalibration.isEnabled = false
        binding.btnResetCalibration.visibility = View.VISIBLE
        binding.progressCalibration.visibility = View.VISIBLE

        currentGestureIndex = 0
        currentGestureType = CALIBRATION_GESTURES[0]

        try {
            device.clearCurrentGestureCalibration()
            device.calibrateGesture(currentGestureType)

            device.setOnCalibrationChange { gestureType, _, quality, _, _, _ ->
                runOnUiThread {
                    onCalibrationProgress(gestureType, quality)
                }
            }

            device.setOnCalibrationFinished(this) { calibrationData ->
                runOnUiThread {
                    onCalibrationComplete(calibrationData)
                }
            }

            updateStatus("Perform ${currentGestureType.name} gesture repeatedly...")
            updateGestureProgress()
        } catch (e: Exception) {
            Log.e(TAG, "Calibration error: ${e.message}")
            showError("Calibration failed: ${e.message}")
        }
    }

    private fun onCalibrationProgress(gestureType: GestureType, quality: Quality) {
        val device = mudraDevice ?: return
        val progress = device.calibrationProgress

        binding.tvCalibrationDetail.text = getString(
            R.string.calibration_progress_detail,
            gestureType.name,
            (progress * 100).toInt(),
            quality.name
        )

        binding.progressCalibration.progress = (progress * 100).toInt()

        // Check if current gesture is done
        if (progress >= 1.0f) {
            advanceToNextGesture()
        }
    }

    private fun advanceToNextGesture() {
        currentGestureIndex++

        if (currentGestureIndex >= CALIBRATION_GESTURES.size) {
            // All gestures calibrated - SDK will trigger onCalibrationFinished
            updateStatus("Finalizing calibration...")
            return
        }

        currentGestureType = CALIBRATION_GESTURES[currentGestureIndex]
        mudraDevice?.calibrateGesture(currentGestureType)

        updateStatus("Now perform ${currentGestureType.name} gesture...")
        updateGestureProgress()
        binding.progressCalibration.progress = 0
    }

    private fun onCalibrationComplete(calibrationData: String) {
        binding.progressCalibration.visibility = View.GONE
        binding.btnStartCalibration.isEnabled = true
        binding.btnStartCalibration.text = getString(R.string.recalibrate)

        // Save calibration to cloud
        try {
            Mudra.getInstance().userData
                .updateCalibration(this, Calibration(calibrationData), null)
            updateStatus("Calibration complete and saved!")

            binding.tvCalibrationDetail.text = getString(R.string.calibration_success)
            binding.tvCalibrationDetail.setTextColor(
                ContextCompat.getColor(this, R.color.success_green)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error saving calibration: ${e.message}")
            updateStatus("Calibrated but failed to save: ${e.message}")
        }
    }

    private fun resetCalibration() {
        currentGestureIndex = 0
        currentGestureType = CALIBRATION_GESTURES[0]
        binding.progressCalibration.progress = 0
        binding.progressCalibration.visibility = View.GONE
        binding.btnStartCalibration.isEnabled = true
        binding.btnStartCalibration.text = getString(R.string.start_calibration)
        updateStatus("Ready to calibrate")
        updateGestureProgress()

        try {
            mudraDevice?.clearCurrentGestureCalibration()
        } catch (_: Exception) {}
    }

    private fun updateGestureProgress() {
        val total = CALIBRATION_GESTURES.size
        binding.tvGestureStep.text = getString(
            R.string.calibration_step_format,
            (currentGestureIndex + 1).coerceAtMost(total),
            total,
            if (currentGestureIndex < total) CALIBRATION_GESTURES[currentGestureIndex].name else "Done"
        )
    }

    private fun updateStatus(message: String) {
        binding.tvCalibrationStatus.text = message
        binding.tvCalibrationStatus.setTextColor(
            ContextCompat.getColor(this, R.color.text_primary)
        )
    }

    private fun showError(message: String) {
        binding.tvCalibrationStatus.text = message
        binding.tvCalibrationStatus.setTextColor(Color.RED)
        binding.btnStartCalibration.isEnabled = false
    }
}
