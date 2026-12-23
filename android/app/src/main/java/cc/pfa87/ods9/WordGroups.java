package cc.pfa87.ods9;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;

/** The words a search found: one foldable block per length, a few dozen words at a time. */
final class WordGroups {
    static final int FIRST = 40;
    static final int STEP = 80;
    /** Words kept per length; past that, a longer search is the better tool. */
    static final int KEPT = 200;

    static final class Block {
        final int length;
        final int total;
        final int held;
        /** Follows the number of letters; empty most of the time. */
        final String note;
        final IntFunction<View> chip;

        Block(int length, int total, int held, String note, IntFunction<View> chip) {
            this.length = length;
            this.total = total;
            this.held = held;
            this.note = note;
            this.chip = chip;
        }
    }

    private WordGroups() {}

    /**
     * Draws the blocks. The first ones are open while they hold in {@code budget}
     * words; {@code shown} remembers, by length, how many words the player
     * unfolded (0 for a folded block), so a way back finds the list as it was.
     */
    static void show(LinearLayout box, List<Block> blocks, Map<Integer, Integer> shown, int budget) {
        box.removeAllViews();
        int used = 0;
        boolean full = false;
        for (Block block : blocks) {
            int first = Math.min(FIRST, block.held);
            full = full || used > 0 && used + first > budget;
            if (!full) used += first;
            shown.putIfAbsent(block.length, full ? 0 : first);
            add(box, block, shown);
        }
    }

    private static void add(LinearLayout box, Block block, Map<Integer, Integer> shown) {
        Context ctx = box.getContext();
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        BooleanSupplier open = () -> shown.getOrDefault(block.length, 0) > 0;
        Runnable paint = () -> {
            body.setVisibility(open.getAsBoolean() ? View.VISIBLE : View.GONE);
            if (open.getAsBoolean()) fill(body, block, shown);
            else body.removeAllViews();
        };
        box.addView(CheckViews.heading(ctx, ctx.getString(R.string.letters_tiles, block.length) + block.note, block.total, open, () -> {
            shown.put(block.length, open.getAsBoolean() ? 0 : Math.min(FIRST, block.held));
            paint.run();
        }));
        box.addView(body);
        paint.run();
    }

    @SuppressLint("AccessibilityFocus") // The button under the focus has just been removed.
    private static void fill(LinearLayout body, Block block, Map<Integer, Integer> shown) {
        Context ctx = body.getContext();
        if (body.getChildCount() == 0) body.addView(new FlowLayout(ctx));
        FlowLayout row = (FlowLayout) body.getChildAt(0);
        while (body.getChildCount() > 1) body.removeViewAt(1);
        int upTo = Math.min(shown.getOrDefault(block.length, 0), block.held);
        int from = row.getChildCount();
        if (from > upTo) row.removeViews(upTo, from - upTo);
        for (int i = from; i < upTo; i++) row.addView(block.chip.apply(i));
        int next = Math.min(STEP, block.held - upTo);
        if (next > 0) {
            body.addView(CheckViews.button(ctx, next == 1 ? ctx.getString(R.string.more_word)
                    : ctx.getString(R.string.more_words, next), v -> {
                shown.put(block.length, upTo + next);
                fill(body, block, shown);
                // The button is gone: a screen reader goes on with the first new word.
                View fresh = row.getChildAt(upTo);
                if (fresh != null) fresh.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
            }));
        } else if (block.total > block.held) {
            body.addView(CheckViews.note(ctx, ctx.getString(R.string.more_refine, block.total - block.held)));
        }
    }
}
