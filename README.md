# SmaliScope X

An Android Studio starter project inspired by the supplied SmaliScope APK, with a redesigned dark neon interface and persistent appearance selection.

## Included
- Six selectable color themes saved with SharedPreferences.
- Optional photo wallpaper selected through Android's Storage Access Framework.
- APK document picker.
- Local ZIP/APK inventory and multi-DEX discovery.
- Basic DEX header counts and heuristic keyword scan for billing/subscription-related indicators.

## Important limitations
This is a starter implementation, not a verified drop-in replacement for SmaliScope 4.0. The scanner is intentionally heuristic: it does not decompile DEX into Smali, resolve control flow, or prove that a purchase/subscription path is active. It does not modify APKs. A full decompiler requires a dedicated DEX/Smali engine and additional validation.

## Build
Open this folder in Android Studio (Giraffe or newer), allow Gradle sync, then Build > Build APK(s). The project targets compileSdk 35 and minSdk 23. Build/sign/install testing has not been performed in this environment because an Android SDK/Gradle installation is not available here.
