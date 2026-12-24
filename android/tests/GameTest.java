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
        checkWords();
        checkBoard();
        System.out.println("Native game checks passed: " + checks);
    }

    /** The same examples as tests/board-play.test.mjs: the app and the web agree. */
    private static void checkBoard() throws Exception {
        Lexicon fr = open("fr", "ods", "ods9");
        BoardPlay.Values value = fr::value;
        check(BoardPlay.score("JOKER", value, null, null, false) == 21, "plain word");
        check(BoardPlay.score("JOKER", value, new int[]{0, 0, 2, 0, 0}, null, false) == 41, "letter x3");
        check(BoardPlay.score("JOKER", value, new int[]{1, 0, 0, 0, 3}, null, false) == 58, "letter x2, word x2");
        check(BoardPlay.score("JOKER", value, new int[]{3, 0, 0, 0, 4}, null, false) == 126, "word x2 and x3");
        check(BoardPlay.score("LETTRES", value, new int[]{0, 0, 0, 3, 0, 0, 0}, null, true) == 64, "word x2, then the bonus");
        boolean[] k = {false, false, true, false, false};
        check(BoardPlay.score("JOKER", value, new int[]{0, 0, 2, 0, 0}, k, false) == 11, "blank on letter x3");
        check(BoardPlay.score("JOKER", value, new int[]{0, 0, 3, 0, 0}, k, false) == 22, "blank on word x2");
        check(Lexicon.several("cheval ex, ai").equals(Arrays.asList("CHEVAL", "EX", "AI")), "three words at once");
        check(Lexicon.several("CHEVAL E").equals(Arrays.asList("CHEVAL")), "the last one is being typed");
        check(Lexicon.several("CHEVAL ").isEmpty() && Lexicon.several("CHEVAL").isEmpty() && Lexicon.several("S ABSTENIR").isEmpty(), "one word stays one word");
        check(fr.tableScore("KAYAK") == 22 && fr.tableScore("PIZZA") == 15 && fr.tableScore("CHEVAL") == 14, "one K, one Z in the bag");
        check(fr.bagBlanks("BUZZEZ") == (1 << 3 | 1 << 5), "two blanks at once");
        check(best(fr.rackMatches("PIZZA", 5, 5, 5)).equals("PIZZA 15 4"), "a rack cannot hold two Z");
        check(best(fr.rackMatches("KAYAK", 5, 5, 5)).equals("KAYAK 22 5"), "nor two K");
        check(best(fr.rackMatches("PIZA?", 5, 5, 5)).equals("PIZZA 15 4"), "the player's own blank is enough");
        check(best(fr.boardMatches("KAYA", "K", 5, 5, 5)).equals("KAYAK 22 5"), "the board holds the K already");
        checkAround(fr, "AERTINS", "E", "ARENITES 58", "8:15 7:57 6:116 5:117 4:66 3:22 2:7");
        checkAround(fr, "AERTIN?", "K", "KERATINE 66", "8:1 7:15 6:33 5:60 4:78 3:25 2:1");
        checkAround(fr, "AEIRS??", "E", "ABRITEES 56", "8:475 7:1917 6:2906 5:2249 4:834 3:179 2:18");
        int[] counts = new int[256];
        counts['A'] = 1;
        Lexicon.Play papa = BoardPlay.around("PAPA", "PA", counts, 1, value);
        check(papa.jokers.length == 1 && papa.jokers[0] == 2 && papa.used == 2, "a run found twice");
        check(BoardPlay.around("CHAT", "CHAT", counts, 0, value) == null, "the board alone is no play");
        check(BoardPlay.formula("JOKER", value, new int[]{1, 0, 0, 0, 3}, null, false).equals("29 × 2"), "the sum as written");
        check(BoardPlay.formula("LETTRES", value, new int[]{3, 0, 0, 4, 0, 0, 0}, new boolean[]{false, true, false, false, false, false, false}, true).equals("6 × 6 + 50"), "blank, two word squares, bonus");
        checkAround(fr, "TATIONS", "S", "ATTISONS 58", "8:2 7:7 6:19 5:32 4:38 3:15 2:4");
        check(fr.boardMatches("S", "CHAT", 2, 15, 5).groups.get(5).get(0).word.equals("CHATS"), "one tile is a play");
        List<BoardPlay.Spot> two = BoardPlay.spots("ARENITES", "E", "AERTINS", value);
        check(two.size() == 2 && two.get(0).at == 2 && two.get(1).at == 6, "either E can be the board's");
        List<BoardPlay.Spot> alone = BoardPlay.spots("JUKEBOX", "", "JUKEBO?", value);
        check(alone.size() == 1 && alone.get(0).jokers == 1 << 6, "a rack alone keeps its blank");
        check(BoardPlay.lengths(7, 4)[0] == 5 && BoardPlay.lengths(7, 4)[1] == 11 && BoardPlay.lengths(12, 10)[1] == 15 && BoardPlay.lengths(9, 0)[1] == 9, "lengths in reach");
        Lexicon es = open("es", "rla", "rla-es");
        check(es.boardMatches("AMA", Lexicon.normalize("L"), 2, 15, 200).groups.get(4).stream().noneMatch(play -> play.word.equals(Lexicon.normalize("LLAMA"))), "an L is not half of LL");
        check(es.tableScore(Lexicon.normalize("CHORRO")) == es.score(Lexicon.normalize("CHORRO"), null), "CHORRO needs no blank");
        check(BoardPlay.score(Lexicon.normalize("CHORRO"), es::value, new int[]{2, 0, 0, 0}, null, false) == 25, "CH on one square");
        Lexicon ca = open("ca", "disc", "disc-ca");
        for (String typed : new String[]{"COL-LEGI", "col.legi", "COL·LEGI"}) check(ca.has(Lexicon.normalize(typed)) && Lexicon.normalize(typed).length() == 6, typed);
        check(BoardPlay.score(Lexicon.normalize("CANYA"), ca::value, new int[]{0, 0, 1, 0}, null, false) == 24, "NY on one square");
    }

    /** "PIZZA 15 4": the first word, its points, where its blanks are. */
    private static String best(Lexicon.Matches found) {
        Lexicon.Play play = found.groups.get(5).get(0);
        StringBuilder out = new StringBuilder(play.word + " " + play.pts());
        for (int i : play.jokers) out.append(" ").append(i + 1);
        return out.toString();
    }

    private static void checkAround(Lexicon lex, String rack, String run, String best, String counts) {
        Lexicon.Matches found = lex.boardMatches(rack, run, 2, 15, 5);
        StringBuilder shown = new StringBuilder();
        Lexicon.Play first = null;
        for (int len = 15; len >= 2; len--) {
            if (found.counts[len] == 0) continue;
            if (first == null) first = found.groups.get(len).get(0);
            shown.append(shown.length() == 0 ? "" : " ").append(len).append(':').append(found.counts[len]);
        }
        check(shown.toString().equals(counts), rack + " + " + run + ": " + shown);
        check(first != null && (first.word + " " + first.pts()).equals(best), rack + " + " + run + " starts with " + (first == null ? "nothing" : first.word + " " + first.pts()));
    }

    private static Lexicon open(String lang, String dict, String file) throws Exception {
        return new Lexicon(new GZIPInputStream(new FileInputStream(
                "app/src/main/assets/data/" + file + ".txt.gz")), lang, dict, "fise").activate();
    }

    /** Counts straight from the list's file: the words as they are written, whatever their tiles. */
    private static int written(String file, java.util.function.Predicate<String> fits) throws Exception {
        int count = 0;
        try (java.io.BufferedReader rows = new java.io.BufferedReader(new java.io.InputStreamReader(new GZIPInputStream(
                new FileInputStream("app/src/main/assets/data/" + file + ".txt.gz")), java.nio.charset.StandardCharsets.UTF_8))) {
            for (String word; (word = rows.readLine()) != null; ) {
                if (fits.test(word) && word.length() > 1 && Lexicon.normalize(word).length() <= 15) count++;
            }
        }
        return count;
    }

    private static int listed(Lexicon lex, String mode, String query) {
        int count = 0;
        for (Lexicon.Group group : lex.list(mode, Lexicon.normalize(query), 5)) count += group.total;
        return count;
    }

    private static List<String> shown(List<String> words) {
        List<String> out = new ArrayList<>();
        for (String word : words) out.add(Lexicon.display(word));
        return out;
    }

    private static List<String> near(Lexicon lex, String word) {
        return shown(RelatedWords.near(Lexicon.normalize(word), w -> lex.has(w) && !lex.unplayable(w),
                lex.blankLetters(), RelatedWords.NEAR_LIMIT));
    }

    private static String hooks(Lexicon lex, String word, boolean front) {
        StringBuilder out = new StringBuilder();
        for (char tile : RelatedWords.hooks(Lexicon.normalize(word), front,
                w -> lex.has(w) && !lex.unplayable(w), lex.blankLetters())) {
            if (out.length() > 0) out.append(' ');
            out.append(Lexicon.tileGlyph(tile));
        }
        return out.toString();
    }

    /** The same examples as tests/related.test.mjs: the app and the web agree. */
    private static void checkWords() throws Exception {
        Lexicon fr = open("fr", "ods", "ods9");
        check("ADRESSE".equals(near(fr, "ADRESE").get(0)), "near ADRESE");
        check("QUOTIDIEN".equals(near(fr, "QUOTTIDIEN").get(0)), "near QUOTTIDIEN");
        check("ORTHOGRAPHE".equals(near(fr, "ORTOGRAPHE").get(0)), "near ORTOGRAPHE");
        check(near(fr, "XQZKW").isEmpty(), "nothing near XQZKW");
        check(near(fr, "CHEVALX").size() <= RelatedWords.NEAR_LIMIT && !near(fr, "CHEVALX").contains("CHEVALX"), "near CHEVALX");
        check(hooks(fr, "CHEVAL", true).isEmpty() && "A E".equals(hooks(fr, "CHEVAL", false)), "hooks CHEVAL");
        check(RelatedWords.anagrams("AZERTY", fr.wordsOfLength(6), 12).equals(List.of("TRAYEZ")), "anagrams AZERTY");
        check(RelatedWords.anagrams("KIWI", fr.wordsOfLength(4), 12).equals(List.of("WIKI")), "anagrams KIWI");

        check(Lexicon.normalize("cœur").equals("COEUR") && fr.has(Lexicon.normalize("Œuf")), "ligature oe");
        check(Lexicon.normalize("ex æquo").equals("EXAEQUO"), "ligature ae");
        check(Lexicon.normalizeRack("a?b??").equals("A?B?"), "a rack has two blanks");
        check(Lexicon.normalizePattern("j?k?b.*").equals("J?K?B??"), "a pattern has as many as needed");

        List<Lexicon.Group> found = fr.list("pattern", "JUKEBO?", 40);
        check(found.size() == 1 && found.get(0).words.equals(List.of("JUKEBOX")), "pattern JUKEBO?");
        check(fr.list("pattern", "XX??XX", 40).isEmpty(), "pattern without a word");
        found = fr.list("short", "", 40);
        check(found.size() == 2 && found.get(0).length == 2 && found.get(0).words.size() == 40
                && found.get(0).total == fr.wordsOfLength(2).size()
                && found.get(1).total == fr.wordsOfLength(3).size(), "short words");
        for (Lexicon.Group group : fr.list("prefix", "AB", 40)) {
            check(group.words.size() == Math.min(40, group.total), "prefix kept");
            for (String word : group.words) check(word.startsWith("AB") && word.length() == group.length, "prefix " + word);
        }
        check(fr.list("suffix", "ING", 5).get(0).words.get(0).endsWith("ING"), "suffix");
        check(fr.list("has", "WHISK", 5).get(0).words.get(0).contains("WHISK"), "contains");
        check(fr.list("prefix", "", 40).isEmpty(), "an empty search lists nothing");

        Lexicon en = open("en", "wow24", "wow24");
        check("RECEIVE".equals(near(en, "RECIEVE").get(0)), "near RECIEVE");
        check(hooks(en, "ZA", true).isEmpty() && "G P S X".equals(hooks(en, "ZA", false)), "hooks ZA");
        Lexicon es = open("es", "rla", "rla-es");
        check("HABER".equals(near(es, "HAVER").get(0)), "near HAVER");
        check("A O".equals(hooks(es, "PERO", true)) && "L S".equals(hooks(es, "PERO", false)), "hooks PERO");
        check(es.list("pattern", Lexicon.normalizePattern("CABA?O"), 40).get(0).words.contains(Lexicon.normalize("CABALLO")), "a ? is one tile, LL included");
        // As on the web: the letters as they are written, in every word of the list.
        check(listed(es, "prefix", "L") == written("rla-es", w -> w.startsWith("L")), "an L also begins LLAMA");
        check(listed(es, "prefix", "LL") == written("rla-es", w -> w.startsWith("LL")), "words in LL");
        check(listed(es, "suffix", "L") == written("rla-es", w -> w.endsWith("L")), "words ending in L");
        check(listed(es, "has", "CKE") == written("rla-es", w -> w.contains("CKE")), "CKE inside a word");
        check(es.list("prefix", "KIL", 40).get(0).words.contains("KILO") && es.unplayable("KILO"), "KILO is listed");
        check(es.list("pattern", "KIL?", 40).isEmpty(), "a pattern only finds words the tiles can write");
        Lexicon ca = open("ca", "disc", "disc-ca");
        check("CAVALL".equals(near(ca, "CAVAL").get(0)), "near CAVAL");
        check(listed(ca, "prefix", "N") == written("disc-ca", w -> w.startsWith("N")), "an N also begins NYAM");
        check(listed(ca, "has", "L·L") == written("disc-ca", w -> w.contains("L·L")), "words with L·L");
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
        // The same sums as tests/board-play.test.mjs: every word of the list, with the tiles of one game.
        long worth = 0;
        for (int len = 2; len <= 15; len++) for (String word : lex.wordsOfLength(len)) worth += lex.tableScore(word);
        long expected = "ods".equals(dict) ? 6245101 : "wow24".equals(dict) ? 2842358 : "disc".equals(dict) ? 8973922
                : "rla".equals(dict) ? ("fise".equals(edition) ? 9634362 : 9454863) : worth;
        check(worth == expected, dict + " counted with one bag: " + worth);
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
            seen[got.word.length()]++;
        }
        check(Arrays.equals(seen, limited.counts), "per-length counts");
        // "Mes lettres" counts with one bag, whatever the letters typed: the best five of each length.
        for (int len = 2; len < limited.groups.size(); len++) {
            int length = len;
            List<Lexicon.Play> best = new ArrayList<>();
            for (Lexicon.Play play : expected) {
                if (play.word.length() != length) continue;
                int[] left = new int[256];
                Set<Integer> blanks = new HashSet<>();
                for (int i : play.jokers) blanks.add(i);
                for (int i = 0; i < length; i++) {
                    char tile = play.word.charAt(i);
                    if (!blanks.contains(i) && ++left[tile] > lex.table.inBag(tile)) blanks.add(i);
                }
                best.add(new Lexicon.Play(play.word, lex.score(play.word, blanks), blanks.stream().mapToInt(Integer::intValue).sorted().toArray()));
            }
            best.sort(Comparator.comparingInt(Lexicon.Play::pts).reversed().thenComparing(p -> p.word));
            for (int i = 0; i < Math.min(5, best.size()); i++) {
                Lexicon.Play got = limited.groups.get(length).get(i);
                check(best.get(i).word.equals(got.word) && best.get(i).pts() == got.pts() && Arrays.equals(best.get(i).jokers, got.jokers),
                        "best " + length + " letters of " + rack + " at " + i);
            }
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }
}
