package com.example.headphones

import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

class BluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        
        if (Intent.ACTION_BOOT_COMPLETED == action) {
            val serviceIntent = Intent(context, BluetoothMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            return
        }

        if (BluetoothDevice.ACTION_ACL_CONNECTED == action) {
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            
            if (device == null) return

            val deviceName = device.name ?: "Unknown"
            
            // Sony headphones specific: Skip the "LE_" prefixed device to avoid duplicate popups
            if (deviceName.startsWith("LE_", ignoreCase = true)) {
                Log.d("BluetoothReceiver", "Skipping LE-link device: $deviceName")
                return
            }

            // Filter for Audio devices
            val bluetoothClass = device.bluetoothClass
            val isAudio = bluetoothClass?.let {
                it.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
            } ?: false

            if (!isAudio) {
                Log.d("BluetoothReceiver", "Skipping non-audio device: $deviceName")
                return
            }

            Log.d("BluetoothReceiver", "Triggering popup for: $deviceName")

            // Delay a bit to allow battery level to be updated/fetched by the system
            Handler(Looper.getMainLooper()).postDelayed({
                val popupIntent = Intent(context, BatteryPopupActivity::class.java).apply {
                    putExtra("device_name", deviceName)
                    putExtra("device_address", device.address)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                context.startActivity(popupIntent)
            }, 2500)
        }
    }
}
