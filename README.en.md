# Senda Launcher

[Español](README.md) · **English** · [Website](https://geraldvaguilar-art.github.io/senda-launcher/en/)

A minimal Android launcher made for one-handed use. It is built around vertical lists instead of icon grids: your favorite apps sit at the bottom, within reach of your thumb, and the rest are one swipe away in an alphabetical list.

It is free software under the GPL‑3.0 license, written in Kotlin with Jetpack Compose. It has no ads, no trackers and no internet permission.

<p align="center">
  <a href="https://github.com/geraldvaguilar-art/senda-launcher/releases/latest"><img src="https://img.shields.io/badge/Download-Senda-F59C62?style=for-the-badge&logo=android&logoColor=white&labelColor=0F3833" height="48" alt="Download Senda"></a>
</p>
<p align="center">
  <img src="https://raw.githubusercontent.com/geraldvaguilar-art/senda-launcher/contador/descargas-en.svg" alt="Total downloads">
  <img src="https://raw.githubusercontent.com/geraldvaguilar-art/senda-launcher/contador/version-en.svg" alt="Latest version">
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_inicio.jpg" width="260" alt="Home screen with the clock, favorites and alphabet bar">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_cajon.jpg" width="260" alt="App drawer sorted by letter">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_claro.jpg" width="260" alt="Home screen with the light Senda theme">
</p>
<p align="center"><sub>Screenshots of the app in an emulator, with sample apps. They show the Senda theme, dark and light.</sub></p>

## Features

- **Favorites in a list.** Large, easy to tap, and reordered by dragging. A new install starts with your basic apps in place.
- **Alphabet bar.** Slide your thumb along the edge to jump to any letter, with a light vibration on each one. There is a left-handed mode.
- **Notifications in the list.** If you allow it, each app shows its latest notification right under its name.
- **App drawer.** Apps are grouped by letter and, within each letter, the ones you open most come first. That count stays on your phone and the sorting can be turned off. You can also search by name.
- **Senda theme.** The one a new install starts with, in dark green. It also comes in light, night (almost black, with a moon and stars), coast (blue, with the sea behind) and sunset (purple and orange) versions. It has its own clock, where a colored dot travels along the path of the day, and its own icons, which redraw each app in the same colors. There are 21 more themes, and with any of them you can keep your wallpaper or choose another. Turn on **Light by day, dark by night** and Senda switches between its light and night versions by the hour or with the dark mode of your phone, as you choose, using its own picture and leaving your wallpaper alone.
- **Customization.** Long-press an empty spot to change the look: 37 clocks, 26 themes, more than twenty fonts (or your own) and accent colors.
- **Icons.** Original, the ones of the Senda theme, line drawings with or without a circle (your choice of color, shade and line width), themed, none, or any icon pack made for Nova or ADW.
- **Every app your way.** Long-press an app to change its name and icon (a Senda drawing, the original or your own picture), or to hide it from the list, the search and the home screen. The same menu starts with the shortcuts of the app, such as a new browser tab, when Senda is your default home app.
- **Backup.** Save your settings, favorites, names, icons, font and hidden apps to a file and restore them on another phone.
- **Widgets.** Date, battery, next calendar event and music controls (tap them to open the app that is playing), plus the widgets of your other apps. Long-press one to move it, resize it or remove it.
- **Simple mode.** Most launchers are designed for young people with good eyesight. Senda is also made for older people and for those with vision problems: a home screen with a big clock, big text and icons, and up to six apps. Choose one of three text sizes and a dark, light, wallpaper or high contrast background, with white or yellow text on black. Icons are big drawings on the color of each app, or the original ones if you prefer. Changes are locked: hold the clock for 5 seconds to reach its settings. Turn it off and your own home screen returns as it was.
- **Languages.** English and Spanish, following the language of your phone. On Android 13 or later you can choose one just for Senda.

## Install

Requires Android 8.0 or later.

**With Obtainium (it tells you about updates).** [Obtainium](https://github.com/ImranR98/Obtainium) installs apps straight from GitHub. Tap **Add App** and paste this address:

```
https://github.com/geraldvaguilar-art/senda-launcher
```

**By hand:**

1. Go to [Releases](../../releases/latest) and download the `senda-launcher-*.apk` file.
2. Open it on your phone and allow installing from that source if Android asks.
3. Open Senda and tap **Choose** to make it your home screen, and **Allow** if you want notifications in the list.

## What's next

Senda is under active development. Coming up, with no set dates:

- A full test of the simple mode with TalkBack, Android's screen reader.
- More of Senda's own drawings for app icons.

Missing something, or found a bug? Tell us in [Issues](https://github.com/geraldvaguilar-art/senda-launcher/issues).

## Privacy

Senda has no internet permission, so your data does not leave the phone. Details are in [PRIVACY.md](PRIVACY.md#privacy).

## How it was made

The idea is by [@geraldvaguilar-art](https://github.com/geraldvaguilar-art), who decides the features and the design and tests every version on their phone. The code is written by Claude, an AI by Anthropic, from what they ask for. It is public, so anyone can review it. Bug reports and ideas are welcome in [Issues](../../issues), in English or Spanish.

## Build

You need JDK 17 and the Android SDK:

```bash
./gradlew assembleRelease
```

Without a keystore the APK is left unsigned; use `./gradlew installDebug` to try it on your phone. After each release, the workflow builds the app again from scratch and checks that the result is identical.

## License

GPL‑3.0, see [LICENSE](LICENSE). The bundled fonts use the SIL Open Font License 1.1 ([list](licenses/FONTS.txt)) and the line icons come from [Lucide](https://lucide.dev) (ISC license, [text](licenses/LUCIDE.txt)).
