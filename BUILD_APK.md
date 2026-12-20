# How to Build a Real Installable Android APK

Because web browsers cannot compile Android native code or run Gradle/Android NDK directly, you have two simple options to produce the real installable **arm64-v8a** `.apk`:

## Option 1: Build Automatically in the Cloud (Zero Local Setup — GitHub Actions)
1. Unzip `MilesMoralesAndroidLauncher-AndroidStudio.zip`.
2. Create a new repository on GitHub and push (or upload) all files from inside the unzipped folder, including the hidden `.github/workflows/build-apk.yml` file.
3. Open the **Actions** tab on GitHub and run **Build Android APK**.
4. When the workflow finishes, download the **MilesMoralesLauncher-arm64-debug-apk** artifact, unzip it, and install `app-debug.apk` on your ARM64 Android phone.

## Option 2: Build Locally in Android Studio
1. Open the unzipped folder in **Android Studio Ladybug (2024.2+)** with **JDK 17**.
2. In SDK Manager, install **Android SDK Platform 35**, **NDK (27.x)**, and **CMake 3.22.1**.
3. Wait for Gradle Sync, then choose **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
4. Transfer `app/build/outputs/apk/debug/app-debug.apk` to your Android device and install.

## Runtime Requirement
Remember: installing this APK gives you the launcher, SAF directory importer, streaming SHA-256 verifier, native Vulkan probe, config exporter, and diagnostics. Launching the Windows PC game still requires installing a compatible ARM64 runtime such as **Winlator** separately.
