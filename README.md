# kartería

A personal weight-training tracker for Android and Windows, built from one Kotlin codebase with Compose Multiplatform.

## Layout

- `shared`: the UI and logic both apps use, with shared tests
- `androidApp`: the Android app (`com.wereign.karteria`)
- `desktopApp`: the Windows desktop app

Versions are listed in `gradle/libs.versions.toml`.

## Setup

You need Android Studio with Android SDK platform 37. Android Studio creates `local.properties`, which points to the SDK, when it opens the project. Git ignores that file.

If Java isn't on your PATH, use Android Studio's copy. This lasts until you close the PowerShell window:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

## Test

```powershell
.\gradlew.bat :shared:allTests
```

With a phone connected, this also runs the storage tests on it, in a separate test app:

```powershell
.\gradlew.bat :shared:connectedAndroidDeviceTest
```

## Run on Windows

```powershell
.\gradlew.bat :desktopApp:run
```

## Run on Android

Build the debug APK. It is saved to `androidApp\build\outputs\apk\debug\androidApp-debug.apk`:

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

Or, with USB debugging on and the phone plugged in, build and install it:

```powershell
.\gradlew.bat :androidApp:installDebug
```

In Android Studio, pick the "Android app" run configuration. It opens the activity directly, so it works whichever launcher icon is on. The automatic `androidApp` one fails after "Keep the icon red" is turned off, because it opens the entry that was turned off.

## App icon

`icon/karteria.svg` is the original drawing. After changing it, render the Windows files and copy them into place:

```powershell
.\gradlew.bat :shared:jvmTest --tests "*IconSheet*"
Copy-Item shared\build\look\icon.png desktopApp\src\main\resources\icon.png
Copy-Item shared\build\look\karteria.ico icon\karteria.ico
```

`shared\build\look\icon-sizes.png` shows it at small sizes. Android draws its icon from `ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml` in `androidApp/src/main/res/drawable`. Those are written by hand, so make the same change there.

## Your data

Everything is stored on the device. On Windows it's in `%LOCALAPPDATA%\karteria\karteria.db`, and on Android it's in the app's private storage.

The database layout for each version is exported to `shared/schemas`. Commit changes there, because future upgrades of saved data depend on them.
