# Grid3x3

A lightweight, zero-dependency 3×3 D-pad & keypad launcher built specifically for non-touchscreen Android flip phones (tested on the **Kyocera DuraXE Epic E4830**).

![Grid3x3 Screenshot](screenshots/screenshot.png)

## Features
- **3×3 Grid Layout:** Crisp app icons with numbered labels (`1`–`9`) designed for small 240×320 screens.
- **Dedicated Home Page:** Pin and reorder your top 9 favorite apps on Page 1 (`Home`), while all remaining apps are sorted alphabetically on Pages 2+.
- **Full Keypad & D-Pad Navigation:**
  - **`1`–`9`**: Launch the corresponding slot immediately.
  - **`D-Pad` + `Center/OK`**: Navigate and open highlighted apps.
  - **`*` / Left Softkey** & **`#` / Right Softkey**: Previous / Next page (`◀ Prev | SELECT | Next ▶` softkey bar).
  - **D-Pad Left / Right at screen edges**: Wrap across pages or rows.
  - **`0` / Menu Key**: Open **Grid3x3 Settings** (Pin/Reorder apps, Hide clutter, adjust Icon Size, Label Size, Slot Numbers, Edge Wrap mode, Page Bar, and Wallpaper background).
- **Ultra-Lightweight:** Pure Java and native Android XML Views with zero third-party dependencies.

## Installation
1. Download the latest `Grid3x3-v0.2.1.apk` from the [**Releases**](../../releases) page (or track updates automatically with **Obtainium**).
2. Install via a file manager or ADB:
   ```bash
   adb install Grid3x3-v0.2.1.apk
   ```
3. Set as your default Home launcher:
   ```bash
   adb shell cmd package set-home-activity io.github.tern_tech.grid3x3/.MainActivity
   ```

## License
Licensed under the **MIT License** — see [LICENSE](LICENSE) for details.

