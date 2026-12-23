package cc.pfa87.ods9;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/** Run with tests/run-game-tests.sh. No emulator or user account required. */
public final class GameTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        checkSelection();
        checkList("fr", "ods", "fise", "ods9", "A??EINS", "MESSAGE", "VERMOTS", "RE.AGIN");
        checkList("en", "wow24", "fise", "wow24", "ALPH?ET", "LETTERS", "WORD*ER");
        checkList("en", "csw", "fise", "yawl", "TOMATO", "LETTER?", "Q??ZZES");
        checkList("es", "rla", "fise", "rla-es", "1O3O", "CA2E", "PIÑ??A", "LLA?NO");
        checkList("es", "rla", "na", "rla-es", "CHO3O", "CA2ES", "KILO", "W?SKY");
        checkList("ca", "disc", "fise", "disc-ca", "CAÇA", "5E", "CO6EGI", "A4?S", "PARAULA");
        System.out.println("Native game checks passed: " + checks);
    }

    private static void checkSelection() {
        RackSelection pick = new RackSelection();
        String rack = "MESSAGE";
        pick.sync(rack, "");
        String word = pick.tap(6);
        pick.sync(rack, word);
        check("E".equals(word) && pick.used.equals(Set.of(6)), "second E tapped");
        pick.sync(rack, pick.tap(1));
        check(pick.used.equals(Set.of(1, 6)), "both Es selected");
        word = pick.tap(1);
        pick.sync(rack, word);
        check("E".equals(word) && pick.used.equals(Set.of(6)), "untap only one E");
        pick.sync(rack, "ME");
        check(pick.used.equals(Set.of(0, 6)), "insertion keeps selected E");
        pick.sync(rack, pick.undo());
        check(pick.used.equals(Set.of(0)), "undo one tile");
        pick.sync(rack, pick.undo());
        check(pick.used.isEmpty() && pick.undo().isEmpty(), "empty undo");
        pick.sync(rack, "MISS");
        check(pick.used.equals(Set.of(0, 2, 3)), "unmatched typed letters");
        word = pick.tap(2);
        check("MIS".equals(word), "remove a tapped letter after unmatched input");

        rack = "A?1?";
        pick.sync(rack, "");
        pick.sync(rack, pick.choose(3, 'T'));
        check(pick.faces.size() == 1 && pick.faces.get(3) == 'T', "second blank selected");
        pick.sync(rack, pick.choose(1, 'X'));
        check(pick.faces.get(3) == 'T' && pick.faces.get(1) == 'X', "two distinct blanks");
        word = pick.choose(3, 'S');
        pick.sync(rack, word);
        check("SX".equals(word) && pick.faces.get(3) == 'S', "reassign in place");
        word = pick.tap(3);
        pick.sync(rack, word);
        check("X".equals(word) && pick.faces.get(1) == 'X', "clear one blank");
        pick.sync(rack, pick.choose(3, 'A'));
        check(pick.used.equals(Set.of(0, 1)) && !pick.faces.containsKey(3), "real tile before blank");
        pick.sync(rack, pick.tap(2));
        check("XA".equals(pick.undo()), "one undo for a digraph");
        pick.sync("M", "M");
        check(pick.faces.isEmpty() && pick.used.equals(Set.of(0)), "new draw resets all indices");

        Random random = new Random(12345);
        for (String sample : new String[]{"", "A", "EEEE", "EEEEEEE?", "BANANAS", "A1Ñ66A2"}) {
            int[] order = new int[sample.length()];
            for (int i = 0; i < order.length; i++) order[i] = i;
            for (int trial = 0; trial < 80; trial++) {
                int[] saved = order.clone();
                int[] next = RackSelection.shuffled(sample, order, random);
                check(Arrays.equals(saved, order), "shuffle cannot mutate the original");
                boolean different = false;
                boolean[] seen = new boolean[order.length];
                for (int i = 0; i < order.length; i++) {
                    check(!seen[next[i]], "shuffle repeated an index");
                    seen[next[i]] = true;
                    different |= sample.charAt(next[i]) != sample.charAt(order[i]);
                }
                check(different || sample.chars().distinct().count() <= 1, "unchanged shuffle");
                order = next;
            }
        }
    }

    private static void checkList(String lang, String dict, String edition, String file, String... racks)
            throws Exception {
        Lexicon lex = new Lexicon(new GZIPInputStream(new FileInputStream(
                "app/src/main/assets/data/" + file + ".txt.gz")), lang, dict, edition);
        lex.activate();
        check(lex.size() > 100_000, "missing dictionary " + dict);
        String dailyKey = "2026-12-13|" + lang + "|" + dict + "|" + edition;
        String daily = lex.dailyWord(dailyKey, 0);
        check(daily.equals(lex.dailyWord(dailyKey, 0)) && lex.has(daily)
                && daily.length() >= 5 && daily.length() <= 8 && lex.score(daily, null) >= 9,
                "daily discovery");
        check(Lexicon.normalize(Lexicon.display(daily)).equals(daily), "daily encoding");
        check(lex.fromRack(lex.displayRack("A??EINS")).rack.equals("A??EINS"), "shared rack with blanks");
        check(lex.fromRack("A???EINS").rack.equals("A??EINS"), "shared rack blank bound");
        check(!lex.has("") && !lex.has(null), "empty lookup");
        for (String rack : racks) checkRack(lex, rack, 2, rack.length());
        Random random = new Random(53);
        for (int len = 2; len <= 15; len++) {
            List<String> words = lex.wordsOfLength(len);
            for (int i = 0; i < 8; i++) {
                String w = words.get(random.nextInt(words.size()));
                check(lex.has(w), "lookup " + w);
            }
            if (len <= 8 || len == 15) {
                String word = words.get(random.nextInt(words.size()));
                checkRack(lex, word, len, len + 1);
                checkRack(lex, "?" + word.substring(1), Math.max(2, len - 1), len);
            }
        }
        if ("ods".equals(dict)) {
            Lexicon.Play p = lex.probe("ARSENIC", "A??EINS");
            check(p != null && p.pts() == 55 && Arrays.equals(p.jokers, new int[]{1, 6}), "joker bingo");
            checkRack(lex, "AERTIONSPLUMEF??", 9, 20);
            check(lex.anagrams("A", 0, 9).isEmpty(), "short rack");
        }
        if ("rla".equals(dict)) {
            check(Lexicon.normalize("CHORRO").equals("fise".equals(edition) ? "1O3O" : "CHO3O"), "CH/RR");
            check(Lexicon.normalizeRack(lex.displayRack("LLRR")).equals("LLRR"), "single tile separators");
            check(lex.has("KILO"), "FISE still includes K for word checks");
            boolean fise = "fise".equals(edition);
            check(lex.unplayable("KILO") == fise, "FISE K/W");
            check((lex.probe("KILO", "?ILO") == null) == fise, "FISE blank restriction");
            check(lex.displayRack("LL").equals("L·L"), "separate L tiles");
        }
        if ("disc".equals(dict)) {
            check("CO6EGI".equals(Lexicon.normalize("col·legi")), "Catalan geminate");
            check("CAÇA".equals(Lexicon.normalize("caça")), "Catalan Ç");
            check(lex.probe("COL·LEGI", "COL·LEGI").pts() == 18, "Catalan tile points");
        }
        if (!"rla".equals(dict)) check(lex.displayRack("LLRR").equals("LLRR"), "plain rack display");
        for (String preset : new String[]{"all", "seven", "eight", "plusOne", "joker", "hard", "small"}) {
            Lexicon.Deal d = lex.training(preset, 6);
            check(!d.catalog.isEmpty(), "empty preset " + preset);
            if ("plusOne".equals(preset)) check(d.bonusIndex == 7 && d.rack.length() == 8, "bonus");
            if ("joker".equals(preset)) check(d.rack.contains("?"), "blank missing");
            for (Lexicon.Play p : d.catalog) {
                int len = p.word.length();
                check("small".equals(preset) ? len == 2 || len == 3 :
                        "all".equals(preset) ? len >= 6 : len == d.rack.length(), "preset length");
            }
        }
        check(!lex.kidsDeal().catalog.isEmpty(), "beginner catalog");
        check(!lex.challenge().catalog.isEmpty(), "challenge catalog");
        System.out.println(dict + "/" + edition + " · " + lex.size() + " words");
    }

    /** Independent brute-force solver. Remove each letter or the next blank
     *  from a string, with no masks or shared scratch state. */
    private static void checkRack(Lexicon lex, String rack, int min, int max) {
        String tiles = rack.replace('.', '?').replace('*', '?');
        List<Lexicon.Play> expected = new ArrayList<>();
        for (int len = min; len <= Math.min(max, rack.length()); len++) {
            for (String word : lex.wordsOfLength(len)) {
                String left = tiles;
                Set<Integer> blanks = new HashSet<>();
                int i = 0;
                for (; i < word.length(); i++) {
                    int at = left.indexOf(word.charAt(i));
                    if (at < 0) {
                        at = left.indexOf('?');
                        if (at < 0) break;
                        blanks.add(i);
                    }
                    left = left.substring(0, at) + left.substring(at + 1);
                }
                if (i == word.length()) {
                    expected.add(new Lexicon.Play(word, lex.score(word, blanks),
                            blanks.stream().mapToInt(Integer::intValue).sorted().toArray()));
                }
            }
        }
        expected.sort(Comparator.comparingInt(Lexicon.Play::pts).reversed()
                .thenComparingInt(p -> -p.word.length()).thenComparing(p -> p.word));
        List<Lexicon.Play> actual = lex.anagrams(rack, min, max);
        check(actual.size() == expected.size(), "count for " + rack);
        Lexicon.Matches limited = lex.rackMatches(rack, min, max, 5);
        check(limited.total == actual.size(), "truncated total " + rack);
        int[] seen = new int[16];
        for (int i = 0; i < expected.size(); i++) {
            Lexicon.Play want = expected.get(i);
            Lexicon.Play got = actual.get(i);
            check(want.word.equals(got.word) && want.pts() == got.pts() && Arrays.equals(want.jokers, got.jokers),
                    "wrong play for " + rack + " at " + i);
            int len = got.word.length();
            if (seen[len] < 5) check(limited.groups.get(len).get(seen[len]).word.equals(got.word), "top five");
            seen[len]++;
        }
        check(Arrays.equals(seen, limited.counts), "per-length counts");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }
}
