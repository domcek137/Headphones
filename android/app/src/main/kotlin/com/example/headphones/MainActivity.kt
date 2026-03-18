package com.example.headphones

import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

/**
 * Flutter entry-point activity.
 *
 * Sets up the [MethodChannel] that allows Dart code to call native Bluetooth
 * operations via [BluetoothPlugin].
 */
class MainActivity : FlutterActivity() {

    companion object {
        const val CHANNEL = "headphones/bluetooth"
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        val plugin = BluetoothPlugin(this)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
            .setMethodCallHandler { call, result ->
                plugin.onMethodCall(call, result)
            }
    }
}
