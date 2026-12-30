# AutoLock

An offline-first Android security utility built with Kotlin and Jetpack Compose that automatically locks your phone screen the moment any trusted Bluetooth accessory disconnects.

---

## Features

- **Bluetooth Disconnect Auto-Lock:** Monitors `ACTION_ACL_DISCONNECTED` broadcasts and immediately calls `DevicePolicyManager.lockNow()` when a trusted device drops.
- **Multiple Trusted Devices:** Select and manage a custom list of paired Bluetooth accessories (earbuds, neckbands, smartwatches, speakers) from a clean bottom sheet. Disconnecting **any** trusted device triggers the lock.
- **Mandatory In-App Lock Gate:**
  - **Phone Lock & Biometric (Recommended):** Automatically launches fingerprint/face unlock (`BiometricPrompt`) on app open, with device PIN/pattern/password support.
  - **Custom App PIN / Password:** Stored locally as a salted PBKDF2 hash (65,536 iterations) with an optional toggle for automatic fingerprint/face unlock and instant password fallback.
- **Built-in Legal & Privacy Gate:** First-run clickwrap acceptance for Terms & Conditions, Privacy Policy, and User Agreement with version tracking and locally stored acceptance timestamps.
- **Clean, Adaptive UI:** Frosted-glass Material 3 interface with **System / Light / Dark** appearance switching, a centered interactive shield orb, quick **Test Lock** / **Add Device** actions, and optional MAC address visibility.
- **Adaptive Vector App Icon:** Crisp vector launcher icon with Android 13+ Material You monochrome themed-icon support.
- **Privacy by Design:** Strictly offline — no `INTERNET` permission, no ads, no analytics, and no external servers.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Min SDK:** `API 24` (Android 7.0)
- **Compile / Target SDK:** `API 37`
- **Key Dependencies:**
  - `androidx.biometric:biometric:1.1.0`
  - `androidx.fragment:fragment:1.6.2` (required for `FragmentActivity` + `registerForActivityResult` lint compatibility)
  - `androidx.activity:activity-compose`
  - `androidx.core:core-ktx`

---

## Project Structure

```text
app/src/main/java/com/example/autolock/
├── MainActivity.kt               # UI screens, biometric/PIN lock gate, settings & device picker
├── LegalDocuments.kt             # Terms, Privacy Policy, User Agreement UI & consent storage
├── BluetoothDisconnectReceiver.kt# BroadcastReceiver handling ACTION_ACL_DISCONNECTED
└── DeviceAdminLockReceiver.kt    # DeviceAdminReceiver enabling force-lock policy
```

---

## Permissions Used

| Permission | Purpose |
| :--- | :--- |
| `BLUETOOTH` / `BLUETOOTH_CONNECT` | Lists paired/connected Bluetooth devices and listens for disconnect events. |
| `BIND_DEVICE_ADMIN` (`force-lock` only) | Locks the screen immediately via `DevicePolicyManager.lockNow()`. Does **not** wipe data or reset passwords. |
| Biometric (merged by `androidx.biometric`) | Displays the OS fingerprint/face verification prompt when opening AutoLock. |

---

## Getting Started

1. Open the project in **Android Studio**.
2. Connect your computer to the internet and let Gradle sync (`build.gradle.kts (Module :app)`).
3. Connect a **physical Android device** (with USB debugging enabled) — an emulator cannot test real Bluetooth disconnects.
4. Click **Run (`▶`)** to install the debug build.

### First-Time Setup on Device
1. Review and accept the **Terms & Conditions**, **Privacy Policy**, and **User Agreement**.
2. Register your **App Lock** method (Phone Lock/Biometric or Custom App PIN/Password).
3. On the Home screen, allow **Bluetooth Access** and activate **Device Admin**.
4. Tap **Add Device** to pick one or more paired Bluetooth accessories, then toggle **Auto-Lock On**.

---

## Building a Signed Release APK

1. Go to **Build → Generate Signed Bundle/APK → APK → Next**.
2. Create or select your `.jks` keystore file *(keep it backed up outside the project folder)*.
3. Select the **`release`** build variant and click **Create**.
4. Locate the generated `app-release.apk` and install it on your device.

> **Note:** In `app/build.gradle.kts`, release R8 `optimization { enable = false }` is intentionally set to prevent R8 from stripping classes used by `androidx.biometric` and `androidx.fragment` at launch.

---

## Troubleshooting

- **App doesn't lock in the background:** Go to **Settings → Apps → AutoLock → Battery** and select **Unrestricted** (especially on Samsung, Xiaomi, Oppo, Vivo, and Realme devices).
- **Can't uninstall AutoLock:** Android prevents uninstalling active Device Admin apps. Open **AutoLock → Settings → Disable Device Admin** first, then uninstall normally.
- **Signature mismatch when installing release APK:** Uninstall any previous Android Studio (`debug`) build before installing a signed `app-release.apk`.

---

## License & Developer

- **Developer:** Saurav
- **Contact:** [github.com/Saurav1-0](https://github.com/Saurav1-0)
- **Jurisdiction:** Katihar, Bihar, India