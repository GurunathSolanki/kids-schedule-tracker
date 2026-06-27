# Kids Schedule Tracker - Deployment & Troubleshooting Guide

Welcome to the **Kids Schedule Tracker**! This guide is designed to help you build, install, verify, and troubleshoot the application on any Android device without needing specialized tools like Android Studio.

---

## 1. Building the Project via Command-Line

The project contains a pre-configured Gradle build environment. You only need **Java 17 JDK** installed on your terminal to build the app.

### Compile and Build the Debug APK
From the root of the project directory (`/home/guru/workspace/kids-schedule-tracker`), run the following command in your terminal:

```bash
./gradlew assembleDebug
```

*This command automatically initializes the Kotlin compiler, processes Room annotations, builds the UI assets, and packs everything into an Android installation package.*

### Find the Generated APK
Once the build completes successfully, the installer file is located at:
```
app/build/outputs/apk/debug/app-debug.apk
```
This is the file you will copy to your phone.

---

## 2. Generating a Signed Release APK (Optional)

To distribute the app to Google Play or generate a secure signed release APK:

1. **Generate a Keystore File** (if you don't have one):
   ```bash
   keytool -genkey -v -keystore kids-schedule-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias kids-schedule-alias
   ```
2. **Build the Release Version**:
   To sign and build directly from Gradle, you can configure the signing configuration block in `app/build.gradle.kts` pointing to your keystore, or build an unsigned release APK using:
   ```bash
   ./gradlew assembleRelease
   ```
   The unsigned release APK will be located at:
   ```
   app/build/outputs/apk/release/app-release-unsigned.apk
   ```

---

## 3. Installing the APK on Your Android Device

You do **not** need a USB cable or developer debugging features to install this app.

### Step 1: Send the APK to Your Phone
Use any of these convenient file-sharing methods:
- **Cloud Storage:** Upload `app-debug.apk` to Google Drive or Dropbox from your computer, then download it on your phone.
- **Email:** Email the APK file to yourself as an attachment and open the email on your phone.
- **Messaging App:** Send the APK file to yourself via WhatsApp, Telegram, or any other messaging app.

### Step 2: Install and Grant Permission
1. Locate the downloaded `app-debug.apk` using your phone's **Files** or **Downloads** app.
2. Tap the file to open it.
3. If prompted with *"For your security, your phone is not allowed to install unknown apps from this source"*:
   - Tap **Settings** on the prompt dialog.
   - Toggle **Allow from this source** to `ON` (this grants your browser/file explorer permission to install files).
   - Press **Back** and tap **Install**.
4. Once completed, tap **Open** to launch the Kids Schedule Tracker!

---

## 4. How Backups Work & Verification

The app features two robust layers of data safety: **Android Auto Backup** (automatic) and **Manual JSON Export/Import** (on-demand).

### Option A: Android Auto Backup (Automatic)
The app is configured to use Google's standard Cloud Backup:
- **How it works:** Android automatically uploads the app's SQLite database (`kids_schedule.db`) to the user's private Google Drive (App Data folder).
- **Triggers:** The backup occurs when the device is:
  1. Connected to a Wi-Fi network.
  2. Charging (plugged in).
  3. Idle (screen turned off and screen lock engaged).
  4. At least 24 hours have passed since the last backup.
- **Verification:**
  1. Open your phone's system **Settings**.
  2. Go to **Google** → **All Services** → **Backup** (or search "Backup" in Settings).
  3. Under *Active Backups*, tap **App Data**.
  4. Scroll and verify that **Kids Schedule Tracker** is listed with a recent backup time.

### Option B: Manual Export / Import (On-Demand)
If you want to move your data to another phone or keep copies on your computer, use the manual controls in the app:
1. Tap the **Settings** gear ⚙️.
2. Under **Backup & Data**:
   - **Export data (.json):** Tap the download icon `⬇️`. Choose a folder on your phone (or Google Drive) using the system file picker to save `kids_schedule_backup.json`.
   - **Import data (.json):** Tap the upload icon `⬆️`. Select your previously saved JSON backup file. *Warning: Importing data overwrites the current database and replaces it with the backup content.*

---

## 5. Troubleshooting Guide

### 1. Notifications are not firing
Modern Android systems have strict battery optimizations that can delay or block alarms:
* **Check Permission:** Tap the Settings gear ⚙️ in the app. Verify that both **Reminder notifications** and **Exact alarm permission** show as **Granted** or **Enabled**.
* **Battery Settings:**
  1. Long-press the Kids Schedule Tracker icon on your home screen and tap **App Info** (or `(i)` button).
  2. Tap **Battery** or **App battery usage**.
  3. Change the setting from *Optimized* to **Unrestricted**. This ensures background timers are allowed to fire exactly on time.
* **Notification Channel Check:** In App Info, tap **Notifications** and make sure **Event Reminders** is toggled `ON`.

### 2. Widget is not updating or looks blank
* **Tap to Refresh:** Tap the widget anywhere to open the app. Tapping the widget forces a data refresh from the database.
* **Remove and Re-Add:** If your device launcher suspends background tasks aggressively, remove the widget from the home screen, restart your phone, and place a new widget.
* **Add / Delete Events:** Add or edit a sample event in the app to trigger a global Glance update.

### 3. Restoring data after reinstalling the app
* **Auto-Restore:** If you uninstall the app and download it again, Android will automatically restore your data from Google Drive upon the first launch (as long as Google backup is enabled on the phone).
* **Manual Restore:** If the automatic restore does not execute, go to **Settings** ⚙️ in the app, tap **Import data (.json)**, and select your backup file.
