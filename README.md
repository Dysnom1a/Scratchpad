# Minimalist Bottom-Up Markdown Scratchpad (Android)

Ultra-minimalist, single-screen Android Markdown scratchpad built with Jetpack Compose (`foundation`, `ui`, `ui-graphics`, `runtime`, `activity-compose`) — zero Material / Material 3 / Glance / Room / Hilt dependencies.

## Features
- **Single-Screen Bottom-Up Layout**: Auto-focuses and opens the soft keyboard on launch; text grows upward from above the IME and scrolls smoothly once reaching the top safe area.
- **Top-Left Base16 Theme Switcher**: Canvas-drawn theme button with a zero-Material Compose `Popup` offering 4 built-in presets (**Everforest Dark**, **Everforest Light**, **Gruvbox Material Dark**, **Catppuccin Light**). Persists across launches, dynamically updates light/dark system bar icons, and syncs with the home screen widget.
- **IME-Safe Full Inline Markdown**: Live Base16 highlighting (`OffsetMapping.Identity`, zero symbol hiding) for `#`–`######` headings, `- [ ]`/`- [x]` tasks, `-`/`*`/`+` unordered & `1.` ordered lists, `>` blockquotes, `---` horizontal rules, fenced `` ``` `` code blocks, `[text](url)` links, `***bold-italic***`, `**bold**`, `*italic*`, `~~strikethrough~~`, and `` `inline code` ``.
- **3-Second Hold-to-Clear**: Canvas-drawn top-right trash button with red circular progress arc (`base08`), `LongPress` haptic confirmation, immediate disk wipe, and widget refresh.
- **Right-Side Micro-Toolbar**: 4 compact buttons (`[ ]`, `#`, `-`, `→`) anchored above the keyboard with accurate cursor/selection preservation.
- **Native RemoteViews Home Screen Widget**: Scrollable Markdown preview with full block & inline styling synced to the active Base16 theme, one-tap task checkbox toggling directly from the launcher, and bidirectional sync with `MainActivity`.

## Build & Verify
1. Open the project in **Android Studio** (AGP 8.7.3, Gradle 8.9, JDK 17, Android SDK 35), or generate the Gradle Wrapper locally via `gradle wrapper`.
2. Build the R8-minified release APK:
   ```bash
   ./gradlew assembleRelease
   ```
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Verify zero Material / Material 3 dependencies in the release classpath:
   ```bash
   ./gradlew :app:dependencies --configuration releaseRuntimeClasspath | grep -i material
   ```
