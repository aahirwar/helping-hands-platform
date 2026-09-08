# Mobile App

Expo React Native app for field-friendly helper and beneficiary workflows.

## Current Scope

- Create a local field profile as a beneficiary, helper, or verifier.
- Submit a beneficiary help request.
- Select a location from the map or device location for profiles and help requests.
- View mapped help requests when coordinates are available.
- List synced help requests.
- Approve a request through the gateway verification endpoint.
- Generate helper matches for a request.
- View aggregate impact metrics.

The app currently does not implement photo/document upload, proof capture, or offline queueing.

Push notifications require a physical device, notification permission, and an Expo project
configured with push credentials. The app registers its Expo push token with the API after
the user signs in or creates a profile.

## Prerequisites

- Node.js 20 LTS or newer.
- npm.
- Expo Go on a physical Android or iOS device, or Android Studio with an Android SDK and emulator.
- API gateway running locally if you want live backend data.

Location access is requested only when the map picker is used. Native builds include
`expo-location` and `react-native-maps`; rebuild the development app after installing
or changing these native dependencies.

Android native builds require a restricted Google Maps API key. Configure
`GOOGLE_MAPS_API_KEY` before running the build:

```bash
GOOGLE_MAPS_API_KEY=your-key npm run android
```

Expo Go can render the map without adding a key to this project.

The key must have the Android Maps SDK enabled and be restricted to this
application package and its signing certificate. If the key is omitted, the
Android map will show Google's `API key not found` error.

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

Build an installable Android APK:

```bash
npm run android:apk
```

The release APK is generated at
`android/app/build/outputs/apk/release/app-release.apk`. It can be copied to an
Android phone and opened to install, or installed with:

```bash
adb install -r android/app/build/outputs/apk/release/app-release.apk
```

This local APK is signed with the development keystore for testing and sideloading.
Create a production keystore before publishing to Google Play.

Run in a browser:

```bash
npm run web
```
