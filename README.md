# Grid3x3

A lightweight, zero-dependency 3×3 keypad launcher for non-touchscreen Android flip phones, tested on the **Kyocera DuraXE Epic E4830** (Android 10).

![Grid3x3 Screenshot](screenshots/screenshot.png)

## Features
- **3×3 grid** with numbered apps, designed for 240×320 screens.
- **Home pages:** place your favorite apps in any slot. All other apps are listed alphabetically on the pages after.
- **Move apps:** hold OK on an app, pick a slot, then press OK or 1–9.
- **Quick panel:** brightness, Wi-Fi, airplane mode, mobile data, Bluetooth, battery saver and settings, plus a notifications page.
- **Customizable:** hidden apps, icon and label size, slot numbers, edge wrapping, page bar and wallpaper background.
- **Lightweight:** pure Java, no third-party dependencies.

## Controls
| Key | Action |
| --- | --- |
| `1`–`9` | Open the app in that slot |
| D-pad + OK | Select an app |
| Hold OK | Move or pin an app |
| `*` / `#` or softkeys | Previous / next page |
| Up on the top row | Quick panel |
| Left / Right in the quick panel | Quick settings / notifications |
| `0` or Menu | Grid3x3 Settings |

## Installation
1. Download the latest APK from [**Releases**](../../releases), or track updates with **Obtainium**.
2. Install it with a file manager or ADB:
   ```bash
   adb install -r Grid3x3-v0.3.0.apk
   ```
3. Set it as your home launcher:
   ```bash
   adb shell cmd package set-home-activity io.github.tern_tech.grid3x3/.MainActivity
   ```

To go back to the Kyocera launcher:
```bash
adb shell cmd package set-home-activity jp.kyocera.kyocerahome/.HomeScreenActivity
```

## Optional Permissions
Brightness control:
```bash
adb shell appops set io.github.tern_tech.grid3x3 WRITE_SETTINGS allow
```

Notifications (not supported on low-memory phones, including the DuraXE Epic):
```bash
adb shell cmd notification allow_listener io.github.tern_tech.grid3x3/io.github.tern_tech.grid3x3.NotificationService
```

## Compatibility
Some quick panel shortcuts use Kyocera-specific screens and may not work on other phones.

## License
Licensed under the **MIT License**. See [LICENSE](LICENSE) for details.
