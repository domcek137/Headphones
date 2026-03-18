/// Represents a paired/bonded Bluetooth device and whether the user wants
/// battery-level pop-ups for it.
class BtDevice {
  final String name;
  final String address;

  /// Broad category such as "AUDIO", "PHONE", "COMPUTER", "UNKNOWN".
  final String type;

  /// Whether the device is currently connected (active BT link).
  final bool isConnected;

  /// Whether the user has toggled battery-popup monitoring on for this device.
  final bool isMonitored;

  const BtDevice({
    required this.name,
    required this.address,
    required this.type,
    required this.isConnected,
    this.isMonitored = false,
  });

  factory BtDevice.fromMap(Map<String, dynamic> map) {
    return BtDevice(
      name: (map['name'] as String?) ?? 'Unknown',
      address: (map['address'] as String?) ?? '',
      type: (map['type'] as String?) ?? 'UNKNOWN',
      isConnected: (map['isConnected'] as bool?) ?? false,
      isMonitored: (map['isMonitored'] as bool?) ?? false,
    );
  }

  BtDevice copyWith({
    String? name,
    String? address,
    String? type,
    bool? isConnected,
    bool? isMonitored,
  }) {
    return BtDevice(
      name: name ?? this.name,
      address: address ?? this.address,
      type: type ?? this.type,
      isConnected: isConnected ?? this.isConnected,
      isMonitored: isMonitored ?? this.isMonitored,
    );
  }

  Map<String, dynamic> toMap() => {
        'name': name,
        'address': address,
        'type': type,
        'isConnected': isConnected,
        'isMonitored': isMonitored,
      };

  @override
  String toString() =>
      'BtDevice(name: $name, address: $address, connected: $isConnected, monitored: $isMonitored)';
}
