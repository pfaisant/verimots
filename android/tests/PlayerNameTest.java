package cc.pfa87.ods9;

import java.util.Random;

/** Run by tests/run-auth-state-tests.sh. Cases mirror tests/ods-player-name.test.mjs (server rules). */
public final class PlayerNameTest {
    private static void same(String expected, String actual, String what) {
        if (!expected.equals(actual)) throw new AssertionError(what + ": expected \"" + expected + "\" but got \"" + actual + "\"");
    }

    public static void main(String[] args) {
        same("Éloïse B. 2", PlayerName.tidy("  Éloïse   B. 2 "), "spaces collapse");
        same("L'Anagramme", PlayerName.tidy("L’Anagramme"), "typographic apostrophe");
        same("Zoe", PlayerName.tidy("Zo​e‮"), "invisible characters");
        same("a b", PlayerName.tidy("a  b"), "no-break spaces");
        same("", PlayerName.tidy(null), "null");
        String[][] cases = {
                {"Éloïse B. 2", ""}, {"Jean-Paul", ""}, {"L’Anagramme", ""}, {"COL·LEGI", ""}, {"Niño_7", ""},
                {"xxxxxxxxxxxxxxxxxxxx", ""}, {"", "empty"}, {"   ", "empty"}, {"ab", "short"},
                {"xxxxxxxxxxxxxxxxxxxxx", "long"}, {"Zoé 😀", "chars"}, {"<b>Zoe</b>", "chars"},
                {"a@b.fr", "chars"}, {"-Zoe", "chars"}, {"Zoe.", "chars"}, {"Аlice", "chars"},
                {"12345", "letters"}, {"a..", "chars"}, {"1 2 3", "letters"},
        };
        for (String[] row : cases) same(row[1], PlayerName.problem(row[0]), "problem of \"" + row[0] + "\"");
        same("empty", PlayerName.problem(null), "null name");
        if (!PlayerName.numbered("user100001") || PlayerName.numbered("user1000011") || PlayerName.numbered("User100001")
                || PlayerName.numbered("Lettrée") || PlayerName.numbered(null)) throw new AssertionError("numbered guests");
        same("E", PlayerName.initial("Éloïse"), "initial without accent");
        same("7", PlayerName.initial("_7 nains"), "initial digit");
        same("?", PlayerName.initial(""), "no initial");
        Random random = new Random(7);
        for (String lang : new String[]{"fr", "en", "es", "ca", "de"}) {
            for (int i = 0; i < 200; i++) {
                String name = PlayerName.propose(lang, random);
                same("", PlayerName.problem(name), "proposed name \"" + name + "\"");
            }
        }
        System.out.println("PlayerNameTest OK");
    }
}
