# MANMe Development Guide

## Getting Started

### Environment Setup

1. **Install Android Studio**
   ```bash
   # On Ubuntu/Debian
   sudo apt-get install android-studio
   ```

2. **Configure Android SDK**
   - Open Android Studio
   - Go to Tools → Android → SDK Manager
   - Install API 34, build tools 34.0.0

3. **Clone & Open Project**
   ```bash
   cd MANMe
   # Open in Android Studio or:
   ./gradlew build
   ```

## Project Structure

### Key Directories

```
├── app/
│   ├── src/main/
│   │   ├── java/com/manme/
│   │   │   ├── security/         # Surveillance & guard services
│   │   │   ├── network/          # Device sync & communication
│   │   │   ├── logging/          # Auth logs & database
│   │   │   └── ui/               # Activities & UI components
│   │   ├── AndroidManifest.xml   # App permissions & components
│   │   └── res/                  # Layouts, strings, drawables
│   ├── src/test/                 # Unit tests
│   └── src/androidTest/          # Instrumented tests
```

## Service Architecture

### SurveillanceBlockerService
**Purpose:** Detect and block unauthorized surveillance

**Key Workers:**
- `SurveillanceCheckWorker` - Runs every 15 minutes
  - `checkCameraAccess()` - Monitor camera usage
  - `checkMicrophoneAccess()` - Monitor audio recording
  - `checkLocationAccess()` - Track location sharing

**Implementation Notes:**
- Runs as foreground service (persistent)
- Uses Work Manager for reliability
- Restarts on device boot

### DataExfiltrationGuardService
**Purpose:** Prevent unauthorized data leakage

**Key Workers:**
- `NetworkTrafficMonitorWorker` - Runs every 30 minutes
  - `analyzeNetworkConnections()` - Monitor active connections
  - `checkUnauthorizedApps()` - Detect suspicious traffic
  - `validateEncryption()` - Ensure data protection

### MultiDeviceSync
**Purpose:** Synchronize security state across devices

**Key Workers:**
- `DeviceSyncWorker` - Runs every 1 hour
  - `syncAuthenticationLogs()` - Share login history
  - `syncSecurityState()` - Distribute security policy
  - `syncPolicies()` - Update device configurations

## Database Schema

### AuthLogEntry
```kotlin
@Entity(tableName = "auth_logs")
data class AuthLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,          // Event timestamp
    val userId: String,           // User identifier
    val action: String,           // LOGIN, LOGOUT, etc.
    val success: Boolean,         // Success/failure
    val details: String,          // Additional info
    val deviceId: String,         // Device identifier
    val ipAddress: String         // Source IP
)
```

## Adding New Features

### Example: Custom Security Check

1. **Create Worker Class**
```kotlin
class CustomCheckWorker(context: Context, params: WorkerParameters) :
    Worker(context, params) {
    
    override fun doWork(): Result {
        return try {
            performCheck()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
    
    private fun performCheck() {
        // Implementation
    }
}
```

2. **Register in Service**
```kotlin
private fun startMonitoring() {
    val customWork = PeriodicWorkRequestBuilder<CustomCheckWorker>(
        30, TimeUnit.MINUTES
    ).build()
    
    WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
        "custom_check",
        ExistingPeriodicWorkPolicy.KEEP,
        customWork
    )
}
```

## Testing

### Unit Tests
```kotlin
class SurveillanceBlockerTest {
    
    @Test
    fun testCameraAccessDetection() {
        // Test camera monitoring logic
    }
    
    @Test
    fun testUnauthorizedPermissionBlocking() {
        // Test permission blocking
    }
}
```

### Instrumented Tests
```kotlin
@RunWith(AndroidJUnit4::class)
class AuthLogTest {
    
    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)
    
    @Test
    fun testAuthLogStorage() {
        // Test database storage
    }
}
```

## Building & Release

### Debug Build
```bash
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Release Build
```bash
# Create keystore (one time)
keytool -genkey -v -keystore release.keystore \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias release-key

# Build signed APK
./gradlew assembleRelease \
  -Dorg.gradle.jvmargs="-Xmx2048m" \
  -Dorg.gradle.project.android.keystore=true \
  -Dorg.gradle.project.android.keystore.password=yourpassword
```

### App Bundle (Google Play)
```bash
./gradlew bundleRelease
# Output: app/build/outputs/bundle/release/app-release.aab
```

## Debugging

### Logcat Filtering
```bash
# View all MANMe logs
adb logcat | grep "com.manme"

# View specific component
adb logcat | grep "SurveillanceBlocker"

# Clear logs
adb logcat -c
```

### Remote Debugging
1. Enable Developer Options on device
2. Enable USB Debugging
3. Connect via USB
4. In Android Studio: Run → Debug 'app'

## Performance Optimization

### Battery Usage
- Adjust worker intervals based on needs
- Use `setBackoffCriteria()` for exponential backoff
- Implement battery-aware scheduling

### Memory Management
- Use `withContext(Dispatchers.IO)` for database ops
- Clean up old logs regularly
- Monitor memory usage in Logcat

## Security Considerations

### Encryption
```kotlin
val encryptedSharedPreferences = EncryptedSharedPreferences.create(
    context,
    "secret_shared_prefs",
    MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

### Network Security
```xml
<!-- network_security_config.xml -->
<domain-config>
    <domain includeSubdomains="true">api.manme.com</domain>
    <pin-set expiration="2026-12-31">
        <pin digest="SHA-256">YOUR_CERT_HASH</pin>
    </pin-set>
</domain-config>
```

## Code Style

Follow Android Kotlin conventions:
- Classes in PascalCase
- Properties in camelCase
- Constants in UPPER_SNAKE_CASE
- Comment complex logic
- Use nullability annotations (@Nullable, @NonNull)

## Common Issues

### Build Fails with Gradle Error
```bash
# Clear gradle cache
./gradlew clean

# Rebuild
./gradlew build
```

### App Crashes on Startup
- Check AndroidManifest.xml for missing components
- Verify all permissions are granted
- Review logcat for stack traces

### Database Corruption
- Migration issues require database version bump
- Use `fallbackToDestructiveMigration()` for development only
- Create proper migration classes for production

## Contributing

When adding new features:
1. Create feature branch: `git checkout -b feature/name`
2. Implement with tests
3. Update documentation
4. Submit PR with description

---

**Last Updated:** June 2026
