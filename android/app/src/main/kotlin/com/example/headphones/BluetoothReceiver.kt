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

private const val TAG = "BluetoothReceiver"
private const val PREFS_NAME = "headphones_prefs"
private const val PREFS_KEY_MONITORED = "monitored_devices"

/**
 * Listens for:
 *   - [BluetoothDevice.ACTION_ACL_CONNECTED] – shows a battery pop-up for the
 *     device **if** the user has toggled monitoring on for it.
 *   - [Intent.ACTION_BOOT_COMPLETED] – re-starts the background service after
 *     the device reboots.
 */
class BluetoothReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED  -> handleBoot(context)
            BluetoothDevice.ACTION_ACL_CONNECTED -> handleConnected(context, intent)
        }
    }

    private fun handleBoot(context: Context) {
        val serviceIntent = Intent(context, BluetoothMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }

    private fun handleConnected(context: Context, intent: Intent) {
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        if (device == null) return

        val deviceName = device.name ?: "Unknown"

        // Skip the LE_ companion entry that Sony and similar vendors expose
        if (deviceName.startsWith("LE_", ignoreCase = true)) {
            Log.d(TAG, "Skipping LE-link device: $deviceName")
            return
        }

        // Only show pop-ups for audio devices
        val isAudio = device.bluetoothClass?.let {
            it.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
        } ?: false

        if (!isAudio) {
            Log.d(TAG, "Skipping non-audio device: $deviceName")
            return
        }

        // Check whether the user has enabled monitoring for this specific device
        val monitoredAddresses = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(PREFS_KEY_MONITORED, emptySet()) ?: emptySet()

        if (!monitoredAddresses.contains(device.address)) {
            Log.d(TAG, "Monitoring not enabled for $deviceName (${device.address})")
            return
        }

        Log.d(TAG, "Triggering battery pop-up for: $deviceName")

        // Small delay so the system has time to populate battery metadata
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
