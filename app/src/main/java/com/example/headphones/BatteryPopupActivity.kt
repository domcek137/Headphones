package com.example.headphones

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class BatteryPopupActivity : AppCompatActivity() {

    @SuppressLint("SetTextI18n", "MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battery_popup)

        // Floating dark popup style
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val params = window.attributes
        params.gravity = Gravity.BOTTOM
        params.y = 150 // Slightly higher from bottom
        params.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        window.attributes = params

        val deviceName = intent.getStringExtra("device_name") ?: "WF-1000XM5"
        val deviceAddress = intent.getStringExtra("device_address")

        findViewById<TextView>(R.id.deviceName).text = deviceName

        updateBatteryInfo(deviceAddress)

        findViewById<View>(android.R.id.content).setOnClickListener { finish() }

        // Stay visible for 10 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing) finish()
        }, 10000)
    }

    @SuppressLint("MissingPermission")
    private fun updateBatteryInfo(address: String?) {
        if (address == null) return
        
        val bluetoothManager = getSystemService(BluetoothManager::class.java)
        val adapter = bluetoothManager.adapter
        val device = adapter.getRemoteDevice(address)

        var left = -1
        var right = -1
        var case = -1

        // Access Fast Pair Metadata (Keys 10, 11, 12 for Battery)
        try {
            val getMetadataMethod = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            
            // Standard Fast Pair Metadata IDs:
            // 10: METADATA_UNTETHERED_LEFT_BATTERY
            // 11: METADATA_UNTETHERED_RIGHT_BATTERY
            // 12: METADATA_UNTETHERED_CASE_BATTERY
            val leftData = getMetadataMethod.invoke(device, 10) as? ByteArray
            val rightData = getMetadataMethod.invoke(device, 11) as? ByteArray
            val caseData = getMetadataMethod.invoke(device, 12) as? ByteArray

            leftData?.let { if (it.isNotEmpty()) left = it[0].toInt() and 0xFF }
            rightData?.let { if (it.isNotEmpty()) right = it[0].toInt() and 0xFF }
            caseData?.let { if (it.isNotEmpty()) case = it[0].toInt() and 0xFF }
            
            // Some devices use 0x7F (127) for "unknown" or "not connected"
            if (left > 100) left = -1
            if (right > 100) right = -1
            if (case > 100) case = -1
            
            Log.d("BatteryPopup", "Metadata Battery: L:$left, R:$right, C:$case")
        } catch (e: Exception) {
            Log.e("BatteryPopup", "Failed to fetch metadata", e)
        }

        // Fallback: Use aggregate battery level for buds if individual ones are missing
        if (left == -1 && right == -1) {
            try {
                val getBatteryLevel = device.javaClass.getMethod("getBatteryLevel")
                val level = getBatteryLevel.invoke(device) as Int
                if (level != -1) {
                    left = level
                    right = level
                }
            } catch (e: Exception) {}
        }

        applyToUI(R.id.leftBattery, R.id.progressLeft, left)
        applyToUI(R.id.rightBattery, R.id.progressRight, right)
        applyToUI(R.id.caseBattery, R.id.progressCase, case)
        
        val statusText = findViewById<TextView>(R.id.statusText)
        statusText.text = if (left != -1 || case != -1) "Connected" else "Connecting to buds..."
    }

    private fun applyToUI(textId: Int, progressId: Int, level: Int) {
        val textView = findViewById<TextView>(textId)
        val progressBar = findViewById<ProgressBar>(progressId)
        
        if (level in 0..100) {
            textView.text = "$level%"
            progressBar.progress = level
            progressBar.alpha = 1.0f
        } else {
            textView.text = "--"
            progressBar.progress = 0
            progressBar.alpha = 0.2f // Dimm the circle if no data
        }
    }
}
