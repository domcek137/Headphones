import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:permission_handler/permission_handler.dart';

import '../models/bt_device.dart';
import '../services/bluetooth_channel.dart';
import '../widgets/device_tile.dart';

/// Main screen: shows all bonded Bluetooth devices and lets the user toggle
/// battery-level pop-ups for each one.
class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  List<BtDevice> _devices = [];
  bool _loading = true;
  String? _errorMessage;
  bool _overlayGranted = true;
  bool _serviceRunning = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _bootstrap();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  /// Called when the app comes back to the foreground (e.g. after the user
  /// grants the overlay permission in system settings).
  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _bootstrap();
    }
  }

  // -------------------------------------------------------------------------
  // Initialisation
  // -------------------------------------------------------------------------

  Future<void> _bootstrap() async {
    await _requestPermissions();
    await _checkOverlayPermission();
    await _loadDevices();
    if (!_serviceRunning) {
      await _startService();
    }
  }

  Future<void> _requestPermissions() async {
    if (Platform.isAndroid) {
      final statuses = await [
        Permission.bluetooth,
        Permission.bluetoothConnect,
        Permission.bluetoothScan,
        Permission.notification,
      ].request();

      final denied = statuses.values
          .any((s) => s == PermissionStatus.permanentlyDenied);
      if (denied && mounted) {
        _showPermissionDialog();
      }
    } else if (Platform.isIOS) {
      await Permission.bluetooth.request();
    }
  }

  Future<void> _checkOverlayPermission() async {
    if (!Platform.isAndroid) return;
    final granted = await BluetoothChannel.hasOverlayPermission();
    if (mounted) {
      setState(() => _overlayGranted = granted);
    }
  }

  Future<void> _loadDevices() async {
    if (!mounted) return;
    setState(() {
      _loading = true;
      _errorMessage = null;
    });

    try {
      final devices = await BluetoothChannel.getDevices();
      if (mounted) {
        setState(() {
          _devices = devices;
          _loading = false;
        });
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() {
          _errorMessage = e.message ?? 'Failed to load devices.';
          _loading = false;
        });
      }
    }
  }

  Future<void> _startService() async {
    try {
      await BluetoothChannel.startService();
      if (mounted) setState(() => _serviceRunning = true);
    } catch (_) {}
  }

  // -------------------------------------------------------------------------
  // User actions
  // -------------------------------------------------------------------------

  Future<void> _onToggleMonitor(BtDevice device, bool value) async {
    // Optimistic update — rebuild the list with a new immutable instance.
    setState(() {
      _devices = _devices.map((d) {
        return d.address == device.address ? d.copyWith(isMonitored: value) : d;
      }).toList();
    });
    try {
      await BluetoothChannel.setDeviceMonitored(device.address, value);
    } on PlatformException catch (e) {
      // Revert on error by flipping back.
      setState(() {
        _devices = _devices.map((d) {
          return d.address == device.address
              ? d.copyWith(isMonitored: !value)
              : d;
        }).toList();
      });
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(e.message ?? 'Could not update setting.')),
        );
      }
    }
  }

  Future<void> _onRequestOverlay() async {
    await BluetoothChannel.requestOverlayPermission();
    // Re-check after the user returns from the system screen
    await _checkOverlayPermission();
  }

  // -------------------------------------------------------------------------
  // UI helpers
  // -------------------------------------------------------------------------

  void _showPermissionDialog() {
    showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Permissions required'),
        content: const Text(
          'Bluetooth and notification permissions are required for battery '
          'pop-ups. Please grant them in Settings.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () {
              Navigator.pop(ctx);
              openAppSettings();
            },
            child: const Text('Open Settings'),
          ),
        ],
      ),
    );
  }

  // -------------------------------------------------------------------------
  // Build
  // -------------------------------------------------------------------------

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Headphones'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            tooltip: 'Refresh',
            onPressed: _loadDevices,
          ),
        ],
      ),
      body: Column(
        children: [
          if (!_overlayGranted && Platform.isAndroid)
            _OverlayBanner(onTap: _onRequestOverlay),
          Expanded(child: _buildBody()),
        ],
      ),
    );
  }

  Widget _buildBody() {
    if (_loading) {
      return const Center(child: CircularProgressIndicator());
    }

    if (_errorMessage != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(Icons.error_outline, size: 56, color: Colors.red),
              const SizedBox(height: 16),
              Text(
                _errorMessage!,
                textAlign: TextAlign.center,
                style: const TextStyle(color: Colors.red),
              ),
              const SizedBox(height: 16),
              ElevatedButton.icon(
                onPressed: _loadDevices,
                icon: const Icon(Icons.refresh),
                label: const Text('Retry'),
              ),
            ],
          ),
        ),
      );
    }

    if (_devices.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(32),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(Icons.bluetooth_searching,
                  size: 72, color: Colors.grey.shade600),
              const SizedBox(height: 16),
              Text(
                'No paired devices found.',
                style: TextStyle(fontSize: 18, color: Colors.grey.shade400),
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 8),
              Text(
                'Pair a Bluetooth device in system settings,\n'
                'then tap Refresh.',
                style: TextStyle(fontSize: 13, color: Colors.grey.shade600),
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: 24),
              OutlinedButton.icon(
                onPressed: _loadDevices,
                icon: const Icon(Icons.refresh),
                label: const Text('Refresh'),
              ),
            ],
          ),
        ),
      );
    }

    // Sort: connected devices first, then audio first within each group.
    final sorted = List<BtDevice>.from(_devices)
      ..sort((a, b) {
        final cmpConn = (b.isConnected ? 1 : 0) - (a.isConnected ? 1 : 0);
        if (cmpConn != 0) return cmpConn;
        final cmpAudio =
            (b.type == 'AUDIO' ? 1 : 0) - (a.type == 'AUDIO' ? 1 : 0);
        return cmpAudio;
      });

    return RefreshIndicator(
      onRefresh: _loadDevices,
      child: ListView.builder(
        padding: const EdgeInsets.only(top: 8, bottom: 24),
        itemCount: sorted.length + 1,
        itemBuilder: (ctx, i) {
          if (i == 0) return _buildHeader();
          final device = sorted[i - 1];
          return DeviceTile(
            device: device,
            onMonitorToggled: (v) => _onToggleMonitor(device, v),
          );
        },
      ),
    );
  }

  Widget _buildHeader() {
    final monitoredCount = _devices.where((d) => d.isMonitored).length;
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
      child: Row(
        children: [
          Text(
            '${_devices.length} device${_devices.length == 1 ? '' : 's'} paired',
            style: TextStyle(fontSize: 13, color: Colors.grey.shade500),
          ),
          const Spacer(),
          if (monitoredCount > 0)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
              decoration: BoxDecoration(
                color: const Color(0xFF00E676).withAlpha(38),
                borderRadius: BorderRadius.circular(12),
              ),
              child: Text(
                '$monitoredCount monitored',
                style: const TextStyle(
                    fontSize: 12,
                    color: Color(0xFF00E676),
                    fontWeight: FontWeight.w600),
              ),
            ),
        ],
      ),
    );
  }
}

/// A sticky banner shown at the top when the overlay permission is missing.
class _OverlayBanner extends StatelessWidget {
  final VoidCallback onTap;

  const _OverlayBanner({required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: const Color(0xFFFF9800),
      child: InkWell(
        onTap: onTap,
        child: const Padding(
          padding: EdgeInsets.symmetric(horizontal: 16, vertical: 10),
          child: Row(
            children: [
              Icon(Icons.warning_amber_rounded, color: Colors.black87, size: 20),
              SizedBox(width: 8),
              Expanded(
                child: Text(
                  'Grant "Display over other apps" to enable pop-ups. Tap here.',
                  style: TextStyle(
                      color: Colors.black87,
                      fontSize: 13,
                      fontWeight: FontWeight.w500),
                ),
              ),
              Icon(Icons.chevron_right, color: Colors.black87),
            ],
          ),
        ),
      ),
    );
  }
}
