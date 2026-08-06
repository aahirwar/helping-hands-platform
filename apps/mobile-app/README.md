# Mobile App

Expo React Native app for field-friendly helper and beneficiary workflows.

## Current Scope

- Create a local field profile as a beneficiary, helper, or verifier.
- Submit a beneficiary help request.
- List synced help requests.
- Approve a request through the gateway verification endpoint.
- Generate helper matches for a request.
- View aggregate impact metrics.

The app currently does not implement photo/document upload, push notifications, proof capture, or offline queueing.

## Prerequisites

- Node.js 20 LTS or newer.
- npm.
- Expo Go on a physical Android or iOS device, or Android Studio with an Android SDK and emulator.
- API gateway running locally if you want live backend data.

For Android emulator testing, install Android Studio with:

- Android SDK Platform API 35 or newer.
- Android SDK Build-Tools installed by Android Studio.
- Android Emulator.
- One Android Virtual Device, for example a Pixel device image using API 35.

You do not need the Android SDK when running with Expo Go on a physical phone.

## Install

```bash
cd apps/mobile-app
npm install
```

## Run

Start the API gateway from the repository root:

```bash
mvn -pl backend/api-gateway spring-boot:run
```

Start the Expo app:

```bash
cd apps/mobile-app
npm start
```

Then choose the target from the Expo terminal UI.

## API URL

The app reads `EXPO_PUBLIC_API_BASE_URL` and defaults to `http://localhost:8180`.

Use the right URL for the device running the app:

- iOS simulator: `http://localhost:8180`
- Android emulator: `http://10.0.2.2:8180`
- Physical device: `http://<your-computer-lan-ip>:8180`

Examples:

```bash
EXPO_PUBLIC_API_BASE_URL=http://10.0.2.2:8180 npm run android
```

```bash
EXPO_PUBLIC_API_BASE_URL=http://192.168.1.25:8180 npm start
```

For a physical device, make sure the phone and computer are on the same network and that the API gateway accepts connections from the LAN.

## Checks

Run TypeScript validation:

```bash
npm run typecheck
```

## Android 16 KB Page Size Support

Android builds are configured for 16 KB page-size compatibility through:

- Expo SDK 53 with React Native `0.79.5`.
- `expo-build-properties` with Android SDK/build tools 35.
- `./plugins/withAndroid16KbPageSize`, which pins generated Android builds to NDK `28.0.13004108`.
- Modern native-library packaging with `useLegacyPackaging` disabled.

Install the matching NDK locally before running native Android release builds:

```bash
sdkmanager "ndk;28.0.13004108"
```

After producing an APK, verify native library alignment with Android Build-Tools 35:

```bash
$ANDROID_HOME/build-tools/35.0.0/zipalign -v -c -P 16 4 path/to/app.apk
```

The final line should report successful verification.

Run on Android emulator:

```bash
npm run android
```

Run in a browser:

```bash
npm run web
```
