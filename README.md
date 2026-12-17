# Smart Attendance — Android source project

## Features
- Register students with class/batch and optional parent phone
- Save student data locally on the phone
- Mark Present or Absent
- Absent verification queue
- Simulated parent replies: On Leave / Running Late
- Show a staff follow-up task after 10 minutes without a reply
- Attendance summary and report

## Build an APK
1. Install Android Studio and Android SDK Platform 35.
2. Open this folder in Android Studio and allow Gradle sync.
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Important
This is a working local demo. Data stays on this device. Parent replies are simulated; no real SMS/WhatsApp is sent. The 10-minute follow-up is evaluated when the app is opened/refreshed, not by a background alarm. For multi-teacher use, add a secure server, login, cloud database and approved messaging API.
