# Verimots web v179 and Android 5.5.0 (96)

The web part is tested in a local browser, the app on an Android 15 emulator.

## Web and Android

- **The score of a word as it is played.** Under an accepted word, touch a tile and
  give it its square (L×2, L×3, M×2, M×3) or make it a joker, and add the 50 points
  of seven tiles placed. A joker counts 0, on any square, and the square still counts
  for the word. The sum is written out as soon as there is one: "24 + 50 = 74 pts".
- **Points of a real game.** When a word needs more of a letter than the bag holds, the
  joker is set by itself and a line says why: PIZZA is 15 points in French, not 25. This
  goes for every score shown (up to 7,600 words in a list), and for the letters of a
  rack with its jokers. The pools that pick the
  word of the day keep the old count, so the word stays the same everywhere.
- **My letters plus letters on the board.** The field "Sur le plateau" takes letters
  that follow each other on the board. The words are the ones that use them with at
  most seven tiles of the rack. The board letter is marked in each word, and a word
  opened from there says which tile was already placed, or lets it be the other one.
  The 50 points are offered only when seven tiles leave the rack.
- **Several words in one check.** "CHEVAL EX AIZ" gives one verdict for the play and
  one line for each word. A letter alone at the end is a word being typed.
- Only the lengths the letters can make are offered.
- The word is selected on return to the field, so the next one replaces it.
- `L.L` and `L-L` are read as the Catalan `L·L`.

## Web only

- Lists: begins, contains and ends, combined, are kept in the address, and the word
  opened from them leads back to the search.
- The word list changes in place, under the field.
- A long word is never cut. The daily word stays on one row up to 8 letters.
- A comma or a dash typed slowly means the same as pasted ("CHEVAL,EX", "COL-LEGI").
- A link to a word says that the list is loading, where the page used to stay empty.
- The WhatsApp message carries the score of the card, joker and bonus included.
- **Offline copy.** v178 and before delete every cache named `verimots-v<n>` that is not
  theirs, a newer version waiting its turn included. The cache is now
  `verimots-app-179`, out of their reach, and a version never touches a newer one.
- The manifest offers two shortcuts, "check" and "my letters".
- `assetlinks.json` carries the keys Google Play signs with. Without them, a link to
  the site did not open the app installed from Google Play.

## Android only

- Shortcuts on the launcher icon: check a word, my letters.
- A long word takes two even rows. The counted score survives a restart of the screen.
- On its side, the phone shows the tabs in the header and the word keeps the height.
- Enter hides the keyboard, and over 15 letters the app says why there is no answer.
- In a full field, the `L·L` key no longer writes half a tile.

## Links

- `b=` holds the letters on the board, with `vue=tiroir`.
- `w=` accepts several words. `t=multi` holds `start=`, `has=`, `end=`. The app opens
  the longest of the three, since its lists take one filter.

## Release steps

1. Merge `improve/20261223-board-score`, then deploy `web/` from the M6 mirror. Two
   files are new: `board-play.js` and `word-score.js`.
2. Check that `https://s.hackdict.com/.well-known/assetlinks.json` serves the
   new keys.
3. Once 5.4.0 is live on Google Play: build 5.5.0, sign it on the M1, test
   the upgrade from 5.4.0, then submit it.

## Verification

- 330 unit tests, four browser suites (112 checks), about 81,000 checks of the native
  engine (some draws are random, so the count moves a little). The two engines give
  the same total over every word of every list. Debug lint: 0 errors, 7 new warnings
  about plurals, all on numbers above one.
- The service worker of v178, taken from `main`, was run against the new one: the
  offline copy survives, then replaces the old one.
- The shrunk release build, signed with a test key, passed the same tour as the debug one.
- The app was replayed at 320 and 360 dp, with a large text, on its side and in the
  four languages.

See `tests/board-play.test.mjs`, `scripts/check-words-browser.mjs` and
`android/tests/GameTest.java`.
