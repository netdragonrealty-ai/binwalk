# MANMe Build Instructions

## Quick Start

### Prerequisites
- Android Studio 2023.1+
- Android SDK API 34
- Gradle 8.0+
- Java 11+

### Build Steps

1. **Clone and navigate to project:**
```bash
cd MANMe
```

2. **Build debug APK:**
```bash
./gradlew assembleDebug
```

3. **Build release APK:**
```bash
./gradlew assembleRelease
```

4. **Install on device:**
```bash
./gradlew installDebug
# or via adb
adb install app/build/outputs/apk/debug/app-debug.apk
```

## Gradle Wrapper

The Gradle wrapper is included. Use `./gradlew` on Linux/Mac or `gradlew.bat` on Windows.

## Output Locations

- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release AAB:** `app/build/outputs/bundle/release/app-release.aab`
- **Build Reports:** `app/build/reports/`

## Troubleshooting

### Permission Denied on Gradle Wrapper
```bash
chmod +x gradlew
```

### Out of Memory During Build
```bash
export GRADLE_OPTS="-Xmx2048m"
./gradlew build
```

### Update Dependencies
```bash
./gradlew dependencies --update
```

## Multi-Device Deployment

To deploy across multiple devices:

1. **Connect all devices via adb**
2. **List connected devices:**
```bash
adb devices
```

3. **Deploy to all devices:**
```bash
./gradlew installDebug -x installDebugAndroidTest
```

## Cloud Deployment

For multi-device hosting on cloud platforms:

### Amazon AWS EC2
```bash
# Launch Android emulator on EC2
# Configure device sync to cloud endpoint
```

### Google Cloud Run
```bash
# Package as containerized service
docker build -t manme-server .
gcloud run deploy manme --image manme-server
```

### Azure Container Registry
```bash
az acr build --registry manmeregistry --image manme:latest .
```

## Security Hardening for Production

1. **ProGuard Obfuscation**
   - Already configured in `app/build.gradle`
   - Release builds automatically obfuscated

2. **Code Signing**
   - Create signing config in `app/build.gradle`
   - Use strong keystore password

3. **Network Security**
   - Configure certificate pinning
   - Use HTTPS everywhere

4. **Permission Hardening**
   - Request only necessary permissions
   - Use runtime permission checks

---

For more details, see DEVELOPMENT.md
