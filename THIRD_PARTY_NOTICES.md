# Third-party notices

## Chess-3D (uploaded by the project owner)
- Source copy: `third_party/Chess-3D/` (without `node_modules`, build output and icons).
- Declared license: **MIT** (its README, "License" section). Credited author in the README: Nayeem (LegendCoder).
- **The archive did not contain the `LICENSE` file that the README points to**, and `src-tauri/Cargo.toml` has an empty
  `license` field. The MIT text below is the standard text; before publishing the app, replace the copyright line with the
  one from the upstream repository's `LICENSE`.
- What this app uses from it: the move / capture / checkmate sounds (`res/raw/snd_move.mp3`, `snd_capture.mp3`,
  `snd_mate.mp3`) and the opening names list (`chess/Openings.kt`, adapted, with Arabic names added).
- What this app does not use: its piece models (the upstream code downloads a GLTF model at run time from
  `jpbruyere/VkChess.net`, whose license is separate and was not checked), its `check.mp3` and `victory.mp3`
  (broken placeholders in the archive, 14 and 17 bytes of text), and its Stockfish files (see below).

```
MIT License

Copyright (c) Chess-3D authors (Nayeem / LegendCoder) - confirm against the upstream LICENSE file

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to
whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
```

## three.js (MIT)
Copyright 2010-2025 three.js authors. Files: `assets/board3d/three.module.min.js`, `three.core.min.js`, and
`RoomEnvironment.js` (from three.js examples). Full text: `third_party/three.js-LICENSE.txt` and
`assets/board3d/LICENSE-three.txt`.

## Stockfish.js (GPL-3.0) - not shipped yet
`third_party/Chess-3D/public/stockfish*` contains Stockfish compiled to JavaScript/WebAssembly. It is **not** included in the
APK. If a later milestone bundles it, the whole app must be released under GPL-3.0 with its source available.

## Original to this app
Piece shapes (vector and 3D), the synthesised `snd_check.wav` and `snd_win.wav`, the board themes and all Kotlin code.
