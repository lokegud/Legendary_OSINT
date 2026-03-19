package com.mudralink.app.connection

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.mudralink.app.R
import com.mudralink.app.databinding.ActivityConnectBinding
import com.mudralink.app.home.MainActivity
import mudraAndroidSDK.enums.LoggingSeverity
import mudraAndroidSDK.model.Mudra
import mudraAndroidSDK.model.MudraDevice

class ConnectActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "ConnectActivity"
        private const val SCAN_RETRY_DELAY = 5000L
        private const val PERMISSION_REQUEST_CODE = 100
    }

    private lateinit var binding: ActivityConnectBinding
    private lateinit var deviceAdapter: DeviceAdapter
    private val handler = Handler(Looper.getMainLooper())
    private var isScanning = false

    // Permission launcher for Android 12+
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            initMudra()
        } else {
            Toast.makeText(this, "Bluetooth permissions are required", Toast.LENGTH_LONG).show()
        }
    }

    // Bluetooth enable launcher
    private val bluetoothEnableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            startScan()
        } else {
            showStatus("Bluetooth is required to connect to Mudra", isError = true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConnectBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        requestPermissions()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        try {
            Mudra.getInstance().stopScan()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping scan: ${e.message}")
        }
    }

    private fun setupUI() {
        // Setup RecyclerView
        deviceAdapter = DeviceAdapter { device ->
            connectToDevice(device)
        }
        binding.recyclerDevices.apply {
            layoutManager = LinearLayoutManager(this@ConnectActivity)
            adapter = deviceAdapter
        }

        // Scan button
        binding.btnScan.setOnClickListener {
            if (isScanning) {
                stopScan()
            } else {
                startScan()
            }
        }

        // Refresh
        binding.swipeRefresh.setOnRefreshListener {
            deviceAdapter.clearDevices()
            startScan()
            binding.swipeRefresh.isRefreshing = false
        }

        showStatus("Initializing...", isError = false)
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            permissions.add(Manifest.permission.BLUETOOTH)
            permissions.add(Manifest.permission.BLUETOOTH_ADMIN)
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        val notGranted = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isEmpty()) {
            initMudra()
        } else {
            permissionLauncher.launch(notGranted.toTypedArray())
        }
    }

    private fun initMudra() {
        try {
            Mudra.getInstance().requestAccessPermissions(this)
            Mudra.getInstance().setCoreLoggingSeverity(LoggingSeverity.Error)

            // Get license from cloud
            showStatus("Authenticating with Mudra Cloud...", isError = false)
            Mudra.getInstance().getLicenseForEmailFromCloud(
                getMudraEmail()
            ) { success, errorResult ->
                runOnUiThread {
                    if (success) {
                        Log.d(TAG, "Mudra licenses set successfully")
                        showStatus("Ready to scan", isError = false)
                        startScan()
                    } else {
                        Log.w(TAG, "License error: $errorResult")
                        showStatus("License: $errorResult\nScanning anyway...", isError = true)
                        startScan()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing Mudra: ${e.message}")
            showStatus("SDK init error: ${e.message}", isError = true)
        }
    }

    private fun getMudraEmail(): String {
        val prefs = getSharedPreferences("mudra_prefs", MODE_PRIVATE)
        return prefs.getString("mudra_email", "") ?: ""
    }

    private fun ensureBluetoothEnabled(): Boolean {
        val bluetoothManager = getSystemService(BluetoothManager::class.java)
        val adapter = bluetoothManager?.adapter
        if (adapter == null) {
            showStatus("Bluetooth not available on this device", isError = true)
            return false
        }
        if (!adapter.isEnabled) {
            bluetoothEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return false
        }
        return true
    }

    private fun startScan() {
        if (!ensureBluetoothEnabled()) return

        isScanning = true
        binding.btnScan.text = getString(R.string.stop_scan)
        binding.progressScanning.visibility = View.VISIBLE
        showStatus("Scanning for Mudra devices...", isError = false)

        try {
            // Add bonded devices first
            val bonded = Mudra.getInstance().getBondedDevices(this)
            if (bonded.isNotEmpty()) {
                deviceAdapter.updateDevices(bonded)
            }

            // Start BLE scan
            Mudra.getInstance().scan(this) { devices ->
                runOnUiThread {
                    deviceAdapter.updateDevices(devices)
                    if (devices.isNotEmpty()) {
                        showStatus("Found ${deviceAdapter.itemCount} device(s)", isError = false)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Scan error: ${e.message}")
            showStatus("Scan error: ${e.message}", isError = true)
            isScanning = false
            binding.btnScan.text = getString(R.string.scan_devices)
            binding.progressScanning.visibility = View.GONE
        }
    }

    private fun stopScan() {
        isScanning = false
        binding.btnScan.text = getString(R.string.scan_devices)
        binding.progressScanning.visibility = View.GONE
        try {
            Mudra.getInstance().stopScan()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping scan: ${e.message}")
        }
    }

    private fun connectToDevice(device: MudraDevice) {
        stopScan()
        showStatus("Connecting to ${device.bluetoothDeviceName}...", isError = false)
        binding.progressScanning.visibility = View.VISIBLE

        try {
            device.connectDevice(this)
            device.setOnDeviceStatusChanged { isConnected ->
                runOnUiThread {
                    if (isConnected) {
                        showStatus("Connected!", isError = false)
                        navigateToMain()
                    } else {
                        showStatus("Disconnected. Tap a device to retry.", isError = true)
                        binding.progressScanning.visibility = View.GONE
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Connection error: ${e.message}")
            showStatus("Connection failed: ${e.message}", isError = true)
            binding.progressScanning.visibility = View.GONE
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
    }

    private fun showStatus(message: String, isError: Boolean) {
        binding.tvStatus.text = message
        binding.tvStatus.setTextColor(
            ContextCompat.getColor(
                this,
                if (isError) R.color.error_red else R.color.text_secondary
            )
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                initMudra()
            }
        }
    }
}
