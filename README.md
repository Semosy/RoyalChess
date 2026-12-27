# Royal Chess — milestone 3

Android chess for learning from zero. Kotlin + Jetpack Compose, minSdk 28 (Android 9).

## Build with GitHub Actions (no Android Studio needed)
1. Create a GitHub repository and upload the project files (the contents of the `RoyalChess` folder, not the zip itself).
2. Make sure `.github/workflows/android.yml` exists. If your phone hid the `.github` folder, create it in the GitHub web UI:
   Add file > Create new file, type `.github/workflows/android.yml` as the name and paste the contents of `android.yml`.
3. Open the Actions tab > "Build APK" > Run workflow (it also runs on every push).
4. When it turns green, open the run and download the `RoyalChess-debug-apk` artifact, unzip it and install the APK.
5. If it turns red, open the failed step and send me the red error lines.

## Build locally
1. Open this folder in a current Android Studio (it will sync Gradle and offer to update AGP/Gradle if needed).
2. Run on a device/emulator, or Build > Build APK(s).
3. To target Android 17 (API 37): once your Studio/AGP supports it, set `compileSdk`/`targetSdk` to 37 in `app/build.gradle.kts`.

## What is in this milestone
- `chess/Chess.kt` — full rules: castling, en passant, promotion, check/mate/stalemate, 50-move, repetition (in the view-model), FEN, SAN.
  The same logic was ported to Python and verified with standard perft positions (`tools/perft_check.py`).
- `chess/Engine.kt` — alpha-beta search + evaluation. 10 levels, from random-ish to depth-4. One probability model
  drives both the bot's choice and the coach's "how may it reply" percentages.
- `ui/BoardView.kt` — one renderer for 2D, 2.5D and a deep perspective "3D" view; slide/hop animation, capture burst,
  check pulse, arrows, four themes (marble, walnut, obsidian, glacier).
- Coach: choose a move, see the bot's likely replies with odds, a verdict on your move, then confirm or cancel. Hint button.
- Piece guide with 10 interactive lessons (6 pieces, castling, en passant, promotion, check & mate).
- Arabic (RTL) and English.

## Added in milestone 3
- **Real 3D board** (`app/src/main/assets/board3d`, three.js inside a WebView): drag to orbit, pinch to zoom, tap to move,
  shadows, reflections, animated moves and captures. Falls back to the 2.5D canvas board if WebGL is unavailable.
- **Game screen layout**: both player strips and the board are one centred block that uses all free height; the coach,
  opening name and move list sit in a bounded panel above the buttons, so everything stays in thumb reach.
- Sounds (move, capture, check, mate, win) with an on/off switch; opening names shown while you play.
- The uploaded Chess-3D project is kept under `third_party/Chess-3D`; see `THIRD_PARTY_NOTICES.md` for what was reused and licensing.

## Added in milestone 2
- Hand-drawn vector pieces (`ui/PieceShapes.kt`) replace font glyphs: gradient fill, outline, per-theme colours.
- 22 puzzles (14 mate-in-1, 8 mate-in-2). Every one was verified offline with a forced-mate solver; the app judges
  answers with the same solver, so any valid mating line is accepted.
- Progress: wins/draws/losses, highest level beaten, puzzles solved. "Next level" button after you beat the bot.

## Known limits (next milestones)
- 3D pieces are procedural (lathe + extrusion), not modelled meshes.
- The built-in engine is modest. Stockfish (GPL) via JNI is planned for stronger levels and game review.
- Openings explorer (only name detection for now) and Stockfish: not yet.
- Code was not compiled in the authoring environment (no Android SDK there). Expect to fix a few small compile errors on first sync.
