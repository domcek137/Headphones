# Flutter-specific rules
-keep class io.flutter.** { *; }
-keep class io.flutter.plugins.** { *; }

# Keep Bluetooth hidden API classes accessible via reflection
-keep class android.bluetooth.** { *; }
