# CHANGELOG

## 2026-03-14 (SetupActivity Redesign)

### Added
- **SetupActivity UI redesign** — complete cyberpunk visual overhaul with card-based layout, glowing neon borders, animated scanline effect in header, enhanced button styling with glow effects, bigger color swatches (56dp) with thick glowing borders when selected, integrated hex input backgrounds, footer branding. New drawables: `cyber_card_bg.xml`, `cyber_button_primary.xml`, `cyber_button_secondary.xml`, `cyber_button_apply.xml`, `cyber_button_danger.xml`, `cyber_input_bg.xml`, `scanline_gradient.xml`.
- **Scanline animation in SetupActivity** — `setupScanlineAnimation()` continuously animates a glowing cyan line across the header card for extra cyberpunk flair.
- **Clear learned words button handler** — added working implementation in `SetupActivity.setupButtons()` that wipes all `nomad_user_words_*` keys from SharedPreferences and shows a confirmation toast.

### Fixed
- **Emoji suggestion appending instead of replacing** — tapping an emoji suggestion while mid-typing (e.g. "Haha" → 😆) was producing "Haha😆" instead of just "😆". Fixed by using `setComposingText("", 1)` to atomically remove the composing word before committing the emoji, and removed the trailing space that word suggestions add (emojis insert inline).
- **Mid-sentence typing inserting at wrong position** — typing a word mid-sentence (e.g. tapping between "Will" and "come" to type "you") was appending the word at the end of the field instead of at the cursor. Fixed by replacing `finishComposingText()` + `deleteSurroundingText` with `setComposingText("", 1)` which removes the composing region without committing it first, keeping the cursor in place.
- **Composing region staying active after cursor move** — after typing a word mid-sentence (e.g. "quicker"), moving the cursor elsewhere left "quicker" underlined/active. Next keypress would append to the composing region instead of inserting at the new cursor position. Fixed in `onUpdateSelection`: when `candidatesEnd != newSelStart` (cursor moved away from the composing region end), `finishComposingText()` is called to commit and clear. Normal typing is unaffected since each keypress advances both cursor and `candidatesEnd` together.
- **Autocorrect broken by cursor-move fix** — the initial cursor-move fix used a blanket `return` after committing, which also fired on every keypress since `onUpdateSelection` fires after each character. Fixed by checking `candidatesEnd` to distinguish a real cursor move from a normal typing update.

---

## 2026-03-13

### Added
- **Text color customization** — new color picker in SetupActivity for key label text color (default `#95FBFF`), with preset swatches and hex input. Stored in `NomadKeyboardPrefs` under `text_color`. `KeyboardUiConfig` now reads text color from prefs instead of hardcoded value.
- **Autocorrect undo** — after autocorrect fires on space, pressing backspace reveals the original typed word in suggestion slot 1. Tapping it reverts the correction, commits the original word, and calls `learnWord()` so that word is never autocorrected again.
- **`learnWord(word)`** in `LatinImeSuggestionEngine` — immediately adds a word to the dictionary at `LEARNED_FREQUENCY` without waiting for the 7-commit threshold. Used by autocorrect undo.

### Fixed
- Removed unused `accent` variable from `updateTerminalToggleStyle` which caused a compile warning.
- Fixed `NomadKeyboardPrefs.setSoundEnabled` using `putString` instead of `putBoolean`.
- Fixed repeated char literal corruption (`'\n'` written as raw newline by Python string handling) — resolved by rewriting `NomadKeyboardService.kt` from scratch based on uploaded source.

---

## 2026-03-12 (Emoji Panel + Numpad + Arrow Repeat + Glide Color)

### Added
- **Full emoji panel** (`EmojiPanelView.kt`) — opens when emoji key is tapped, replaces keyboard view. 10 tabs: 🕐 Recents + 9 Unicode groups (Smileys, People, Animals, Food, Travel, Activities, Objects, Symbols, Flags). Group 2 (skin tone modifiers) skipped. Recents stored in SharedPreferences (`nomad_emoji_recents`), max 40.
- **Emoji search** in emoji panel — search bar above grid, filters all emojis by keyword/label in real time (2+ char = global search, 1 char = filters current tab).
- **Dynamic emoji data** — emoji panel and suggestion bar both powered by `emoji_data.json` (emojibase compact format) parsed at runtime. No hardcoded emoji lists.
- **Emoji suggestions in suggestion bar** — typing words like "happy", "love", "fire", "lol" etc. shows a matching emoji in suggestion slot 3, powered by the keyword map built from `emoji_data.json`.
- **Recents tracking from suggestions** — emojis committed via the suggestion bar are also added to the recents tab in the emoji panel.
- **Numpad keyboard** (`keyboard_numpad.xml`) — accessible via `#` key on sym1/sym2 screens. Layout: `+/-/*` left column, 3×3 digit grid, `%/⎵/⌫/EXEC` right column, `ABC/,/!?#/0/=./EXEC` bottom row.
- **Arrow key hold-to-repeat** — all 4 arrow keys now support hold-to-repeat same as backspace. `startRepeatBackspace`/`stopRepeatBackspace` renamed to `startRepeatKey(code)`/`stopRepeatKey()` in `CustomKeyboardView`.
- **Glide highlight color** — glide delete highlight now uses the accent color from `NomadKeyboardPrefs` instead of hardcoded magenta. Configurable via SetupActivity.

### Fixed
- Emoji panel orientation change crash — `onCreateInputView` now nulls out `emojiPanelView` before rebuilding so rotation always creates a fresh panel in the new layout.
- Emoji panel layout crash on open — removed `FrameLayout` container from XML (was causing measure/cast issues); panel is now added/removed programmatically into the root `LinearLayout`.
- Emoji grouping was wrong — emojibase `group` field is 0–9 (not 0–8); group 2 is standalone skin tone modifiers (now skipped). Fixed parser to correctly map groups to tabs.
- Emoji ordering — now reads the `order` field from JSON and sorts before populating groups, giving correct Unicode standard order.
- Numpad `/` key was incorrectly styled as a special key — removed from `primaryFill` set in `CustomKeyboardView`, now renders as a normal key.
- Arrow key build error — `stopRepeatBackspace` rename missed one call site at line 214; fixed.

---

## 2026-03-12 (Autocorrect Overhaul + Auto-shift + Terminal Row Sync)

### Added
- **Auto-shift** — keyboard automatically shifts at: field open (if empty or cursor after sentence-ending punctuation), after EXEC/Enter, and after `. ` / `! ` / `? ` while typing.
- **Shift visual feedback** — `CustomKeyboardView.onDraw` now draws uppercase key labels when keyboard is shifted and lowercase when unshifted.
- **Auto-shift after backspace/glide delete** — `autoShiftIfNeeded()` called after deletions with `post {}` delay to let the input connection settle before checking cursor position.
- **Terminal row syncs across all keyboard layers** — `switchKeyboard()` helper added to service; every keyboard switch re-applies `KeyboardUiConfig` with current `showTerminalRow` state so the toggle persists across alpha/sym1/sym2/numpad.
- **Keyboard always reopens on alpha layer** — `onStartInputView` calls `switchKeyboard(alphaKeyboard, "alpha")` so switching fields or rotating never leaves you on sym1/sym2.
- **"Clear Learned Words" button** in SetupActivity — wipes `nomad_user_words` SharedPreferences.
- **`getAutoCorrect()` in suggestion engine** — returns a correction only when typed word has no prefix match in dictionary AND a single dominant distance-1 correction exists with frequency gap ≥ 20. Threshold of 500 frequency to block autocorrect via prefix match (prevents obscure words like "tehran" from blocking "teh" → "the").

### Fixed
- Terminal row toggle not persisting across layer switches — `remapKeysIfNeeded()` was undoing the hide by restoring XML key positions; fixed by removing it from `switchKeyboard()` and letting `KeyboardUiConfig.apply` handle all sizing.
- sym1 blank space when terminal row hidden — `KeyboardUiConfig` now counts actual distinct row Y positions per keyboard instead of hardcoding 6 rows, so sym1 (5 rows) correctly computes height.
- Terminal row gap on keyboard reopen — on `onStartInputView` the keyboard always switches to alpha which has the correct toggle state applied fresh.
- Autocorrect too aggressive — `getAutoCorrect` only fires when nothing in the dictionary starts with the typed word. "in" → "information" no longer autocorrects because hundreds of words start with "in".
- `COMMON_WORDS` list hardcoded at max frequency (20000) so common words always win scoring regardless of dict file frequency values.
- Word bleed between apps — `onFinishInput` clears `composingWord`; `onStartInputView` also clears it.
- Suggestions showing after cursor moves into existing word — `onUpdateSelection` reads word at cursor and populates suggestion bar when `composingWord` is empty.
- Background thread for suggestions — `updateSuggestions` runs on background thread and posts results to main thread.

---

## 2026-03-11 (Symbol Layouts + Long Press + Hold Backspace + Glide Word Delete + Hex Color Input)

### Added
- **Redesigned sym1 and sym2 layouts** — keys reorganized to standard keyboard conventions (numbers row, operators, brackets, special chars in expected positions).
- **Long-press hint symbols on all alpha keys** — `popupCharacters` set on every letter key (e.g. hold `a` → `@`, hold `s` → `#`, hold `q` → `%`, hold `1` → `!`, etc.). Hints visible on key faces. Long press fires after 350ms; normal tap fires on UP to allow long press to cancel it.
- **Hold backspace repeat** — holding ⌫ fires one delete immediately, then repeats every 50ms after 400ms initial delay. Switches to glide mode if you drag left instead of holding.
- **Glide delete word-granular** — glide backspace now selects and deletes by whole words instead of individual characters (~25dp drag per word). `wordStartForCount()` computes word boundaries. Uses `setComposingText` with `BackgroundColorSpan` for the highlight (replaces unreliable `setSelection`).
- **Hex color input in SetupActivity** — `#RRGGBB` EditText + Apply button below each color swatch row. `WindowInsetsListener` pushes scroll view up when system keyboard opens (works on Android 15 edge-to-edge, `WindowCompat.setDecorFitsSystemWindows(window, false)`).
- **Stable IME window height** — `stableKeyboardHeight` captured once after layout and used in `onComputeInsets` so the IME window doesn't jitter when composing region changes.

### Fixed
- Glide highlight was a thin underline — switched to `setComposingText` with `BackgroundColorSpan` for a colored block highlight.
- Glide state corruption when dragging further — each new `onGlideSelect` call does `finishComposingText()` first to reset, then re-reads `getTextBeforeCursor` for the correct anchor.
- Glide cancel now correctly collapses composing region without deleting.
- `=\<` toggle (`-1102`) now gets accent color in `colorsForKey` same as `?123` and `ABC`.
- Long press firing simultaneously with normal keypress — keys with `popupCharacters` now fire on UP (not DOWN), so the 350ms long press timer can cancel the normal key if it fires first.
- Long press `longPressFired` tracked per pointer ID — previously a single boolean caused cross-pointer interference on fast typing.

---

## 2026-03-10 (Key Miss Fix + IME Window Anchor + Nav Bar Fix + Terminal Row Toggle)

### Added
- **Terminal row toggle** — `>_` button in suggestion strip shows/hides the TAB/arrow/ESC row on all keyboard layers simultaneously. Height of remaining rows redistributed when terminal row is hidden (same total keyboard height, taller rows). Single toggle, single state variable, no per-layer state.
- **`onEvaluateFullscreenMode()` returns false** — prevents Android from hijacking landscape mode with fullscreen extract layout.
- **`getNavBarHeight()`** — reads actual system nav bar height from dimension resources, returns 0 on gesture-nav devices.

### Fixed
- **Key miss on fast typing** — `CustomKeyboardView` now completely bypasses AOSP `KeyboardView`'s single-pointer state machine. Fires `onKey` directly on `ACTION_DOWN` for instant response. Tracks hit key per pointer ID in `hitKeyByPointer` map so rapid two-finger taps don't clobber each other's DOWN/UP pairs.
- **IME window floating at small height / clipping at large height** — fixed with `inputLayout.setPadding(0, 0, 0, navBarHeight)` in portrait. Adds invisible bottom padding equal to actual nav bar height, pushing keyboard up above nav buttons without changing key size calculations. Landscape uses 0 padding.
- **Landscape keyboard gap on left and bottom** — switched from `displayMetrics.widthPixels` to `keyboardView.width` (actual measured width) in `fitRowsToWidth`. Re-applies after view is laid out via one-shot `post {}` listener.
- **Row overlap** — `fitRowsToWidth` now repacks Y positions from scratch after zeroing gaps; rows no longer bleed into each other.
- **`onComputeInsets` using stale height** — now reads `stableKeyboardHeight` (captured once at layout time) instead of `inputLayout.height` which fluctuates.

---

## 2026-03-09 (Glide Backspace + Word Learning + Suggestions + Color + Landscape)

### Added
- **Glide backspace** — swipe left on ⌫ to highlight words (original implementation using `setSelection`, later replaced with `setComposingText` + `BackgroundColorSpan` approach). Lift finger to delete selection. `onGlideSelect` / `onGlideDone` / `onGlideCancel` lambda callbacks from `CustomKeyboardView` to service.
- **User word learning** — every committed word tracked in `nomad_user_words` SharedPreferences. After 7 commits (`LEARN_THRESHOLD`), word added to live dictionary at `LEARNED_FREQUENCY = 240`.
- **`recordCommit(word)`** called on space, Enter, and suggestion tap.
- **`finishComposingNoRecord()`** — variant of `finishComposing` that doesn't call `recordCommit`, used for arrow key navigation to prevent half-typed words from being learned.
- **Suggestion mid-word replace** — `applySuggestion` reads word boundary around cursor (before + after cursor) when `composingWord` is empty, deletes the full word, commits the suggestion.
- **Orbitron font** — loaded from `assets/fonts/Orbitron-Regular.ttf` in `CustomKeyboardView`, fallback to `Typeface.MONOSPACE`.
- **Per-key color system** (`CustomKeyboardView.colorsForKey`) — Shift/Backspace → accent translucent fill; ?123/=\</ABC/EXEC → primary translucent fill; terminal row keys → primary fill; normal keys → dark base.
- **`NomadKeyboardPrefs`** — SharedPreferences wrapper for all settings.
- **`SetupActivity`** — settings screen with color pickers (primary, accent), height slider presets (44/48/52/56/60dp), haptic toggle + strength slider.

### Fixed
- **Color roles** — primary (cyan) → key borders + text; accent (magenta) → Shift + Backspace translucent fill. Previously swapped.
- **`?` in XML key labels** — escaped as `&#63;` to prevent AAPT resource linking errors.
- **Suggestions only showing after 2nd letter** — `updateSuggestions` now fires correctly on every keystroke from the first character.
- **Word bleed between apps** — `onFinishInput` clears `composingWord`; `onStartInputView` also clears it.
- **Landscape row gaps** — `fitRowsToWidth` scales key widths to fill available screen width and repacks Y positions.
- **Key height override** — `CustomKeyboardView.onMeasure` overrides AOSP's internal height with `forcedHeightPx` via `setMeasuredDimension`, preventing stale XML-defined heights.
- **`finishComposing` recording navigated words** — arrow key navigation no longer records half-typed words in user word prefs.
- **SetupActivity keyboard push-up** — uses `ViewCompat.setOnApplyWindowInsetsListener` so the hex input field is always visible above the system keyboard.

---

## 2026-03-09 (Initial Project Scaffold)

### Added
- Standalone Android IME project at `public/main/`. Package: `com.nomadlabs.keyboard`.
- `NomadKeyboardService.kt` — main `InputMethodService`, persistent number row, alpha + two symbol layers (?123 / =\<), one-shot shift, haptic feedback, terminal/control keys (TAB/↑/↓/ESC/←/→).
- `CustomKeyboardView.kt` — subclasses `KeyboardView`, custom per-key `onDraw`, sharp corners (2dp radius), touch override.
- `KeyboardUiConfig.kt` — centralized sizing and color application.
- `LatinImeSuggestionEngine.kt` — dictionary-based suggestions with prefix matching + fuzzy edit-distance.
- `keyboard_alpha.xml`, `keyboard_sym1.xml`, `keyboard_sym2.xml` — keyboard layout XMLs.
- `input_view.xml`, `suggestion_bar.xml` — IME view layouts.
- `dict_en.txt` — word frequency dictionary (sourced from `hermitdave/FrequencyWords` en_50k, converted with PowerShell: `$i = 9999; Get-Content file.txt | ForEach-Object { "$_ $i"; $i-- } | Set-Content dict_en.txt`).
- `emoji_data.json` — must be manually downloaded from `https://cdn.jsdelivr.net/npm/emojibase-data@latest/en/compact.json` and placed at `app/src/main/assets/emoji_data.json` (not committed due to size).