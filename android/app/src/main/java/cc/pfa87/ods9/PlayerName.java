package cc.pfa87.ods9;

import java.text.Normalizer;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * The player-name rules of the web (dashboard/s/player.js) and of the server
 * (cleanPseudo in scripts/ods-game.mjs), so a name the server would refuse is
 * explained while it is typed. The server stays the judge of reserved and
 * taken names. No Android classes: tests/PlayerNameTest runs on a plain JVM.
 */
final class PlayerName {
    static final int MIN = 3;
    static final int MAX = 20;
    private static final Pattern QUOTES = Pattern.compile("[‘’ʼ]");
    private static final Pattern INVISIBLE = Pattern.compile("[\\p{Cc}\\p{Cf}]");
    private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");
    private static final Pattern SHAPE = Pattern.compile(
            "^[\\p{script=Latin}\\p{Nd}](?:[\\p{script=Latin}\\p{Nd} ._'·-]*[\\p{script=Latin}\\p{Nd}])?$");
    private static final Pattern LETTER = Pattern.compile("\\p{L}");
    private static final Pattern NUMBERED = Pattern.compile("^user\\d{6}$");

    private static final String[][] THINGS = {
            {"Joker", "Bingo", "Tirage", "Voyelle", "Chevalet", "Anagramme", "Lexique", "Pioche", "Lettre", "Consonne"},
            {"Joker", "Bingo", "Rack", "Vowel", "Anagram", "Lexicon", "Letter", "Tile", "Word", "Riddle"},
            {"Comodín", "Bingo", "Atril", "Vocal", "Anagrama", "Léxico", "Letra", "Ficha", "Palabra", "Acertijo"},
            {"Comodí", "Bingo", "Faristol", "Vocal", "Anagrama", "Lèxic", "Lletra", "Fitxa", "Paraula", "Enigma"},
    };
    private static final String[][] TRAITS = {
            {"Malin", "Agile", "Rapide", "Zen", "Futé", "Tenace", "Vif", "Joueur", "Curieux", "Brillant"},
            {"Swift", "Clever", "Bold", "Zen", "Sharp", "Lucky", "Witty", "Bright", "Keen", "Nimble"},
            {"Veloz", "Astuto", "Audaz", "Zen", "Agudo", "Tenaz", "Vivo", "Ágil", "Curioso", "Brillante"},
            {"Veloç", "Astut", "Audaç", "Zen", "Agut", "Tenaç", "Viu", "Àgil", "Curiós", "Brillant"},
    };

    private PlayerName() {}

    /** The name as the server will store it: one space between words, no invisible characters. */
    static String tidy(String raw) {
        if (raw == null) return "";
        String name = Normalizer.normalize(raw, Normalizer.Form.NFC);
        name = QUOTES.matcher(name).replaceAll("'");
        name = INVISIBLE.matcher(name).replaceAll("");
        return SPACES.matcher(name).replaceAll(" ").trim();
    }

    /** "" when the name may be sent, otherwise why not: empty, short, long, chars or letters. */
    static String problem(String raw) {
        String name = tidy(raw);
        int length = name.codePointCount(0, name.length());
        if (length == 0) return "empty";
        if (length < MIN) return "short";
        if (length > MAX) return "long";
        if (!SHAPE.matcher(name).matches()) return "chars";
        if (!LETTER.matcher(name).find()) return "letters";
        return "";
    }

    /** A guest name minted by a version before player names ("user100001"). */
    static boolean numbered(String name) {
        return name != null && NUMBERED.matcher(name).matches();
    }

    /** The letter shown on the player's tile: the first letter or digit, without its accent. */
    static String initial(String name) {
        String plain = Normalizer.normalize(name == null ? "" : name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(java.util.Locale.ROOT);
        for (int i = 0; i < plain.length(); i++) {
            char c = plain.charAt(i);
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) return String.valueOf(c);
        }
        return "?";
    }

    /** A name nobody is likely to hold: a word of the game, a trait, two digits. */
    static String propose(String lang, Random random) {
        int at = "en".equals(lang) ? 1 : "es".equals(lang) ? 2 : "ca".equals(lang) ? 3 : 0;
        for (int i = 0; i < 20; i++) {
            String name = THINGS[at][random.nextInt(THINGS[at].length)] + TRAITS[at][random.nextInt(TRAITS[at].length)]
                    + (10 + random.nextInt(90));
            if (problem(name).isEmpty()) return name;
        }
        return THINGS[at][0] + (10 + random.nextInt(90));
    }
}
