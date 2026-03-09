# CHANGELOG

## 2026-03-09 (Build Fix)

### Fixed
- Escaped `?123` key labels in keyboard XML layouts using `&#63;` XML entity to prevent AAPT resource linking errors (Android was interpreting `?` as an attribute reference)

## 2026-03-09

### Step 1 — Native project scaffold
- Added standalone Android Studio project structure at `public/main/`.
- Configured package/application ID `com.nomadlabs.keyboard`.

### Step 2 — Keyboard engine + layouts
- Added `NomadKeyboardService` (`InputMethodService`) with:
  - persistent number row
  - alpha + two symbol layers (`?123`, `=\\<`)
  - hold-to-repeat backspace
  - one-shot shift behavior
  - terminal/control keys (TAB/↑/↓/ESC)
  - haptic feedback on keypress
- Added keyboard XML layouts: alpha, sym1, sym2.

### Step 3 — Suggestions/autocorrect strip
- Added suggestion bar above keyboard with tap-to-commit candidates.
- Added `LatinImeSuggestionEngine` adapter with dictionary-driven suggestions/autocorrect behavior.
- Added initial dictionary asset seed.

### Step 4 — Cyberpunk theme + resources
- Added dark/cyan-green visual theme resources (square glowing keys, monospace aesthetics).
- Wired manifest IME metadata and input method configuration.
