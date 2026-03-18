import 'package:flutter/services.dart';
import '../models/bt_device.dart';

/// Thin wrapper around the native MethodChannel exposed by
/// [MainActivity] on Android and [AppDelegate] on iOS.
///
/// Channel name: `headphones/bluetooth`
class BluetoothChannel {
  static const _channel = MethodChannel('headphones/bluetooth');

  /// Returns all bonded / paired Bluetooth devices together with their
  /// current connection state and the user's monitoring preference.
  static Future<List<BtDevice>> getDevices() async {
    final List<dynamic> raw =
        await _channel.invokeMethod('getDevices') as List<dynamic>;
    return raw
        .map((e) => BtDevice.fromMap(Map<String, dynamic>.from(e as Map)))
        .toList();
  }

  /// Persists whether [address] should trigger battery pop-ups.
  static Future<void> setDeviceMonitored(
      String address, bool monitored) async {
    await _channel.invokeMethod('setDeviceMonitored', {
      'address': address,
      'monitored': monitored,
    });
  }

  /// Starts (or restarts) the background Bluetooth-monitor service.
  static Future<void> startService() async {
    await _channel.invokeMethod('startService');
  }

  /// Stops the background monitor service.
  static Future<void> stopService() async {
    await _channel.invokeMethod('stopService');
  }

  /// Returns `true` if the app has the "draw over other apps" overlay
  /// permission (Android only; always `true` on iOS).
  static Future<bool> hasOverlayPermission() async {
    final result =
        await _channel.invokeMethod('hasOverlayPermission') as bool?;
    return result ?? true;
  }

  /// Opens the system screen to grant overlay / draw-over-apps permission.
  static Future<void> requestOverlayPermission() async {
    await _channel.invokeMethod('requestOverlayPermission');
  }
}
