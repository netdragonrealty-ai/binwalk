# MANMe - Multi-Device Android Security Suite

**MANMe** is a comprehensive Android security application designed to protect users across multiple devices by blocking third-party surveillance, preventing data exfiltration, and maintaining secure authentication logs.

## Features

### 🛡️ Surveillance Blocker
- Monitors and blocks unauthorized camera access
- Detects microphone surveillance attempts
- Tracks suspicious location sharing
- Prevents rogue app permissions
- Real-time threat detection and logging

### 🔐 Data Exfiltration Guard
- Monitors network traffic for suspicious activity
- Prevents unauthorized app communication
- Enforces encryption for sensitive data
- Blocks data leakage attempts
- Validates secure connections

### 🔄 Multi-Device Synchronization
- Syncs security state across multiple devices
- Coordinates authentication policies
- Centralizes security logs
- Enables device-to-device communication
- Maintains data consistency

### 📋 Authentication Logging
- Comprehensive login/access logging
- Timestamp and device tracking
- User activity history
- IP address logging
- Automatic log rotation and cleanup

## Architecture

```
MANMe/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/manme/
│   │   │   │   ├── security/           # Surveillance & data protection
│   │   │   │   ├── network/            # Multi-device sync
│   │   │   │   ├── logging/            # Authentication logs
│   │   │   │   └── ui/                 # User interface
│   │   │   ├── AndroidManifest.xml     # App configuration
│   │   │   └── res/                    # Resources
│   │   └── test/                       # Unit tests
│   ├── build.gradle                    # App dependencies
│   └── proguard-rules.pro              # Obfuscation rules
├── build.gradle                        # Root build config
└── settings.gradle                     # Gradle settings
```

## Security Components

### SurveillanceBlockerService
Foreground service that continuously monitors device security:
- Periodic surveillance checks (every 15 minutes)
- Camera/microphone access tracking
- Location sharing validation
- Suspicious app detection

### DataExfiltrationGuardService
Protects against unauthorized data leakage:
- Network traffic monitoring (every 30 minutes)
- Active connection analysis
- Encryption validation
- Unauthorized app communication blocking

### MultiDeviceSync
Coordinates security across devices:
- Hourly device synchronization
- Authentication log sharing
- Security policy distribution
- Real-time threat intelligence

### AuthLogManager
Manages comprehensive authentication records:
- Room database for local persistence
- Support for user filtering
- Time-range queries
- Automatic cleanup of old logs

## Permissions

The app requests the following permissions for comprehensive protection:

**Security & Network:**
- `INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`

**Surveillance Detection:**
- `ACCESS_FINE_LOCATION`, `CAMERA`, `RECORD_AUDIO`

**Device Monitoring:**
- `READ_LOGS`, `PACKAGE_USAGE_STATS`, `QUERY_ALL_PACKAGES`

**Data Protection:**
- `READ_CONTACTS`, `READ_CALENDAR`, `READ_CALL_LOG`, `READ_SMS`
- `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`

**Background Operation:**
- `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`

## Building & Installation

### Prerequisites
- Android Studio 2023.1+
- Gradle 8.0+
- Android SDK 34
- Kotlin 1.9.0

### Build Commands

```bash
# Navigate to MANMe directory
cd MANMe

# Build APK
./gradlew build

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Install on device/emulator
./gradlew installDebug
```

### APK Output
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/bundle/release/app-release.aab`

## Dependencies

**Core Android:**
- AndroidX Core, AppCompat, Material Design 3
- Kotlin Coroutines
- Android Lifecycle

**Security & Network:**
- OkHttp 4.11.0 (HTTP client)
- AndroidX Security Crypto (encryption)

**Database:**
- Room 2.6.0 (local persistence)

**Utilities:**
- Gson 2.10.1 (JSON serialization)
- Timber 5.0.1 (logging)

**Background Tasks:**
- AndroidX Work Manager (scheduled tasks)

## Usage

1. **Install the app** on your Android device (API 24+)
2. **Grant required permissions** when prompted
3. **Toggle security services** via the main interface:
   - Surveillance Blocker
   - Data Exfiltration Guard
   - Multi-Device Sync
4. **View authentication logs** to track access history
5. **Sync devices** to maintain consistent security policies

## Development Workflow

### Adding a New Security Check
1. Create a new `Worker` class extending `androidx.work.Worker`
2. Implement `doWork()` method with your check logic
3. Register in the appropriate service (e.g., `SurveillanceBlockerService`)
4. Schedule via `WorkManager.getInstance()`

### Logging Authentication Events
```kotlin
authLogRepository.logAuthentication(
    userId = "user@example.com",
    action = "LOGIN",
    success = true,
    details = "Successful login from authorized device"
)
```

### Syncing Data Between Devices
The `MultiDeviceSync` service automatically:
1. Retrieves local authentication logs
2. Gets current security state
3. Sends sync payload to paired devices
4. Updates policies based on remote configuration

## Security Best Practices

- **No cleartext traffic:** All network connections use HTTPS
- **Data encryption:** Sensitive data encrypted at rest
- **Minimal logging:** No passwords or sensitive tokens logged
- **Automatic cleanup:** Logs older than 30 days automatically deleted
- **Code obfuscation:** Release builds use ProGuard

## Testing

```bash
# Run all tests
./gradlew test

# Run specific test
./gradlew test -k "SurveillanceTest"

# Run instrumented tests (on device)
./gradlew connectedAndroidTest
```

## Troubleshooting

### Services not starting
- Ensure all required permissions are granted
- Check device power settings (battery optimization)
- Verify app is not in restricted mode

### Sync failures
- Check network connectivity
- Verify paired devices are reachable
- Review logs for connection errors

### High battery usage
- Adjust worker frequency in services
- Disable unnecessary monitoring features
- Check for background process issues

## License

MANMe is provided as-is for security research and personal protection purposes.

## Support

For issues, feature requests, or security concerns, contact the development team.

---

**MANMe v1.0.0** - Protecting your digital privacy across all devices.
