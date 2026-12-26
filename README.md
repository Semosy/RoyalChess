# Royal Chess — milestone 1

Android chess for learning from zero. Kotlin + Jetpack Compose, minSdk 28 (Android 9).

## Build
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

## Known limits (next milestones)
- Pieces are font glyphs, and "3D" is a perspective projection. Real vector pieces and a true 3D camera are next.
- The built-in engine is modest. Stockfish (GPL) via JNI is planned for stronger levels and game review.
- Puzzles, openings library, statistics, sounds: not yet.
- Code was not compiled in the authoring environment (no Android SDK there). Expect to fix a few small compile errors on first sync.
