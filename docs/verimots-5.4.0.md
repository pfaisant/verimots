# Verimots Android 5.4.0 (95) and web v178

The web and landing changes are tested in a local browser, the app on an
Android 15 emulator.

## Web

- **Ranking fits its window.** The board turns pages instead of scrolling: the
  number of rows follows the window, the arrows stay in place, and the viewer's
  own rows are pinned under the list and lead to their page. The filters share
  the title's line on a computer.
- After a verdict: one-letter hooks, anagrams, or the closest words to a refused
  one. They are folded at every new verdict, and stay open only on the way back
  to a word they were opened for.
- Listes searches the words that begin, end or contain, alone or combined, and a
  word opened from there has a way back. This was the "advanced mode" of Options,
  which answered "could not load the list" in production except for "Combiner".
  The switch is gone; its links (`adv=1&t=prefix`) open in Listes.
- `?` in a word is one letter at that place. A listed word the tiles cannot make
  is amber, neither accepted nor refused.
- A player name is asked over a ranked game only, and can be refused.
- Bingo is passed in two taps. Shared links carry the word list, and a shared
  draw opens as it was sent.
- "What can I play with these letters?" has a way back to the word. The lengths
  offered in My letters go up to the number of letters written.
- "l’eau" in a definition leads to "eau". The Combinaisons rules say that its
  words are ranked, and from which length they count.

## Android

- The checker shows its three tools at once (one word, my letters, lists). The
  "advanced mode" switch is gone from Options.
- Words are grouped by length, 40 at a time, with every match counted.
- Hooks, anagrams, close words, `?` patterns and the amber verdict, as on the web.
- A word opened from a list, a rack, a definition or a game has a way back.
- Pass, give up and reveal are buttons under the letters, no longer in the menu.
  They wrap on a narrow phone. The game starts at the top of the screen.
- The way back sits at the top of the checker, above the search field. One key
  adds a blank instead of two.
- Everything to tap is at least 48 dp; the tools and the name dialog make room
  for a large text.
- The lengths offered in My letters go up to 15, as the letters allow, and the
  chosen one stays in view.
- Links open the page, the word list and the set of tiles they were written with,
  and a search in the lists (`vue=lists&w=CHEV&t=suffix`), as on the web.
- The words opened, the way back and the open groups survive a restart of the
  screen (another language, a larger text).
- A ranked game asks for a name each time it comes on screen without one. A
  browser sign-in that was given up no longer blocks that question.
- Lists search the letters as they are written (an L also begins LLAMA) and show
  the words the tiles cannot make, marked as such.
- A compound root ("porte-avion") opens in its definition panel, with a way back.
- On its side, the phone keeps room for the answer: the word is written beside the
  three tools, and the game's row is no longer cut off.
- The beginners' game has its own rules.
- French says "vous", except in the beginners' game.

## Release steps

1. Merge `improve/20261222-web-landing-apk`, then deploy `web/` and `landing/`
   from the M6 mirror. The server modules are unchanged.
2. Build 5.4.0, sign it on the M1 with the original key, test the upgrade from
   5.3.1, then submit to Google Play. `web/apk.json` still serves 5.1.1 (89).
3. The landing page keeps its previous app pictures until Google Play serves
   5.4.0. The new ones, and the taller phone frame, come in their own change.

## Verification

See `scripts/check-board-browser.mjs` (ranking), `scripts/check-words-browser.mjs`
(checker), `tests/` and `android/tests/GameTest.java`.
