package com.example.headphones

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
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

    private val handler = Handler(Looper.getMainLooper())
    private var deviceName: String? = null
    private var pollCount = 0
    
    // Memory to prevent stale overwrites
    private var finalLeft = -1
    private var finalRight = -1
    private var finalCase = -1
    private var caseSourcePriority = -1 // 0: None, 1: Classic, 2: LE, 3: Charging

    private val metadataReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            tryFetchAllBatteryData()
        }
    }

    @SuppressLint("SetTextI18n", "MissingPermission")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_battery_popup)

        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        val params = window.attributes
        params.gravity = Gravity.BOTTOM
        params.y = 100
        params.width = WindowManager.LayoutParams.MATCH_PARENT
        params.height = WindowManager.LayoutParams.WRAP_CONTENT
        window.attributes = params

        deviceName = intent.getStringExtra("device_name") ?: "WF-1000XM5"
        findViewById<TextView>(R.id.deviceName).text = deviceName

        val filter = IntentFilter("android.bluetooth.device.action.METADATA_CHANGED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(metadataReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(metadataReceiver, filter)
        }

        startBatteryPolling()

        findViewById<View>(android.R.id.content).setOnClickListener { finish() }
        handler.postDelayed({ if (!isFinishing) finish() }, 15000)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(metadataReceiver) } catch (e: Exception) {}
        handler.removeCallbacksAndMessages(null)
    }

    private fun startBatteryPolling() {
        val runnable = object : Runnable {
            override fun run() {
                if (isFinishing || pollCount > 30) return 
                tryFetchAllBatteryData()
                pollCount++
                handler.postDelayed(this, 500)
            }
        }
        handler.postDelayed(runnable, 200)
    }

    @SuppressLint("MissingPermission")
    private fun tryFetchAllBatteryData() {
        val bluetoothManager = getSystemService(BluetoothManager::class.java) ?: return
        val adapter = bluetoothManager.adapter ?: return
        
        val searchPattern = deviceName?.removePrefix("LE_")?.trim() ?: "WF-1000XM5"
        val bondedDevices = adapter.bondedDevices.filter { 
            it.name != null && it.name.contains(searchPattern, ignoreCase = true)
        }

        // Process LE devices LAST so they overwrite Classic (Stale) data
        val sortedDevices = bondedDevices.sortedBy { it.name?.startsWith("LE_") == true }

        for (device in sortedDevices) {
            val isLeNode = device.name?.startsWith("LE_", ignoreCase = true) == true
            try {
                val getMetadata = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
                
                // Deep scan keys 0-50
                for (key in 0..50) {
                    val data = getMetadata.invoke(device, key) as? ByteArray
                    if (data != null && data.isNotEmpty()) {
                        val raw = data[0].toInt() and 0xFF
                        var percentage = raw and 0x7F
                        val isCharging = (raw and 0x80) != 0
                        
                        // Try string parsing fallback
                        try {
                            val str = String(data).trim()
                            val strInt = str.toIntOrNull()
                            if (strInt != null && strInt in 0..100) percentage = strInt
                        } catch (e: Exception) {}

                        if (percentage in 0..100 && percentage != 127) {
                            val currentPriority = when {
                                isCharging -> 3
                                isLeNode -> 2
                                else -> 1
                            }

                            // Mapping logic for Sony component slots
                            when {
                                (key >= 10 && key % 3 == 0) || key == 8 || key == 12 || key == 15 || key == 18 || key == 21 -> {
                                    // CASE SLOT
                                    if (currentPriority >= caseSourcePriority || finalCase == -1) {
                                        finalCase = percentage
                                        caseSourcePriority = currentPriority
                                    }
                                }
                                (key >= 10 && key % 3 == 1) || key == 6 || key == 10 || key == 13 || key == 16 -> {
                                    // LEFT SLOT
                                    if (finalLeft == -1 || currentPriority >= 2) finalLeft = percentage
                                }
                                (key >= 10 && key % 3 == 2) || key == 7 || key == 11 || key == 14 || key == 17 -> {
                                    // RIGHT SLOT
                                    if (finalRight == -1 || currentPriority >= 2) finalRight = percentage
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {}
        }

        updateUI(R.id.leftBattery, R.id.progressLeft, finalLeft)
        updateUI(R.id.rightBattery, R.id.progressRight, finalRight)
        updateUI(R.id.caseBattery, R.id.progressCase, finalCase)
    }

    private fun updateUI(textId: Int, progressId: Int, level: Int) {
        val textView = findViewById<TextView>(textId)
        val progressBar = findViewById<ProgressBar>(progressId)
        
        if (level in 0..100) {
            textView.text = "$level%"
            progressBar.progress = level
            progressBar.alpha = 1.0f
        } else if (textView.text == "--") {
            progressBar.alpha = 0.15f
        }
    }
}
