package cc.pfa87.ods9;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * A word as it lies on the board: its premium squares, its blanks, and the words
 * a rack makes around letters that are already there. Plain rules on encoded
 * words; board-play.js is the web twin: same totals, same words, same order.
 */
final class BoardPlay {
    static final int RACK_SIZE = 7;
    static final int RACK_BONUS = 50;

    /** What a tile lies on. */
    static final int PLAIN = 0, LETTER_2 = 1, LETTER_3 = 2, WORD_2 = 3, WORD_3 = 4;
    private static final int[] LETTER = {1, 2, 3, 1, 1};
    private static final int[] WORD = {1, 1, 1, 2, 3};

    interface Values {
        int of(char tile);

        /** How many of this tile one game has. */
        default int inBag(char tile) {
            return Integer.MAX_VALUE;
        }
    }

    /** The blanks of a word (bits) once the bag is counted: {@code jokers}, and every letter the
     *  bag has no tile left for (the second Z of PIZZA in French). The {@code run} letters from
     *  {@code at} are on the board already: they come out of the bag first. */
    static int bagBlanks(String word, Values values, int jokers, int at, int run) {
        int blanks = jokers;
        for (int i = 0; i < word.length(); i++) {
            if (i >= at && i < at + run || (blanks & (1 << i)) != 0) continue;
            int before = 0;
            for (int k = 0; k < word.length(); k++) {
                boolean placed = k >= at && k < at + run;
                if (word.charAt(k) == word.charAt(i) && (placed || k < i && (blanks & (1 << k)) == 0)) before++;
            }
            if (before >= values.inBag(word.charAt(i))) blanks |= 1 << i;
        }
        return blanks;
    }

    private BoardPlay() {}

    /** Every letter by its own square, the sum by every word square, then the bonus.
     *  A blank is worth nothing, but the word square under it still counts. */
    static int score(String word, Values values, int[] squares, boolean[] blanks, boolean bonus) {
        int sum = 0;
        int times = 1;
        for (int i = 0; i < word.length(); i++) {
            int square = squares == null ? PLAIN : squares[i];
            if (blanks == null || !blanks[i]) sum += values.of(word.charAt(i)) * LETTER[square];
            times *= WORD[square];
        }
        return sum * times + (bonus ? RACK_BONUS : 0);
    }

    /** The same count as the player would write it: "14 × 2 + 50". */
    static String formula(String word, Values values, int[] squares, boolean[] blanks, boolean bonus) {
        int[] letters = new int[word.length()];
        int times = 1;
        for (int i = 0; i < letters.length; i++) {
            int square = squares == null ? PLAIN : squares[i];
            times *= WORD[square];
            letters[i] = LETTER[square] > 1 ? square : PLAIN;
        }
        return score(word, values, letters, blanks, false) + (times > 1 ? " × " + times : "") + (bonus ? " + " + RACK_BONUS : "");
    }

    /** One way of writing a word: where the board letters fall, which tiles are blanks (bits). */
    static final class Spot {
        final int at;
        final int jokers;
        private final int lost;

        Spot(int at, int jokers, int lost) {
            this.at = at;
            this.jokers = jokers;
            this.lost = lost;
        }

        int[] jokerPlaces() {
            int[] places = new int[Integer.bitCount(jokers)];
            for (int i = 0, n = 0; n < places.length; i++) if ((jokers & (1 << i)) != 0) places[n++] = i;
            return places;
        }
    }

    /** Every way a rack writes the word around the run, the one that costs the fewest
     *  points in blanks first. An empty run is a rack alone. Around the board's letters
     *  the rack adds one tile at least, seven at most. */
    static List<Spot> spots(String word, String run, int[] counts, int blanks, Values values) {
        List<Spot> found = new ArrayList<>(2);
        int placed = word.length() - run.length();
        if (placed < 1 || !run.isEmpty() && placed > RACK_SIZE) return found;
        for (int at = word.indexOf(run); at >= 0; at = run.isEmpty() ? -1 : word.indexOf(run, at + 1)) {
            int[] left = Arrays.copyOf(counts, counts.length);
            int jokers = 0;
            for (int i = 0; i < word.length() && Integer.bitCount(jokers) <= blanks; i++) {
                if (i >= at && i < at + run.length()) continue;
                char tile = word.charAt(i);
                if (tile < left.length && left[tile] > 0) left[tile]--;
                else jokers |= 1 << i;
            }
            if (Integer.bitCount(jokers) > blanks) continue;
            jokers = bagBlanks(word, values, jokers, at, run.length());
            int lost = 0;
            for (int i = 0; i < word.length(); i++) if ((jokers & (1 << i)) != 0) lost += values.of(word.charAt(i));
            found.add(new Spot(at, jokers, lost));
        }
        found.sort((a, b) -> a.lost != b.lost ? a.lost - b.lost : a.at - b.at);
        return found;
    }

    static List<Spot> spots(String word, String run, String rack, Values values) {
        return spots(word, run, counts(rack), blanks(rack), values);
    }

    /** The best way, scored, or null when there is none. */
    static Lexicon.Play around(String word, String run, int[] counts, int blanks, Values values) {
        List<Spot> found = spots(word, run, counts, blanks, values);
        if (found.isEmpty()) return null;
        Spot best = found.get(0);
        boolean[] empty = new boolean[word.length()];
        for (int i : best.jokerPlaces()) empty[i] = true;
        return new Lexicon.Play(word, score(word, values, null, empty, false), best.jokerPlaces(), word.length() - run.length(), best.at);
    }

    private static int[] counts(String rack) {
        int[] counts = new int[256];
        for (int i = 0; i < rack.length(); i++) if (rack.charAt(i) != '?' && rack.charAt(i) < 256) counts[rack.charAt(i)]++;
        return counts;
    }

    static int blanks(String rack) {
        int blanks = 0;
        for (int i = 0; i < rack.length(); i++) if (rack.charAt(i) == '?') blanks++;
        return blanks;
    }

    /** The shortest and the longest word a rack can write, around letters of the board or alone. */
    static int[] lengths(int rack, int run) {
        return new int[]{Math.max(2, run + 1), Math.min(15, run == 0 ? rack : run + Math.min(rack, RACK_SIZE))};
    }

    static void scan(String rack, String run, int min, int max, IntFunction<List<String>> pool, Values values,
                     Consumer<Lexicon.Play> accept) {
        int[] counts = counts(rack);
        int blanks = blanks(rack);
        int[] lengths = lengths(rack.length(), run.length());
        for (int len = Math.min(max, lengths[1]); len >= Math.max(min, lengths[0]); len--) {
            for (String word : pool.apply(len)) {
                if (!word.contains(run)) continue;
                Lexicon.Play play = around(word, run, counts, blanks, values);
                if (play != null) accept.accept(play);
            }
        }
    }
}
