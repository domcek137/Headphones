package com.example.headphones

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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

        // Make it look like a floating dark popup
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val params = window.attributes
        params.gravity = Gravity.BOTTOM
        params.y = 100
        params.width = WindowManager.LayoutParams.MATCH_PARENT
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        window.attributes = params

        val deviceName = intent.getStringExtra("device_name") ?: "WF-1000XM5"
        val deviceAddress = intent.getStringExtra("device_address")

        findViewById<TextView>(R.id.deviceName).text = deviceName

        updateBatteryInfo(deviceAddress)

        // Dismiss on click anywhere
        findViewById<View>(android.R.id.content).setOnClickListener { finish() }

        // Auto-close after 8 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing) finish()
        }, 8000)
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

        // Use reflection to access hidden getMetadata API for Fast Pair battery data
        try {
            val getMetadataMethod = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            
            // Keys for Sony/FastPair: 6=Left, 7=Right, 8=Case
            val leftData = getMetadataMethod.invoke(device, 6) as? ByteArray
            val rightData = getMetadataMethod.invoke(device, 7) as? ByteArray
            val caseData = getMetadataMethod.invoke(device, 8) as? ByteArray

            leftData?.let { if (it.isNotEmpty()) left = it[0].toInt() }
            rightData?.let { if (it.isNotEmpty()) right = it[0].toInt() }
            caseData?.let { if (it.isNotEmpty()) case = it[0].toInt() }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Fallback: If metadata is missing, use standard aggregate level for buds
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
        statusText.text = if (left != -1 || case != -1) "Connected" else "Connected • Syncing..."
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
            progressBar.alpha = 0.3f
        }
    }
}
