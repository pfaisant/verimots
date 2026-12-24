package cc.pfa87.ods9;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.TimeZone;
import java.util.zip.GZIPInputStream;

/**
 * Word list + tile model. Internally every word and rack is a tile-encoded
 * string: one char per tile. Multi-character tiles are folded to digits —
 * '1' = CH, '2' = LL, '3' = RR (Spanish), '4' = NY, '5' = QU, '6' = L·L
 * (Catalan) — so lengths, joker indexes and shuffles stay tile-correct;
 * {@link #display} turns them back into letters for the UI.
 *
 * Two Spanish tile sets exist: international FISE (100 tiles, CH/LL/RR, no
 * K/W, a blank may not stand for K/W) and North America (103 tiles, K/W,
 * LL/RR but no CH tile). See {@link Dict#esEdition}.
 *
 * Catalan has one 100-tile set: NY, QU and L·L are single tiles and Ç is a
 * letter of its own; there is no K, W or Y tile, and the Q tile is played as
 * QU. No Catalan tile run is ambiguous, so a Catalan rack needs no '·'
 * separator — there the interpunct belongs to the L·L tile itself.
 */
public final class Lexicon {
    public static final char CH = '1';
    public static final char LL = '2';
    public static final char RR = '3';
    public static final char NY = '4';
    public static final char QU = '5';
    public static final char GEM = '6';
    public static final char SEP = '·';
    private static final String ALPHABET = "ABCDEFGHIJKLMNÑOPQRSTUVWXYZ123Ç456";
    //                                      A  B  C  D  E   F  G  H  I  J  K   L  M  N  Ñ  O  P  Q   R  S  T  U  V  W   X   Y   Z   CH LL RR Ç  NY QU L·L
    public static final int[] VAL = {
        1, 3, 3, 2, 1, 4, 2, 4, 1, 8, 10, 1, 2, 1, 0, 1, 3, 8, 1, 1, 1, 1, 4, 10, 10, 10, 10, 0, 0, 0, 0, 0, 0, 0
    };
    private static final int[] VAL_EN = {
        1, 3, 3, 2, 1, 4, 2, 4, 1, 8, 5, 1, 3, 1, 0, 1, 3, 10, 1, 1, 1, 1, 4, 4, 8, 4, 10, 0, 0, 0, 0, 0, 0, 0
    };
    /** International (FISE): no K/W tiles; CH 5, LL 8, RR 8. */
    private static final int[] VAL_ES = {
        1, 3, 3, 2, 1, 4, 2, 4, 1, 8, 0, 1, 3, 1, 8, 1, 3, 5, 1, 1, 1, 1, 4, 0, 8, 4, 10, 5, 8, 8, 0, 0, 0, 0
    };
    /** North America: K/W 8, J 6, C 2, Q 8; no CH tile. */
    private static final int[] VAL_ES_NA = {
        1, 3, 2, 2, 1, 4, 2, 4, 1, 6, 8, 1, 3, 1, 8, 1, 3, 8, 1, 1, 1, 1, 4, 8, 8, 4, 10, 0, 8, 8, 0, 0, 0, 0
    };
    /** Catalan: no K/W/Y and no bare Q tile; Ç 10, NY 10, QU 8, L·L 10. */
    private static final int[] VAL_CA = {
        1, 3, 2, 2, 1, 4, 3, 8, 1, 8, 0, 1, 2, 1, 0, 1, 3, 0, 1, 1, 1, 1, 4, 0, 10, 0, 8, 0, 0, 0, 10, 10, 8, 10
    };
    private static final int[] BAG = {
        9, 2, 2, 3, 15, 2, 2, 2, 8, 1, 1, 5, 3, 6, 0, 6, 2, 1, 6, 6, 6, 6, 2, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0
    };
    private static final int[] BAG_EN = {
        9, 2, 2, 4, 12, 2, 3, 2, 9, 1, 1, 4, 2, 6, 0, 8, 2, 1, 6, 4, 6, 4, 2, 2, 1, 2, 1, 0, 0, 0, 0, 0, 0, 0
    };
    /** 98 letter tiles + 2 blanks = 100. */
    private static final int[] BAG_ES = {
        12, 2, 4, 5, 12, 1, 2, 2, 6, 1, 0, 4, 2, 5, 1, 9, 2, 1, 5, 6, 4, 5, 1, 0, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0
    };
    /** 101 letter tiles + 2 blanks = 103. */
    private static final int[] BAG_ES_NA = {
        11, 3, 4, 4, 11, 2, 2, 2, 6, 2, 1, 4, 3, 5, 1, 8, 2, 1, 4, 7, 4, 6, 2, 1, 1, 1, 1, 0, 1, 1, 0, 0, 0, 0
    };
    /** 98 letter tiles + 2 blanks = 100 (Federació Internacional d'Scrabble en Català). */
    private static final int[] BAG_CA = {
        12, 2, 3, 3, 13, 1, 2, 1, 8, 1, 0, 4, 3, 6, 0, 5, 2, 0, 8, 8, 5, 4, 1, 0, 1, 0, 1, 0, 0, 0, 1, 1, 1, 1
    };
    private static final String HARD_DEFAULT = "JKÑQWXYZ";
    private static final String HARD_ES = "JÑQXYZ123";
    private static final String HARD_ES_NA = "JKÑQWXYZ23";
    /** Every Catalan tile worth 8 or more. */
    private static final String HARD_CA = "ÇHJXZ456";

    public static final class Play {
        public final String word;
        public final int score;
        public final int[] jokers;
        /** Tiles that leave the rack: all of them, but for a word written around the board's. */
        final int used;
        /** Where the board's letters start in the word; -1 when they are all from the rack. */
        final int at;

        Play(String word, int score, int[] jokers) {
            this(word, score, jokers, word.length(), -1);
        }

        Play(String word, int score, int[] jokers, int used, int at) {
            this.word = word;
            this.score = score;
            this.jokers = jokers;
            this.used = used;
            this.at = used < word.length() ? at : -1;
        }

        public int pts() {
            return score + (used == BoardPlay.RACK_SIZE ? BoardPlay.RACK_BONUS : 0);
        }
    }

    public static final class Deal {
        public final String category;
        public final String rack;
        public final List<Play> catalog;

        public final String seed;
        public final int bonusIndex;

        Deal(String category, String rack, List<Play> catalog) {
            this(category, rack, catalog, "", -1);
        }

        Deal(String category, String rack, List<Play> catalog, String seed) {
            this(category, rack, catalog, seed, -1);
        }

        Deal(String category, String rack, List<Play> catalog, String seed, int bonusIndex) {
            this.category = category;
            this.rack = rack;
            this.catalog = catalog;
            this.seed = seed == null ? "" : seed;
            this.bonusIndex = bonusIndex;
        }
    }

    private static volatile Lexicon instance;
    private final String lang;
    private final String dict;
    private final String edition;
    private final boolean chTile;
    private final int[] val;
    private final int[] bag;
    private final boolean[] hardMask = new boolean[ALPHABET.length()];
    // Reuse the strings in the length buckets. A sorted array of references avoids
    // a hash table entry per word (over 600,000 for RLA) for one lookup per edit.
    private final ArrayList<String> lookup = new ArrayList<>();
    // Only index lengths used by the games. Longer checker queries still work
    // without paying for masks on the several hundred thousand longer words.
    private final long[][] tileMasks = new long[9][];
    private final ArrayList<String> hardSevens = new ArrayList<>();
    private final ArrayList<String> discoverPool = new ArrayList<>();
    @SuppressWarnings("unchecked")
    private final ArrayList<String>[] byLen = new ArrayList[16];
    // Every word of the list by length, those the tiles cannot write included
    // (K and W on the international Spanish set). The same lists as byLen elsewhere.
    private final ArrayList<String>[] listed;
    private final Random rng = new Random();
    private ArrayList<String> bingo;
    private ArrayList<String> bingoRich;
    private ArrayList<String> longWords;
    private ArrayList<String> longRich;
    private ArrayList<String> hard;

    /** Load without changing the tile rules of the visible screen. Only
     *  accepted requests publish a dictionary, on the main thread. */
    static Lexicon load(Context ctx, String dictOrLang, String editionOverride) throws IOException {
        String dict = Dict.normalize(dictOrLang);
        if (dict.isEmpty()) dict = Dict.defaultFor(dictOrLang);
        String wanted = Dict.langOf(dict);
        String edition = !Lang.ES.equals(wanted) ? Dict.ES_FISE
                : editionOverride != null ? editionOverride : Dict.esEdition(ctx);
        Lexicon current = instance;
        if (current != null && dict.equals(current.dict) && edition.equals(current.edition)) return current;
        return new Lexicon(openLexicon(ctx.getApplicationContext(), dict), wanted, dict, edition);
    }

    Lexicon activate() {
        instance = this;
        return this;
    }

    public String edition() {
        return edition;
    }

    Lexicon(InputStream raw, String lang, String dict, String edition) throws IOException {
        this.lang = lang;
        this.dict = dict;
        this.edition = edition;
        boolean es = "es".equals(lang);
        boolean ca = Lang.CA.equals(lang);
        boolean na = es && Dict.ES_NA.equals(edition);
        this.chTile = es && !na;
        this.val = ca ? VAL_CA : "en".equals(lang) ? VAL_EN : na ? VAL_ES_NA : es ? VAL_ES : VAL;
        this.bag = ca ? BAG_CA : "en".equals(lang) ? BAG_EN : na ? BAG_ES_NA : es ? BAG_ES : BAG;
        String hardSet = ca ? HARD_CA : na ? HARD_ES_NA : es ? HARD_ES : HARD_DEFAULT;
        for (int i = 0; i < hardSet.length(); i++) hardMask[letterIndex(hardSet.charAt(i))] = true;
        for (int i = 0; i < byLen.length; i++) byLen[i] = new ArrayList<>();
        this.listed = chTile ? new ArrayList[byLen.length] : byLen;
        if (chTile) for (int i = 0; i < listed.length; i++) listed[i] = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(raw, StandardCharsets.UTF_8), 64 * 1024)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty()) continue;
                String word = ca ? encodeCa(line) : es ? encode(line, chTile) : line;
                if (word.length() < 2 || word.length() > 15) continue;
                lookup.add(word);
                // FISE has no K/W tiles and a blank may not stand for them: such
                // words stay checkable but never enter racks, deals or anagrams.
                if (!unplayable(word)) byLen[word.length()].add(word);
                if (chTile) listed[word.length()].add(word);
            }
        }
        // ES/CA digraph folding changes the sort order. Keep byLen in file
        // order for daily study and parity with the web word of the day.
        lookup.sort(null);
        lookup.trimToSize();
        for (int len = 2; len < tileMasks.length; len++) {
            ArrayList<String> words = byLen[len];
            long[] masks = new long[words.size()];
            for (int i = 0; i < words.size(); i++) {
                String word = words.get(i);
                long mask = 0;
                int score = 0;
                for (int j = 0; j < len; j++) {
                    int index = letterIndex(word.charAt(j));
                    if (index < 0) continue;
                    mask |= 1L << index;
                    score += val[index];
                }
                masks[i] = mask;
                // Prepare the daily discovery list in the same traversal,
                // preserving length and file order without a first-tap scan.
                if (len >= 5 && score >= 9) discoverPool.add(word);
            }
            tileMasks[len] = masks;
        }
        buildPools();
    }

    /** True when the tile set cannot place this word at all (K/W under FISE). */
    public boolean unplayable(String word) {
        if (!chTile) return false;
        return word.indexOf('K') >= 0 || word.indexOf('W') >= 0;
    }

    /**
     * Display → encoded. Greedy CH/LL/RR folding (LL/RR only without a CH
     * tile); a separator keeps two single tiles apart (L·L); digits 1/2/3
     * type a digraph directly.
     */
    static String encode(String display, boolean chTile) {
        StringBuilder out = new StringBuilder(display.length());
        int n = display.length();
        for (int i = 0; i < n; i++) {
            char c = display.charAt(i);
            if (c == SEP || c == '-' || c == ' ' || c == ',' || c == '/') continue;
            if (c == '1') {
                if (chTile) out.append(CH);
                else out.append("CH");
                continue;
            }
            if (c == '2' || c == '3') {
                out.append(c);
                continue;
            }
            char next = i + 1 < n ? display.charAt(i + 1) : 0;
            if (chTile && c == 'C' && next == 'H') {
                out.append(CH);
                i++;
            } else if (c == 'L' && next == 'L') {
                out.append(LL);
                i++;
            } else if (c == 'R' && next == 'R') {
                out.append(RR);
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Display → encoded, Catalan. Greedy longest-first folding of L·L, NY and
     * QU; the digits 4/5/6 type those tiles directly. '·' is part of the L·L
     * tile, so only a space or dash may separate tiles.
     */
    static String encodeCa(String display) {
        StringBuilder out = new StringBuilder(display.length());
        int n = display.length();
        for (int i = 0; i < n; i++) {
            char c = display.charAt(i);
            if (c == '-' || c == ' ' || c == ',' || c == '/') continue;
            if (c == NY || c == QU || c == GEM) {
                out.append(c);
                continue;
            }
            if (c == 'Ŀ') {
                // A keyboard may offer the ela geminada precomposed.
                if (i + 1 < n && display.charAt(i + 1) == 'L') {
                    out.append(GEM);
                    i++;
                } else {
                    out.append('L');
                }
                continue;
            }
            if (c == 'L' && i + 2 < n && display.charAt(i + 1) == SEP && display.charAt(i + 2) == 'L') {
                out.append(GEM);
                i += 2;
                continue;
            }
            char next = i + 1 < n ? display.charAt(i + 1) : 0;
            if (c == 'N' && next == 'Y') {
                out.append(NY);
                i++;
            } else if (c == 'Q' && next == 'U') {
                out.append(QU);
                i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Tile codes a blank may stand for, in alphabet order. A blank can only
     * become a tile the bag actually holds — that one rule keeps K and W out
     * under FISE (the international set has neither), keeps CH/LL/RR in, drops
     * CH under the North-American set, and keeps Ñ out of French and English.
     */
    public String blankLetters() {
        StringBuilder b = new StringBuilder(ALPHABET.length());
        for (int i = 0; i < ALPHABET.length(); i++) {
            if (bag[i] > 0) b.append(ALPHABET.charAt(i));
        }
        return b.toString();
    }

    /** Glyph shown on one tile ('1' → "CH"). */
    public static String tileGlyph(char code) {
        if (code == CH) return "CH";
        if (code == LL) return "LL";
        if (code == RR) return "RR";
        if (code == NY) return "NY";
        if (code == QU) return "QU";
        if (code == GEM) return "L·L";
        return String.valueOf(code);
    }

    /** Encoded → display word ("1O3O" → "CHORRO"). */
    public static String display(String encoded) {
        if (encoded == null) return "";
        StringBuilder b = new StringBuilder(encoded.length() + 4);
        for (int i = 0; i < encoded.length(); i++) b.append(tileGlyph(encoded.charAt(i)));
        return b.toString();
    }

    /**
     * Encoded rack → display with a '·' wherever two adjacent single tiles
     * would otherwise re-merge into a digraph (L,L → "L·L").
     */
    public String displayRack(String encoded) {
        if (encoded == null) return "";
        // Only Spanish racks need separators between adjacent single tiles.
        if (!Lang.ES.equals(lang)) return display(encoded);
        StringBuilder b = new StringBuilder(encoded.length() + 6);
        for (int i = 0; i < encoded.length(); i++) {
            String glyph = tileGlyph(encoded.charAt(i));
            if (b.length() > 0) {
                char prev = b.charAt(b.length() - 1);
                char first = glyph.charAt(0);
                boolean merges = (prev == 'L' && first == 'L') || (prev == 'R' && first == 'R')
                        || (chTile && prev == 'C' && first == 'H');
                if (merges) b.append(SEP);
            }
            b.append(glyph);
        }
        return b.toString();
    }

    /** Static convenience: the loaded lexicon's rack rendering, else plain display. */
    public static String displayRackOf(String encoded) {
        return instance != null ? instance.displayRack(encoded) : display(encoded);
    }

    private static InputStream openLexicon(Context ctx, String dict) throws IOException {
        String name = Dict.CSW.equals(dict) ? "yawl"
                : Dict.WOW24.equals(dict) ? "wow24"
                : Dict.RLA.equals(dict) ? "rla-es"
                : Dict.DISC.equals(dict) ? "disc-ca" : "ods9";
        String path = "data/" + name + ".txt";
        // The Android asset merger expands .gz sources before APK compression.
        // Prefer that path so a normal load does not throw a missing-file error.
        try {
            return ctx.getAssets().open(path);
        } catch (java.io.FileNotFoundException e) {
            return new GZIPInputStream(ctx.getAssets().open(path + ".gz"));
        }
    }

    public int size() {
        return lookup.size();
    }

    public List<String> wordsOfLength(int len) {
        if (len < 0 || len >= byLen.length) return Collections.emptyList();
        return new ArrayList<>(byLen[len]);
    }

    public static List<String> dailyStudySlice(List<String> words, int year, int month, int day, int size) {
        if (words == null || words.isEmpty() || size <= 0) return Collections.emptyList();
        int take = Math.min(size, words.size());
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(year, month, day);
        int start = Math.floorMod((int) (utc.getTimeInMillis() / 86_400_000L), words.size());
        ArrayList<String> out = new ArrayList<>(take);
        for (int i = 0; i < take; i++) out.add(words.get((start + i) % words.size()));
        return out;
    }

    public static String joinWords(List<String> words) {
        if (words == null || words.isEmpty()) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) b.append(" · ");
            b.append(display(words.get(i)));
        }
        return b.toString();
    }

    public boolean has(String word) {
        return word != null && Collections.binarySearch(lookup, word) >= 0;
    }

    /** Words of one length found by a search: every match counted, the first ones kept. */
    static final class Group {
        final int length;
        final int total;
        final List<String> words;

        Group(int length, int total, List<String> words) {
            this.length = length;
            this.total = total;
            this.words = words;
        }
    }

    /**
     * Words by length, the shortest first. "prefix", "suffix" and "has" look for
     * the letters as they are written, in every word of the list; "pattern" takes
     * one tile for each '?' and "short" lists every two and three-tile word, both
     * among the words the tiles can write. At most {@code cap} words are kept per
     * length.
     */
    List<Group> list(String mode, String query, int cap) {
        ArrayList<Group> out = new ArrayList<>();
        boolean small = "short".equals(mode);
        boolean pattern = "pattern".equals(mode);
        if (!small && (query == null || query.isEmpty())) return out;
        boolean tiles = small || pattern;
        // An L also begins LLAMA and a C begins CHICO, whatever tile they are played with.
        String letters = tiles ? "" : display(query);
        int from = pattern ? Math.max(2, query.length()) : 2;
        int to = small ? 3 : pattern ? query.length() : byLen.length - 1;
        for (int len = from; len <= Math.min(to, byLen.length - 1); len++) {
            ArrayList<String> kept = new ArrayList<>();
            int total = 0;
            for (String w : tiles ? byLen[len] : listed[len]) {
                boolean hit = small || pattern && fits(w, query)
                        || "prefix".equals(mode) && written(w).startsWith(letters)
                        || "suffix".equals(mode) && written(w).endsWith(letters)
                        || "has".equals(mode) && written(w).contains(letters);
                if (!hit) continue;
                total++;
                if (kept.size() < cap) kept.add(w);
            }
            if (total > 0) out.add(new Group(len, total, kept));
        }
        return out;
    }

    /** The word in letters; a word without a two-letter tile is its own spelling. */
    private static String written(String word) {
        for (int i = 0; i < word.length(); i++) if (word.charAt(i) <= '9') return display(word);
        return word;
    }

    private static boolean fits(String word, String pattern) {
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) != '?' && pattern.charAt(i) != word.charAt(i)) return false;
        }
        return true;
    }

    private static final int[] LETTER_INDEX = new int[256];
    static {
        Arrays.fill(LETTER_INDEX, -1);
        for (int i = 0; i < ALPHABET.length(); i++) LETTER_INDEX[ALPHABET.charAt(i)] = i;
    }

    private static int letterIndex(char ch) {
        return ch < LETTER_INDEX.length ? LETTER_INDEX[ch] : -1;
    }

    public static int letterScore(char ch) {
        int index = letterIndex(ch);
        if (index < 0) return 0;
        int[] table = instance != null ? instance.val : VAL;
        return table[index];
    }

    private int points(String word, Set<Integer> jokers) {
        int n = 0;
        for (int i = 0; i < word.length(); i++) {
            if (jokers != null && jokers.contains(i)) continue;
            char ch = word.charAt(i);
            int index = letterIndex(ch);
            if (index >= 0) n += val[index];
        }
        return n;
    }

    public int score(String word, Set<Integer> jokers) {
        return points(word, jokers);
    }

    /** The tiles of one game: what each is worth, and how many there are. */
    final BoardPlay.Values table = new BoardPlay.Values() {
        @Override
        public int of(char tile) {
            return value(tile);
        }

        @Override
        public int inBag(char tile) {
            int index = letterIndex(tile);
            return index < 0 ? 0 : bag[index];
        }
    };

    /** What a word is worth with the tiles of one game: PIZZA has a blank in French. Nothing when they
     *  cannot write it. The pools keep the count without it, so the day's word stays the same everywhere. */
    public int tableScore(String word) {
        return unplayable(word) ? 0 : points(word, places(bagBlanks(word)));
    }

    /** The same with the list in use. */
    static int worth(String word) {
        return instance != null ? instance.tableScore(word) : scoreWord(word, null);
    }

    /** The letters of a word the bag has no tile left for (bits): only a blank can write them. */
    int bagBlanks(String word) {
        return BoardPlay.bagBlanks(word, table, 0, -1, 0);
    }

    private static Set<Integer> places(int bits) {
        Set<Integer> places = new HashSet<>();
        for (int i = 0; i < 32; i++) if ((bits & (1 << i)) != 0) places.add(i);
        return places;
    }

    /** A play of a rack that holds more of a letter than one game does. */
    private Play withBag(Play play) {
        int own = 0;
        for (int i : play.jokers) own |= 1 << i;
        int all = BoardPlay.bagBlanks(play.word, table, own, -1, 0);
        return all == own ? play : new Play(play.word, points(play.word, places(all)), places(all).stream().mapToInt(i -> i).sorted().toArray());
    }

    /** A random word to discover (5–8 letters, ≥ 9 points). */
    public String randomWord() {
        return discoverPool.isEmpty() ? null : pick(discoverPool);
    }

    /** Same pick as dailyWord() in dashboard/s/worker.js: FNV-1a of the key,
     *  plus `step` candidates skipped for having no usable definition. */
    public String dailyWord(String key, int step) {
        if (discoverPool.isEmpty()) return null;
        int h = 0x811c9dc5;
        for (int i = 0; i < key.length(); i++) {
            h ^= key.charAt(i);
            h *= 16777619;
        }
        int idx = (int) (((h & 0xffffffffL) + Math.max(0, step)) % discoverPool.size());
        return discoverPool.get(idx);
    }

    public static int scoreWord(String word, Set<Integer> jokers) {
        if (instance != null) return instance.points(word, jokers);
        int n = 0;
        for (int i = 0; i < word.length(); i++) {
            if (jokers != null && jokers.contains(i)) continue;
            n += letterScore(word.charAt(i));
        }
        return n;
    }

    public static String normalize(String raw) {
        return normalize(raw, false, instance);
    }

    /** "CHEVAL EX AI": every word of a play, checked at once. A lone letter at the end is a word
     *  being typed; anywhere else it means one word written in pieces, and the list is empty. */
    static List<String> several(String typed) {
        List<String> words = new ArrayList<>();
        String[] parts = String.valueOf(typed).trim().split("[\\s,;/+]+");
        for (int i = 0; i < parts.length && parts.length > 1; i++) {
            String word = normalize(parts[i]);
            if (word.length() >= 2) words.add(word);
            else if (i < parts.length - 1) return new ArrayList<>();
        }
        return words;
    }

    /** A rack holds two blanks at most, like the bag. */
    public static String normalizeRack(String raw) {
        String rack = normalize(raw, true, instance);
        StringBuilder out = new StringBuilder(rack.length());
        int blanks = 0;
        for (int i = 0; i < rack.length(); i++) {
            if (rack.charAt(i) != '?' || ++blanks <= 2) out.append(rack.charAt(i));
        }
        return out.toString();
    }

    /** A word with '?' for the unknown tiles, as many as needed. */
    static String normalizePattern(String raw) {
        return normalize(raw, true, instance);
    }

    private static String normalize(String raw, boolean keepBlanks, Lexicon instance) {
        boolean es = instance != null && "es".equals(instance.lang);
        boolean ca = instance != null && Lang.CA.equals(instance.lang);
        String composed = java.text.Normalizer.normalize(
                String.valueOf(raw == null ? "" : raw),
                java.text.Normalizer.Form.NFC);
        // Few phones offer the '·': L.L and L-L are the same Catalan tile written in haste.
        if (ca) composed = composed.replaceAll("([Ll])[.-](?=[Ll])", "$1·");
        // Ç is a Catalan tile of its own, so protect it from the accent fold
        // that turns "français" into FRANCAIS in every other language.
        String protectedRaw = composed
                .replace('ñ', '\uE000')
                .replace('Ñ', '\uE000')
                .replace('ç', ca ? '\uE001' : 'c')
                .replace('Ç', ca ? '\uE001' : 'C');
        String s = java.text.Normalizer.normalize(protectedRaw, java.text.Normalizer.Form.NFD);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0300' && c <= '\u036f') continue;
            if (c == '\uE000') {
                b.append('Ñ');
                continue;
            }
            if (c == '\uE001') {
                b.append('Ç');
                continue;
            }
            if (c == 'ŀ') c = 'Ŀ';
            if (c == 'œ' || c == 'Œ' || c == 'æ' || c == 'Æ') {
                // Ligatures have no accent to strip: "cœur" is played CŒUR = COEUR.
                b.append(c == 'œ' || c == 'Œ' ? "OE" : "AE");
                continue;
            }
            if (c >= 'a' && c <= 'z') c = (char) (c - 32);
            if (c >= 'A' && c <= 'Z' || c == 'Ñ') b.append(c);
            else if (ca && (c == NY || c == QU || c == GEM || c == SEP || c == 'Ŀ')) b.append(c);
            else if (es && (c == '1' || c == '2' || c == '3')) b.append(c);
            else if (es && keepBlanks && (c == SEP || c == '-' || c == ' ' || c == ',')) b.append(SEP);
            else if (keepBlanks && (c == '?' || c == '.' || c == '*')) b.append('?');
        }
        if (ca) return encodeCa(b.toString());
        return es ? encode(b.toString(), instance.chTile) : b.toString();
    }

    public Play findPlay(List<Play> catalog, String word) {
        for (Play p : catalog) if (p.word.equals(word)) return p;
        return null;
    }

    /**
     * Word formable from the rack (blanks allowed, scored 0) and valid in this
     * lexicon — even when the dealt catalog misses it. Curated catalogs
     * (beginner lists) deliberately list only a subset, but a word the player
     * can spell from their tiles and that the dictionary accepts must be
     * playable: ATOM on a TOMATO rack was wrongly refused before.
     */
    public boolean canSpell(String rawWord, String rack) {
        return canSpellEncoded(normalize(rawWord, false, this), normalize(rack, true, this));
    }

    boolean canSpellEncoded(String word, String rack) {
        return word.length() >= 2 && !unplayable(word) && new Rack(rack).match(word, val) != null;
    }

    public Play probe(String rawWord, String rack) {
        return probeEncoded(normalize(rawWord, false, this), normalize(rack, true, this));
    }

    /** A dealt rack is already encoded. Normalizing it again can merge two
     *  adjacent Spanish L tiles into a single LL after a shuffle. */
    Play probeEncoded(String word, String rack) {
        if (word.length() < 2 || !has(word) || unplayable(word)) return null;
        return new Rack(rack).match(word, val);
    }

    private static final int[] NO_JOKERS = new int[0];
    private static final Comparator<Play> BEST_FIRST = Comparator.comparingInt(Play::pts).reversed()
            .thenComparingInt(p -> -p.word.length()).thenComparing(p -> p.word);

    /** One scratch buffer per query, never shared between threads. */
    private static final class Rack {
        final int[] counts = new int[ALPHABET.length()];
        int blanks;
        int size;
        long mask;

        Rack(String tiles) {
            for (int i = 0; i < tiles.length(); i++) {
                char ch = tiles.charAt(i);
                if (ch == '?' || ch == '.' || ch == '*') {
                    blanks++;
                } else {
                    int index = letterIndex(ch);
                    if (index < 0) continue;
                    counts[index]++;
                    mask |= 1L << index;
                }
                size++;
            }
        }

        // Consume real tiles first, then blanks. Restore even the partial
        // prefix on failure so the next candidate starts with the same rack.
        Play match(String word, int[] values) {
            int spent = 0;
            int score = 0;
            int blankPositions = 0;
            int used = 0;
            while (used < word.length()) {
                int index = letterIndex(word.charAt(used));
                if (index < 0) break;
                if (counts[index] > 0) {
                    score += values[index];
                } else {
                    if (spent == blanks) break;
                    blankPositions |= 1 << used;
                    spent++;
                }
                counts[index]--;
                used++;
            }
            for (int i = 0; i < used; i++) counts[letterIndex(word.charAt(i))]++;
            if (used != word.length()) return null;
            int[] jokers = spent == 0 ? NO_JOKERS : new int[spent];
            for (int i = 0; i < spent; i++) {
                jokers[i] = Integer.numberOfTrailingZeros(blankPositions);
                blankPositions &= blankPositions - 1;
            }
            return new Play(word, score, jokers);
        }
    }

    private void scanRack(String tiles, int minLen, int maxLen, java.util.function.Consumer<Play> accept) {
        Rack rack = new Rack(tiles);
        int hi = Math.min(byLen.length - 1, Math.min(maxLen, rack.size));
        int lo = Math.max(2, minLen);
        for (int len = hi; len >= lo; len--) {
            List<String> words = byLen[len];
            long[] masks = len < tileMasks.length ? tileMasks[len] : null;
            for (int i = 0; i < words.size(); i++) {
                // Each distinct missing letter costs at least one joker.
                // The full match below still checks repeated letters.
                if (masks != null && Long.bitCount(masks[i] & ~rack.mask) > rack.blanks) continue;
                Play play = rack.match(words.get(i), val);
                if (play != null) accept.accept(play);
            }
        }
    }

    public List<Play> anagrams(String rack, int minLen, int maxLen) {
        ArrayList<Play> all = new ArrayList<>();
        scanRack(rack, minLen, maxLen, all::add);
        all.sort(BEST_FIRST);
        return all;
    }

    /** The checker renders at most 40 words per length. Keep exact counts
     *  without retaining or sorting thousands of hidden wildcard matches. */
    static final class Matches {
        final int[] counts = new int[16];
        final List<List<Play>> groups = new ArrayList<>(16);
        int total;
    }

    Matches rackMatches(String rack, int minLen, int maxLen, int limit) {
        int[] counts = new Rack(rack).counts;
        boolean over = false;
        for (int i = 0; i < counts.length; i++) over |= counts[i] > bag[i];
        boolean most = over;
        return keepBest(limit, accept -> scanRack(rack, minLen, maxLen, most ? play -> accept.accept(withBag(play)) : accept));
    }

    /** The words a rack makes around {@code run}, letters side by side on the board. */
    Matches boardMatches(String rack, String run, int minLen, int maxLen, int limit) {
        return keepBest(limit, accept -> BoardPlay.scan(rack, run, minLen, maxLen, len -> byLen[len], table, accept));
    }

    /** Points of a tile in this list, whichever list is on screen. */
    int value(char tile) {
        int index = letterIndex(tile);
        return index < 0 ? 0 : val[index];
    }

    private static Matches keepBest(int limit, java.util.function.Consumer<java.util.function.Consumer<Play>> scan) {
        Matches result = new Matches();
        List<PriorityQueue<Play>> groups = new ArrayList<>(16);
        for (int i = 0; i < 16; i++) groups.add(new PriorityQueue<>(BEST_FIRST.reversed()));
        scan.accept(p -> {
            int len = p.word.length();
            result.counts[len]++;
            result.total++;
            PriorityQueue<Play> group = groups.get(len);
            if (group.size() < limit) group.add(p);
            else if (limit > 0 && BEST_FIRST.compare(p, group.peek()) < 0) {
                group.poll();
                group.add(p);
            }
        });
        for (PriorityQueue<Play> group : groups) {
            ArrayList<Play> visible = new ArrayList<>(group);
            visible.sort(BEST_FIRST);
            result.groups.add(visible);
        }
        return result;
    }

    private void buildPools() {
        bingo = byLen[7];
        longWords = byLen[6];
        bingoRich = new ArrayList<>();
        longRich = new ArrayList<>();
        hard = new ArrayList<>();
        for (String w : bingo) {
            if (points(w, null) >= 12) bingoRich.add(w);
            if (usesHard(w, null)) hardSevens.add(w);
        }
        for (String w : longWords) if (points(w, null) >= 11) longRich.add(w);
        for (int len = 3; len <= 5; len++) {
            for (String w : byLen[len]) {
                if (usesHard(w, null) && points(w, null) >= 11) hard.add(w);
            }
        }
    }

    private boolean usesHard(String word, int[] jokers) {
        int blanks = 0;
        if (jokers != null) for (int j : jokers) blanks |= 1 << j;
        for (int i = 0; i < word.length(); i++) {
            if ((blanks & (1 << i)) != 0) continue;
            char ch = word.charAt(i);
            int index = letterIndex(ch);
            if (index >= 0 && hardMask[index]) return true;
        }
        return false;
    }

    public Deal challenge() {
        for (int attempt = 0; attempt < 20; attempt++) {
            double roll = rng.nextDouble();
            String category = "bingo";
            String seed;
            String rack;
            if (roll < 0.4 && (!bingoRich.isEmpty() || !bingo.isEmpty())) {
                seed = pick(bingoRich.isEmpty() || rng.nextDouble() >= 0.7 ? bingo : bingoRich);
                rack = shuffle(seed);
            } else if (roll < 0.65 && (!longRich.isEmpty() || !longWords.isEmpty())) {
                category = "long";
                seed = pick(longRich.isEmpty() || rng.nextDouble() >= 0.7 ? longWords : longRich);
                rack = shuffle(seed + fillTiles(seed, 1));
            } else if (!hard.isEmpty()) {
                category = "hard";
                seed = pick(hard);
                String extra = seed.length() == 3 ? fillTiles(seed, 1) : "";
                rack = shuffle(seed + extra);
            } else {
                continue;
            }
            List<Play> catalog = anagrams(rack, 2, rack.length());
            if (catalog.isEmpty()) continue;
            Play best = catalog.get(0);
            boolean hardBest = usesHard(best.word, best.jokers);
            if ("bingo".equals(category) && best.word.length() != 7) continue;
            if ("long".equals(category)) {
                if (best.word.length() == 7) category = "bingo";
                else if (best.word.length() < 6) continue;
            }
            if ("hard".equals(category)) {
                if (!hardBest) continue;
                if (best.word.length() >= 6) category = best.word.length() == 7 ? "bingo" : "long";
                else if (best.score < 10) continue;
            }
            if (best.word.length() <= 4 && !hardBest && best.score < 12) continue;
            return new Deal(category, rack, catalog);
        }
        String fallback = "es".equals(lang) ? "PALABRA" : "LETTRES";
        String seed = bingo.isEmpty() ? fallback : pick(bingo);
        String rack = shuffle(seed);
        return new Deal("bingo", rack, anagrams(rack, 2, rack.length()));
    }

    public Deal training(String rawPreset) {
        return training(rawPreset, 2);
    }

    /** minLen only narrows the free "all" preset — the targeted presets keep
     *  their inherent word length. Keeps "all" from drowning in 47 tiny words. */
    public Deal training(String rawPreset, int minLen) {
        String preset = rawPreset == null ? "all" : rawPreset;
        if ("small".equals(preset)) return smallTraining();
        int target = "eight".equals(preset) || "plusOne".equals(preset) ? 8 : 7;
        List<String> base = byLen[target];
        if (base == null || base.isEmpty()) return challenge();
        List<String> source = "hard".equals(preset) && !hardSevens.isEmpty() ? hardSevens : base;
        for (int attempt = 0; attempt < 40; attempt++) {
            String seed = pick(source);
            String rack = seed;
            int bonusIndex = -1;
            if ("plusOne".equals(preset)) {
                int at = rng.nextInt(seed.length());
                char bonus = seed.charAt(at);
                String seven = seed.substring(0, at) + seed.substring(at + 1);
                rack = shuffle(seven) + bonus;
                bonusIndex = rack.length() - 1;
            }
            if ("joker".equals(preset)) {
                int at = rng.nextInt(seed.length());
                rack = seed.substring(0, at) + "?" + seed.substring(at + 1);
                rack = shuffle(rack);
            } else if (!"plusOne".equals(preset)) {
                rack = shuffle(rack);
            }
            int min = "all".equals(preset) ? Math.max(2, Math.min(7, minLen)) : target;
            List<Play> catalog = anagrams(rack, min, target);
            if (!catalog.isEmpty()) {
                return new Deal("training-" + preset, rack, catalog, seed, bonusIndex);
            }
        }
        return challenge();
    }

    /**
     * "Petits mots": a short rack (3–5 tiles), usually seeded with a hard
     * letter (J, K, Q, W, X, Y, Z — Ñ in Spanish) that at least one answer
     * uses. Only the 2- and 3-letter words count; 2–12 answers per rack.
     */
    public Deal smallTraining() {
        StringBuilder hardPool = new StringBuilder();
        for (int i = 0; i < ALPHABET.length(); i++) {
            if (hardMask[i] && bag[i] > 0) hardPool.append(ALPHABET.charAt(i));
        }
        for (int attempt = 0; attempt < 120; attempt++) {
            double roll = rng.nextDouble();
            int n = roll < 0.35 ? 3 : roll < 0.8 ? 4 : 5;
            String hard = hardPool.length() > 0 && rng.nextDouble() < 0.7
                    ? String.valueOf(hardPool.charAt(rng.nextInt(hardPool.length()))) : "";
            String rack = shuffle(hard + fillTiles(hard, n - hard.length()));
            if (rack.length() < n) break;
            List<Play> catalog = anagrams(rack, 2, 3);
            int total = catalog.size();
            if (total < 2 || total > 12) continue;
            if (!hard.isEmpty()) {
                boolean uses = false;
                for (Play p : catalog) if (p.word.indexOf(hard.charAt(0)) >= 0) { uses = true; break; }
                if (!uses) continue;
            }
            return new Deal("training-small", rack, catalog, rack, -1);
        }
        return training("all", 2);
    }

    public Deal kidsDeal() {
        String seed = encodeKids(Kids.pickLong(lang, rng));
        String rack = shuffle(seed);
        return new Deal("kids", rack, kidsAnagrams(rack), seed);
    }

    private String encodeKids(String word) {
        if (Lang.CA.equals(lang)) return encodeCa(word);
        return "es".equals(lang) ? encode(word, chTile) : word;
    }

    private String[] kidsEncoded;

    private String[] kidsWords() {
        if (kidsEncoded == null) {
            String[] raw = Kids.words(lang);
            kidsEncoded = new String[raw.length];
            for (int i = 0; i < raw.length; i++) kidsEncoded[i] = encodeKids(raw[i]);
        }
        return kidsEncoded;
    }

    public Deal fromRack(String rack) {
        return fromRack(rack, "");
    }

    public Deal fromRack(String rack, String seed) {
        // Racks arrive in display form; a '·' keeps two single tiles apart.
        String normalized = normalize(rack, true, this);
        // Preserve legal shared blanks. Bound externally supplied racks to the
        // bag limit so a link cannot request every possible seven-letter word.
        int max = seed.isEmpty() ? 7 : 8;
        StringBuilder letters = new StringBuilder(max);
        int blanks = 0;
        for (int i = 0; i < normalized.length() && letters.length() < max; i++) {
            char c = normalized.charAt(i);
            if (c == '?' && ++blanks > 2) continue;
            letters.append(c);
        }
        String tiles = letters.toString();
        if (tiles.length() < 2 || tiles.equals("??")) return challenge();
        List<Play> catalog = seed.isEmpty()
                ? anagrams(tiles, 2, tiles.length())
                : kidsAnagrams(tiles);
        return new Deal(seed.isEmpty() ? guessCategory(tiles, catalog) : "kids", tiles, catalog, normalize(seed, false, this));
    }

    private List<Play> kidsAnagrams(String rack) {
        Rack tiles = new Rack(rack);
        ArrayList<Play> out = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        for (String word : kidsWords()) {
            if (word.length() < 3 || word.length() > tiles.size || !seen.add(word)) continue;
            Play play = tiles.match(word, val);
            if (play != null) out.add(play);
        }
        out.sort(BEST_FIRST);
        return out;
    }

    private String guessCategory(String tiles, List<Play> cat) {
        if (!cat.isEmpty() && cat.get(0).word.length() == 7) return "bingo";
        if (tiles.length() <= 5) return "hard";
        if (!cat.isEmpty() && cat.get(0).word.length() >= 6) return "long";
        return "hard";
    }

    private String pick(List<String> list) {
        return list.get(rng.nextInt(list.size()));
    }

    private String shuffle(String word) {
        char[] a = word.toCharArray();
        for (int i = a.length - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            char t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        return new String(a);
    }

    private String fillTiles(String used, int n) {
        int[] have = new int[ALPHABET.length()];
        for (int i = 0; i < used.length(); i++) {
            char ch = used.charAt(i);
            int index = letterIndex(ch);
            if (index >= 0) have[index]++;
        }
        StringBuilder bag = new StringBuilder(100);
        for (int i = 0; i < ALPHABET.length(); i++) {
            for (int k = have[i]; k < this.bag[i]; k++) bag.append(ALPHABET.charAt(i));
        }
        StringBuilder out = new StringBuilder(n);
        for (int i = 0; i < n && bag.length() > 0; i++) {
            int idx = rng.nextInt(bag.length());
            out.append(bag.charAt(idx));
            bag.deleteCharAt(idx);
        }
        return out.toString();
    }

    public static String categoryLabel(String cat) {
        if ("bingo".equals(cat)) return "Bingo";
        if ("long".equals(cat)) return "Mot long";
        if ("hard".equals(cat)) return "Lettres dures";
        return "Défi";
    }

    public static List<Play> topWords(List<Play> catalog, Play played, int n) {
        ArrayList<Play> list = new ArrayList<>();
        HashSet<String> seen = new HashSet<>();
        for (Play p : catalog) {
            if (p == null || seen.contains(p.word)) continue;
            seen.add(p.word);
            list.add(p);
            if (list.size() >= n) break;
        }
        if (played != null && !seen.contains(played.word)) list.add(played);
        return list;
    }
}
