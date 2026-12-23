package cc.pfa87.ods9;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What to look at after a verdict: one-letter hooks and anagrams of an accepted
 * word, and the closest real words to a refused one. Pure rules on encoded
 * words (one char per tile); web/related.js is the twin: same ranks, same order.
 */
final class RelatedWords {
    static final int NEAR_LIMIT = 8;
    static final int ANAGRAM_LIMIT = 12;
    private static final String VOWELS = "AEIOUY";
    // Letters players most often mistake for one another at the table.
    private static final String[] ALIKE = {
            "CKQS5", "SZÇC", "GJ", "MN", "NÑ4", "BV", "VW", "IY", "FP", "DT", "L26", "R3", "X1"};

    private RelatedWords() {}

    private static boolean alike(char a, char b) {
        if (VOWELS.indexOf(a) >= 0 && VOWELS.indexOf(b) >= 0) return true;
        for (String group : ALIKE) if (group.indexOf(a) >= 0 && group.indexOf(b) >= 0) return true;
        return false;
    }

    static String sortedTiles(String word) {
        char[] tiles = word.toCharArray();
        Arrays.sort(tiles);
        return new String(tiles);
    }

    /** Tiles that make another accepted word when set before (or after) the word. */
    static List<Character> hooks(String word, boolean front, Predicate<String> has, String order) {
        List<Character> out = new ArrayList<>();
        for (int i = 0; i < order.length(); i++) {
            char tile = order.charAt(i);
            if (has.test(front ? tile + word : word + tile)) out.add(tile);
        }
        return out;
    }

    /** Other accepted words made of exactly the same tiles. */
    static List<String> anagrams(String word, List<String> sameLength, int limit) {
        String key = sortedTiles(word);
        int mark = mark(word);
        List<String> out = new ArrayList<>();
        for (String other : sameLength) {
            // Nearly every word stops at this sum: sorting them all is what took time.
            if (mark(other) != mark || other.equals(word) || !sortedTiles(other).equals(key)) continue;
            out.add(other);
            if (out.size() >= limit) break;
        }
        return out;
    }

    /** The same for every order of the same tiles. */
    private static int mark(String word) {
        int sum = 0;
        for (int i = 0; i < word.length(); i++) {
            int tile = word.charAt(i);
            sum += tile * tile * tile;
        }
        return sum;
    }

    /** Accepted words one slip away, the likeliest slips first. */
    static List<String> near(String word, Predicate<String> has, String order, int limit) {
        Map<String, Integer> ranks = new HashMap<>();
        int n = word.length();
        for (int i = 0; i < n; i++) {
            String before = word.substring(0, i);
            String after = word.substring(i + 1);
            char at = word.charAt(i);
            offer(ranks, word, before + after, i > 0 && at == word.charAt(i - 1) ? 0 : i > 0 ? 4 : 6, has);
            if (i > 0) offer(ranks, word, word.substring(0, i - 1) + at + word.charAt(i - 1) + after, 1, has);
            for (int t = 0; t < order.length(); t++) {
                char tile = order.charAt(t);
                offer(ranks, word, before + tile + after, (alike(tile, at) ? 2 : 4) + (i > 0 ? 0 : 2), has);
            }
        }
        for (int i = 0; i <= n; i++) {
            for (int t = 0; t < order.length(); t++) {
                char tile = order.charAt(t);
                boolean twin = (i < n && tile == word.charAt(i)) || (i > 0 && tile == word.charAt(i - 1));
                offer(ranks, word, word.substring(0, i) + tile + word.substring(i), twin ? 0 : i > 0 ? 3 : 5, has);
            }
        }
        List<String> out = new ArrayList<>(ranks.keySet());
        out.sort((a, b) -> {
            int byRank = Integer.compare(ranks.get(a), ranks.get(b));
            return byRank != 0 ? byRank : a.compareTo(b);
        });
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    private static void offer(Map<String, Integer> ranks, String word, String candidate, int rank, Predicate<String> has) {
        if (candidate.equals(word) || candidate.length() < 2 || candidate.length() > 15) return;
        Integer known = ranks.get(candidate);
        if (known != null ? known <= rank : !has.test(candidate)) return;
        ranks.put(candidate, rank);
    }
}
