package com.example.headphones

import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

private const val PREFS_NAME = "headphones_prefs"
private const val PREFS_KEY_MONITORED = "monitored_devices"

/**
 * Handles all MethodChannel calls from Dart.
 *
 * Methods exposed:
 *   getDevices              → List<Map<String,Any>>
 *   setDeviceMonitored      → void  (args: address: String, monitored: Boolean)
 *   startService            → void
 *   stopService             → void
 *   hasOverlayPermission    → Boolean
 *   requestOverlayPermission→ void
 */
class BluetoothPlugin(private val context: Context) {

    fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "getDevices"               -> getDevices(result)
            "setDeviceMonitored"       -> setDeviceMonitored(call, result)
            "startService"             -> startService(result)
            "stopService"              -> stopService(result)
            "hasOverlayPermission"     -> hasOverlayPermission(result)
            "requestOverlayPermission" -> requestOverlayPermission(result)
            else                       -> result.notImplemented()
        }
    }

    // -------------------------------------------------------------------------
    // getDevices
    // -------------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    private fun getDevices(result: MethodChannel.Result) {
        try {
            val bluetoothManager =
                context.getSystemService(BluetoothManager::class.java)
                    ?: return result.success(emptyList<Any>())

            val adapter = bluetoothManager.adapter
                ?: return result.success(emptyList<Any>())

            if (!adapter.isEnabled) {
                return result.error("BT_DISABLED", "Bluetooth is disabled", null)
            }

            // Collect all devices currently connected over A2DP or HSP/HFP
            val connectedA2dp = try {
                bluetoothManager.getConnectedDevices(BluetoothProfile.A2DP)
            } catch (_: Exception) { emptyList() }
            val connectedHsp = try {
                bluetoothManager.getConnectedDevices(BluetoothProfile.HEADSET)
            } catch (_: Exception) { emptyList() }
            val connectedAddresses =
                (connectedA2dp + connectedHsp).map { it.address }.toSet()

            // Load the set of addresses the user has chosen to monitor
            val monitored = getMonitoredDevices()

            val devices = adapter.bondedDevices
                .filter { device ->
                    // Skip the "LE_" duplicate entries that some vendors expose
                    device.name?.startsWith("LE_", ignoreCase = true) != true
                }
                .map { device ->
                    mapOf(
                        "name"        to (device.name ?: "Unknown"),
                        "address"     to device.address,
                        "type"        to classifyDevice(device),
                        "isConnected" to connectedAddresses.contains(device.address),
                        "isMonitored" to monitored.contains(device.address),
                    )
                }

            result.success(devices)
        } catch (e: Exception) {
            result.error("GET_DEVICES_ERROR", e.message, null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun classifyDevice(device: BluetoothDevice): String {
        val cls = device.bluetoothClass ?: return "UNKNOWN"
        return when (cls.majorDeviceClass) {
            BluetoothClass.Device.Major.AUDIO_VIDEO -> "AUDIO"
            BluetoothClass.Device.Major.PHONE       -> "PHONE"
            BluetoothClass.Device.Major.COMPUTER    -> "COMPUTER"
            BluetoothClass.Device.Major.WEARABLE    -> "WEARABLE"
            else                                    -> "UNKNOWN"
        }
    }

    // -------------------------------------------------------------------------
    // setDeviceMonitored
    // -------------------------------------------------------------------------

    private fun setDeviceMonitored(call: MethodCall, result: MethodChannel.Result) {
        val address  = call.argument<String>("address")  ?: return result.error("BAD_ARGS", "Missing address",  null)
        val monitored = call.argument<Boolean>("monitored") ?: return result.error("BAD_ARGS", "Missing monitored", null)

        val current = getMonitoredDevices().toMutableSet()
        if (monitored) current.add(address) else current.remove(address)
        saveMonitoredDevices(current)
        result.success(null)
    }

    // -------------------------------------------------------------------------
    // Service control
    // -------------------------------------------------------------------------

    private fun startService(result: MethodChannel.Result) {
        val intent = Intent(context, BluetoothMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        result.success(null)
    }

    private fun stopService(result: MethodChannel.Result) {
        context.stopService(Intent(context, BluetoothMonitorService::class.java))
        result.success(null)
    }

    // -------------------------------------------------------------------------
    // Overlay permission
    // -------------------------------------------------------------------------

    private fun hasOverlayPermission(result: MethodChannel.Result) {
        result.success(Settings.canDrawOverlays(context))
    }

    private fun requestOverlayPermission(result: MethodChannel.Result) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        result.success(null)
    }

    // -------------------------------------------------------------------------
    // SharedPreferences helpers
    // -------------------------------------------------------------------------

    private fun getMonitoredDevices(): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(PREFS_KEY_MONITORED, emptySet()) ?: emptySet()
    }

    private fun saveMonitoredDevices(addresses: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(PREFS_KEY_MONITORED, addresses)
            .apply()
    }
}
