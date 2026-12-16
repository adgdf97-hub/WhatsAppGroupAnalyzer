# WhatsApp Group Analyzer 1.0

Arabic Android app starter. Imports a WhatsApp TXT export via Android document picker and ranks participants by message count. All parsing is local; no internet permission is requested.

## Build
Open with Android Studio (AGP 8.5.2 / Gradle 8.7 / JDK 17), or push to GitHub and run the included Actions workflow. APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Notes
- ABI target: armeabi-v7a.
- minSdk 26, targetSdk 34.
- WhatsApp export formats vary by language/version. This first version supports common date/time formats; some exports may need parser adjustments.
- Message count measures sent messages, not reactions, reads, or actual engagement quality.
