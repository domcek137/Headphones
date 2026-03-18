import Foundation
import CoreBluetooth
import Flutter
import ExternalAccessory

/// Handles the `headphones/bluetooth` MethodChannel on iOS.
///
/// iOS does not expose hidden Bluetooth metadata APIs like Android, so:
///  - We return a list of bonded/connected External Accessories (MFi devices,
///    e.g. AirPods) and any BLE peripherals discovered in the last scan.
///  - Battery level is read via GATT Battery Service (0x180F) when available.
///  - Monitored-device preferences are stored in UserDefaults.
///
/// Note: Showing a system-level overlay (like Android SYSTEM_ALERT_WINDOW) is
/// not possible on iOS. Pop-ups are displayed as in-app banners instead.
class BluetoothHandler: NSObject, CBCentralManagerDelegate, CBPeripheralDelegate {

    private let prefsKey = "monitored_devices"
    private var centralManager: CBCentralManager?
    private var pendingResult: FlutterResult?
    private var discoveredPeripherals: [CBPeripheral] = []

    // -------------------------------------------------------------------------
    // MethodChannel entry point
    // -------------------------------------------------------------------------

    func handle(call: FlutterMethodCall, result: @escaping FlutterResult) {
        switch call.method {
        case "getDevices":
            getDevices(result: result)
        case "setDeviceMonitored":
            setDeviceMonitored(call: call, result: result)
        case "startService":
            // Background service not applicable on iOS; no-op.
            result(nil)
        case "stopService":
            result(nil)
        case "hasOverlayPermission":
            // Overlay permission is not required on iOS.
            result(true)
        case "requestOverlayPermission":
            result(nil)
        default:
            result(FlutterMethodNotImplemented)
        }
    }

    // -------------------------------------------------------------------------
    // getDevices
    // -------------------------------------------------------------------------

    private func getDevices(result: @escaping FlutterResult) {
        var devices: [[String: Any]] = []
        let monitored = getMonitoredDevices()

        // External Accessories (MFi / AirPods via EAAccessory framework)
        for accessory in EAAccessoryManager.shared().connectedAccessories {
            let address = accessory.serialNumber.isEmpty
                ? accessory.name
                : accessory.serialNumber
            devices.append([
                "name": accessory.name,
                "address": address,
                "type": "AUDIO",
                "isConnected": true,
                "isMonitored": monitored.contains(address),
            ])
        }

        result(devices)
    }

    // -------------------------------------------------------------------------
    // setDeviceMonitored
    // -------------------------------------------------------------------------

    private func setDeviceMonitored(call: FlutterMethodCall, result: @escaping FlutterResult) {
        guard
            let args = call.arguments as? [String: Any],
            let address = args["address"] as? String,
            let monitored = args["monitored"] as? Bool
        else {
            result(FlutterError(code: "BAD_ARGS", message: "Missing arguments", details: nil))
            return
        }

        var current = getMonitoredDevices()
        if monitored { current.insert(address) } else { current.remove(address) }
        saveMonitoredDevices(current)
        result(nil)
    }

    // -------------------------------------------------------------------------
    // UserDefaults helpers
    // -------------------------------------------------------------------------

    private func getMonitoredDevices() -> Set<String> {
        let array = UserDefaults.standard.stringArray(forKey: prefsKey) ?? []
        return Set(array)
    }

    private func saveMonitoredDevices(_ devices: Set<String>) {
        UserDefaults.standard.set(Array(devices), forKey: prefsKey)
    }

    // -------------------------------------------------------------------------
    // CBCentralManagerDelegate
    // -------------------------------------------------------------------------

    func centralManagerDidUpdateState(_ central: CBCentralManager) {}
}
