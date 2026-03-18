import 'package:flutter/material.dart';
import '../models/bt_device.dart';

/// A single row in the device list.
///
/// Shows the device name, type badge, connection indicator, and a toggle
/// switch that controls whether battery pop-ups are enabled for the device.
class DeviceTile extends StatelessWidget {
  final BtDevice device;

  /// Called when the user flips the monitoring toggle.
  final ValueChanged<bool> onMonitorToggled;

  const DeviceTile({
    super.key,
    required this.device,
    required this.onMonitorToggled,
  });

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Card(
      margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
      child: ListTile(
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
        leading: _DeviceIcon(type: device.type, isConnected: device.isConnected),
        title: Text(
          device.name,
          style: theme.textTheme.titleMedium
              ?.copyWith(fontWeight: FontWeight.w600),
        ),
        subtitle: _buildSubtitle(context),
        trailing: Switch(
          value: device.isMonitored,
          onChanged: onMonitorToggled,
          activeColor: const Color(0xFF00E676),
        ),
      ),
    );
  }

  Widget _buildSubtitle(BuildContext context) {
    return Row(
      children: [
        _TypeChip(type: device.type),
        const SizedBox(width: 8),
        Icon(
          device.isConnected ? Icons.bluetooth_connected : Icons.bluetooth_disabled,
          size: 14,
          color: device.isConnected
              ? const Color(0xFF00E676)
              : Colors.grey.shade600,
        ),
        const SizedBox(width: 4),
        Text(
          device.isConnected ? 'Connected' : 'Not connected',
          style: TextStyle(
            fontSize: 12,
            color: device.isConnected
                ? const Color(0xFF00E676)
                : Colors.grey.shade600,
          ),
        ),
      ],
    );
  }
}

class _DeviceIcon extends StatelessWidget {
  final String type;
  final bool isConnected;

  const _DeviceIcon({required this.type, required this.isConnected});

  @override
  Widget build(BuildContext context) {
    IconData icon;
    switch (type) {
      case 'AUDIO':
        icon = Icons.headphones;
        break;
      case 'PHONE':
        icon = Icons.smartphone;
        break;
      case 'COMPUTER':
        icon = Icons.computer;
        break;
      case 'WEARABLE':
        icon = Icons.watch;
        break;
      default:
        icon = Icons.bluetooth;
    }

    return Container(
      width: 48,
      height: 48,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: isConnected
            ? const Color(0xFF00E676).withAlpha(26)
            : Colors.grey.withAlpha(26),
      ),
      child: Icon(
        icon,
        color: isConnected ? const Color(0xFF00E676) : Colors.grey.shade600,
        size: 24,
      ),
    );
  }
}

class _TypeChip extends StatelessWidget {
  final String type;

  const _TypeChip({required this.type});

  @override
  Widget build(BuildContext context) {
    final label = _label(type);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: Colors.grey.shade800,
        borderRadius: BorderRadius.circular(6),
      ),
      child: Text(
        label,
        style: const TextStyle(fontSize: 10, color: Colors.white70),
      ),
    );
  }

  String _label(String type) {
    switch (type) {
      case 'AUDIO':
        return 'Audio';
      case 'PHONE':
        return 'Phone';
      case 'COMPUTER':
        return 'Computer';
      case 'WEARABLE':
        return 'Wearable';
      default:
        return 'Device';
    }
  }
}
