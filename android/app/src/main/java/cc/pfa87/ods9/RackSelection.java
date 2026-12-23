package cc.pfa87.ods9;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;

/** Links word positions to original rack indices. Display order is independent. */
final class RackSelection {
    private ArrayList<Integer> indices = new ArrayList<>();
    private ArrayList<Integer> previous = new ArrayList<>();
    final HashSet<Integer> used = new HashSet<>();
    final HashMap<Integer, Character> faces = new HashMap<>();
    private String word = "";
    private String rack = "";

    void sync(String letters, String typed) {
        if (!letters.equals(rack)) {
            indices.clear();
            rack = letters;
        }
        word = typed;
        ArrayList<Integer> spare = previous;
        previous = indices;
        indices = spare;
        indices.clear();
        used.clear();
        faces.clear();
        int prevPos = 0;
        for (int k = 0; k < typed.length(); k++) {
            char ch = typed.charAt(k);
            int slot = -1;
            // Keep the exact duplicate the player tapped across keyboard edits.
            for (int p = prevPos; p < previous.size(); p++) {
                int i = previous.get(p);
                if (i >= 0 && !used.contains(i) && rack.charAt(i) == ch) {
                    slot = i;
                    prevPos = p + 1;
                    break;
                }
            }
            if (slot < 0) slot = free(ch);
            // A spare real tile always takes priority, just as in the solver.
            if (slot < 0) {
                int prior = k < previous.size() ? previous.get(k) : -1;
                slot = prior >= 0 && rack.charAt(prior) == '?' && !used.contains(prior)
                        ? prior : free('?');
                if (slot >= 0) faces.put(slot, ch);
            }
            indices.add(slot);
            if (slot >= 0) used.add(slot);
        }
    }

    private int free(char ch) {
        for (int i = 0; i < rack.length(); i++) {
            if (rack.charAt(i) == ch && !used.contains(i)) return i;
        }
        return -1;
    }

    String tap(int index) {
        int at = indices.indexOf(index);
        if (at >= 0) return remove(at);
        indices.add(index);
        return word + rack.charAt(index);
    }

    String choose(int index, char letter) {
        int at = indices.indexOf(index);
        if (at < 0) {
            indices.add(index);
            return word + letter;
        }
        return word.substring(0, at) + letter + word.substring(at + 1);
    }

    String undo() {
        return word.isEmpty() ? "" : remove(word.length() - 1);
    }

    private String remove(int at) {
        indices.remove(at);
        return word.substring(0, at) + word.substring(at + 1);
    }

    /** Fisher-Yates on the indices only. If identical letters traded places,
     *  swap a distinct pair so the player sees a change whenever possible. */
    static int[] shuffled(String rack, int[] order, Random random) {
        int[] out = order.clone();
        for (int i = out.length - 1; i > 0; i--) swap(out, i, random.nextInt(i + 1));
        for (int i = 0; i < out.length; i++) {
            if (rack.charAt(order[i]) != rack.charAt(out[i])) return out;
        }
        for (int i = 1; i < out.length; i++) {
            if (rack.charAt(out[0]) != rack.charAt(out[i])) {
                swap(out, 0, i);
                break;
            }
        }
        return out;
    }

    private static void swap(int[] order, int i, int j) {
        int old = order[i];
        order[i] = order[j];
        order[j] = old;
    }
}
