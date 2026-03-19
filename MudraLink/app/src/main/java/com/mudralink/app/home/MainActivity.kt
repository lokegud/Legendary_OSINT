package com.mudralink.app.home

import android.content.Intent
import android.content.res.Resources
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.mudralink.app.R
import com.mudralink.app.calibration.CalibrationActivity
import com.mudralink.app.databinding.ActivityMainBinding
import com.mudralink.app.model.CubeRenderer
import com.mudralink.app.settings.SettingsActivity
import mudraAndroidSDK.enums.ConnectionState
import mudraAndroidSDK.enums.GestureType
import mudraAndroidSDK.model.Mudra
import mudraAndroidSDK.model.MudraDevice

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
        private const val AIR_MOUSE_H_SPEED = 0.7f
        private const val AIR_MOUSE_V_SPEED = 1.0f
    }

    private lateinit var binding: ActivityMainBinding
    private var mudraDevice: MudraDevice? = null
    private lateinit var cubeRenderer: CubeRenderer

    // Air mouse tracking
    private var screenWidth = 0f
    private var screenHeight = 0f
    private var airMouseX = 0f
    private var airMouseY = 0f

    // Gesture state
    private var lastGesture: GestureType = GestureType.None
    private var gestureCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = getString(R.string.app_name)

        initViews()
        connectToDevice()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_calibrate -> {
                startActivity(Intent(this, CalibrationActivity::class.java))
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_reconnect -> {
                connectToDevice()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun initViews() {
        // Screen dimensions for air mouse
        screenWidth = Resources.getSystem().displayMetrics.widthPixels.toFloat()
        screenHeight = Resources.getSystem().displayMetrics.heightPixels.toFloat()
        airMouseX = screenWidth / 2f
        airMouseY = screenHeight / 2f

        // 3D Cube for IMU visualization
        cubeRenderer = CubeRenderer()
        binding.glSurfaceView.setEGLContextClientVersion(1)
        binding.glSurfaceView.setRenderer(cubeRenderer)
        binding.glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY

        // Buttons
        binding.btnCalibrate.setOnClickListener {
            startActivity(Intent(this, CalibrationActivity::class.java))
        }

        // Initialize gesture icons to grey
        resetGestureIcons()
    }

    private fun connectToDevice() {
        try {
            val devices = Mudra.getInstance().getBondedDevices(this)
            if (devices.isEmpty()) {
                updateStatus("No bonded Mudra device found")
                return
            }

            mudraDevice = devices[0]
            val device = mudraDevice!!

            binding.tvDeviceAddress.text = getString(R.string.address_format, device.bleAddress)
            updateStatus("Connecting...")

            if (!device.isConnected) {
                device.connectDevice(this)
            }

            device.connectionState.observe(this) { state ->
                onConnectionStateChanged(state)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection error: ${e.message}")
            updateStatus("Error: ${e.message}")
        }
    }

    private fun onConnectionStateChanged(state: ConnectionState) {
        updateStatus(state.name)

        if (state == ConnectionState.Connected) {
            setupCallbacks()
        }
    }

    private fun setupCallbacks() {
        val device = mudraDevice ?: return

        // Gesture recognition
        device.setOnGestureReady { gestureType ->
            runOnUiThread { onGestureReceived(gestureType) }
        }

        // Fingertip pressure
        device.setOnPressureReady { pressure ->
            runOnUiThread {
                binding.pressureBar.progress = (pressure * 1000).toInt()
                binding.tvPressureValue.text = getString(R.string.pressure_format, (pressure * 100).toInt())
            }
        }

        // Air mouse / navigation
        device.setOnAirMousePositionChanged { data ->
            airMouseX += data[0] * screenWidth * AIR_MOUSE_H_SPEED
            airMouseY += data[1] * screenHeight * AIR_MOUSE_V_SPEED
            airMouseX = airMouseX.coerceIn(0f, screenWidth)
            airMouseY = airMouseY.coerceIn(0f, screenHeight)

            runOnUiThread {
                binding.airMouseCursor.x = airMouseX
                binding.airMouseCursor.y = airMouseY
                binding.tvMousePosition.text = getString(
                    R.string.mouse_pos_format,
                    airMouseX.toInt(), airMouseY.toInt()
                )
            }
        }

        // IMU Quaternion -> 3D cube rotation
        device.setOnImuQuaternionReady { _, data ->
            cubeRenderer.setRotationQuaternion(data)
            binding.glSurfaceView.requestRender()
        }

        // Battery level
        device.setOnBatteryLevelChanged { _ ->
            runOnUiThread {
                val level = device.batteryLevel
                binding.tvBattery.text = getString(R.string.battery_format, level)
                binding.batteryProgress.progress = level
            }
        }

        // Initial battery reading
        val batteryLevel = device.batteryLevel
        binding.tvBattery.text = getString(R.string.battery_format, batteryLevel)
        binding.batteryProgress.progress = batteryLevel
    }

    private fun onGestureReceived(gestureType: GestureType) {
        gestureCount++
        lastGesture = gestureType

        // Update gesture display
        binding.tvGestureName.text = gestureType.name
        binding.tvGestureCount.text = getString(R.string.gesture_count_format, gestureCount)

        // Update gesture icons
        resetGestureIcons()
        when (gestureType) {
            GestureType.Mid_Tap -> {
                binding.ivMidTap.setColorFilter(ContextCompat.getColor(this, R.color.mudra_blue))
            }
            GestureType.Index_Tap -> {
                binding.ivIndexTap.setColorFilter(ContextCompat.getColor(this, R.color.mudra_blue))
            }
            GestureType.Thumb -> {
                binding.ivThumbTap.setColorFilter(ContextCompat.getColor(this, R.color.mudra_blue))
            }
            GestureType.Twist, GestureType.Double_Twist -> {
                binding.ivTwist.setColorFilter(ContextCompat.getColor(this, R.color.mudra_blue))
            }
            else -> { /* None or other */ }
        }

        // Flash the gesture card
        binding.cardGesture.setCardBackgroundColor(
            ContextCompat.getColor(this, R.color.mudra_blue_light)
        )
        binding.cardGesture.postDelayed({
            binding.cardGesture.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.card_background)
            )
        }, 300)
    }

    private fun resetGestureIcons() {
        val grey = ContextCompat.getColor(this, R.color.icon_grey)
        binding.ivMidTap.setColorFilter(grey)
        binding.ivIndexTap.setColorFilter(grey)
        binding.ivThumbTap.setColorFilter(grey)
        binding.ivTwist.setColorFilter(grey)
    }

    private fun updateStatus(status: String) {
        binding.tvConnectionStatus.text = getString(R.string.status_format, status)
    }

    override fun onResume() {
        super.onResume()
        binding.glSurfaceView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.glSurfaceView.onPause()
    }
}
