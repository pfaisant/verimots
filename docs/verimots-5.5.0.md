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
- A folded definition draws no dotted rule under its hidden lines.

## Links

- `b=` holds the letters on the board, with `vue=tiroir`.
- `w=` accepts several words. `t=multi` holds `start=`, `has=`, `end=`. The app opens
  the longest of the three, since its lists take one filter.

## Release

- **Web:** v179 deployed on 24 December 2026 from the M6 (`dashboard/s`, 33 files, two
  new). The previous files are in
  `~/Dev/_agent_work/verimots-web-v178-backup-20261224` on the M6.
- **Google Play:** 5.4.0 (95) went live on 24 December 2026. 5.5.0 (96) was sent for
  review on 25 December 2026, full rollout in the existing countries, notes in French,
  Catalan, English (UK) and Spanish. Google Play publishes it after approval. No
  supported device was lost.
- **Google's first answer:** rejected the same day, "Privacy Policy is not clearly
  labeled". The first heading of the page said "Verimots", and the Play Console still
  held `s.pfa87.cc/confidentialite.html`. The policy's name is now the main heading in
  the four languages, with a data security section, and the Play Console holds
  https://s.hackdict.com/privacy.html. Same build, sent again on 25 December 2026.
  The previous pages are in `~/Dev/_agent_work/verimots-web-v179-backup-20261225` on
  the M6.

| File | SHA-256 |
| --- | --- |
| `verimots-5.5.0-96.aab` | `404ebee47fa563312fb8734aa5b8a85a23194fa75fc403a501aa43ca799a31e2` |
| `verimots-5.5.0.apk` (not published) | `ab7217079d6e6edc33810596cc92d427ceb7920e0c0dc441ddd0f973a356ad76` |
| Upload certificate | `8f41eabd2c423d061abcc8e8545ce656094fd6d76745e64d0cd00e68208e25b2` |

Built on Windows without a key, signed on the M1, where both files are kept in
`~/Dev/verimots-releases/5.5.0-96`.

## Release steps

Done: merge, web deployment, signed build, upgrade test, submission to Google Play.

## Verification

- 330 unit tests, four browser suites (112 checks), about 81,000 checks of the native
  engine (some draws are random, so the count moves a little). The two engines give
  the same total over every word of every list. Debug lint: 0 errors, 7 new warnings
  about plurals, all on numbers above one.
- The service worker of v178, taken from `main`, was run against the new one: the
  offline copy survives, then replaces the old one.
- The signed 5.5.0 installed over 5.4.0 on Android 15 kept a favourite and a missed draw,
  passed the tour, and Android reports the site's links as verified.
- Live site: every versioned file compared with the commit, 20 read-only visits, a
  returning visitor moved from v178 to v179 on the first visit, offline included.
- The app was replayed at 320 and 360 dp, with a large text, on its side and in the
  four languages.

See `tests/board-play.test.mjs`, `scripts/check-words-browser.mjs` and
`android/tests/GameTest.java`.
