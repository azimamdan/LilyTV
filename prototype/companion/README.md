# PROTOTYPE: the phone companion

Throwaway HTML for [Select the look of the companion](https://github.com/azimamdan/LilyTV/issues/17). Never merge it, and do not copy it into the app.

Run `node build.mjs` and open a file in `out/`:

- `states.html`: each phone screen in the selected look (A, picture of the TV).
- `tv.html`: "Phones", "Add a phone" and the approval on the TV, with a phone beside it.
- `variants.html`: the three layouts. B and C were not selected.
- `phone.html`: the companion at full size. Options after `#`: `scr`, `v`, `size`, `home`, `nuvio=0`, `net=0`.

Tests, each with the path to `playwright-core`: `check.mjs` (sizes, touch areas, large text), `flow.mjs` (keyboard, pairing, focus, contrast), `qrcheck.mjs` (reads the QR code; needs `jsqr`, `pngjs` and `qrcode-generator`).

- Apps, films, people and phones are invented. The address is a documentation address, and the code in the QR is an example.
- Font: Atkinson Hyperlegible Next, Latin subset, SIL Open Font License 1.1 (`OFL.txt`). `tmdb.svg` is the official logo of TMDB, in white as its rules allow.
