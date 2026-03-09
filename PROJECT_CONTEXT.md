# PROJECT CONTEXT — Nomad Keyboard (Nomad Labs)

## Goal
Build a standalone native Android **system-wide keyboard app** (`com.nomadlabs.keyboard`) that can be enabled in Android settings and used in any app.

## Scope Implemented
- Native Android Studio project scaffold under `public/main/`
- `InputMethodService`-based keyboard service
- Cyberpunk theme (dark panel, cyan/green glow accents, square keys, monospace labels)
- Multi-layer keymaps (`ABC`, `?123`, `=\\<`) with persistent number row
- Terminal/control keys (`TAB`, `↑`, `↓`, `ESC`)
- Hold-to-repeat backspace via repeatable delete key
- One-shot shift (auto-disables after one typed letter)
- Haptic feedback per keypress
- Suggestion + autocorrect strip above keyboard

## Architecture
- `NomadKeyboardService.kt`: IME lifecycle, key handling, composing text, shift/layer logic, haptics
- `LatinImeSuggestionEngine.kt`: dictionary-driven suggestion + autocorrect adapter layer (AOSP-compatible dictionary workflow)
- XML keyboards in `res/xml/` for alpha/symbol layers
- Suggestion strip in `res/layout/suggestion_bar.xml`

## Important Notes
- Project is created as a standalone Android module tree in `public/main/` so it can be opened directly in Android Studio.
- For production parity with full AOSP LatinIME internals, replace/extend the adapter class with full LatinIME core imports if needed.

## Build/Test Entry
Open `public/main/` in Android Studio and run the `app` module on a device/emulator.
