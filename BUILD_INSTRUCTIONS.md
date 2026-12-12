# 1111 VPN – APK Build & Multi-Device Deployment Instructions

## Project Identifiers
- **App Name:** 1111 VPN
- **Application ID (Package Name):** `com.one1111.vpn`
- **Minimum SDK:** API 24 (Android 7.0)
- **Target / Compile SDK:** API 36
- **ABI Support:** Universal (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) — compatible with Inova 30 and Android 7.0–16 devices.

## Prerequisites
- JDK 17+ (or Android Studio bundled JBR)
- Android SDK Platform 36 & Build-Tools

## 1. Build a Universal Debug APK
From the project root directory, run:
```bash
./gradlew assembleDebug
```
Output APK location:
`app/build/outputs/apk/debug/app-debug.apk`

## 2. Build a Signed Release APK / AAB
Configure your upload keystore environment variables (do **not** commit keystore passwords to source control):
```bash
export KEYSTORE_PATH=/path/to/your-release-keystore.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
```
Then build the Release APK or Android App Bundle (`.aab`):
```bash
./gradlew assembleRelease
# Or for Google Play App Bundle:
./gradlew bundleRelease
```
Outputs:
- APK: `app/build/outputs/apk/release/app-release.apk`
- AAB: `app/build/outputs/bundle/release/app-release.aab`

## 3. Install Across Devices (e.g., Inova 30 Fleet)
Install the generated APK over USB/ADB onto any connected device:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
For fleet deployment across multiple connected ADB devices:
```bash
for serial in $(adb devices | awk 'NR>1 && $2=="device" {print $1}'); do
  adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
done
```

## 4. Run Local Unit Tests
```bash
./gradlew :app:testDebugUnitTest --tests "com.example.DnsPacketCodecTest"
```
