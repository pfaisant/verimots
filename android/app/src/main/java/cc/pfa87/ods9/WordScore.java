package cc.pfa87.ods9;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The score of an accepted word as it lies on the board: a square under each letter,
 *  blanks, the 50 points of a whole rack. The rules are in BoardPlay; web/word-score.js is its twin. */
final class WordScore {
    private static final int[] COLORS = {0, 0xFF9BD6F2, 0xFF58B2EE, 0xFFF6B3C0, 0xFFFF8A7A};
    private static final int[] SHORT = {0, R.string.calc_l2, R.string.calc_l3, R.string.calc_w2, R.string.calc_w3};
    private static final int[] NAMES = {0, R.string.calc_l2_name, R.string.calc_l3_name, R.string.calc_w2_name, R.string.calc_w3_name};
    private static final int[] BUTTONS = {0, R.id.calc_l2, R.id.calc_l3, R.id.calc_w2, R.id.calc_w3};

    private final Context ctx;
    private final TextView line;
    private final EvenRows tiles;
    private final View panel;
    private final TextView blank;
    private final TextView bonus;
    private final View reset;

    private String word = "";
    private BoardPlay.Values values;
    private List<BoardPlay.Spot> places = Collections.emptyList();
    private int place;
    private int run;
    private int[] under = {};
    private boolean[] blanks = {};
    private final TextView lack;
    private int lacking;
    private boolean fifty;
    private boolean whole;
    private int sel;
    private boolean open;

    WordScore(View card, TextView line) {
        ctx = card.getContext();
        this.line = line;
        tiles = card.findViewById(R.id.check_score_tiles);
        lack = card.findViewById(R.id.check_score_bag);
        panel = card.findViewById(R.id.check_score_panel);
        blank = panel.findViewById(R.id.calc_blank);
        bonus = panel.findViewById(R.id.calc_bonus);
        reset = panel.findViewById(R.id.calc_reset);
        for (int square = 1; square < BUTTONS.length; square++) {
            int key = square;
            TextView button = panel.findViewById(BUTTONS[square]);
            button.setContentDescription(button.getText() + ", " + ctx.getString(NAMES[square]));
            toggle(button, () -> under[sel] = under[sel] == key ? BoardPlay.PLAIN : key);
        }
        toggle(blank, () -> blanks[sel] = !blanks[sel]);
        toggle(bonus, () -> fifty = !fifty);
        panel.findViewById(R.id.calc_spot).setOnClickListener(v -> {
            place((place + 1) % places.size());
            for (int i = 0; i < under.length; i++) if (onBoard(i)) under[i] = BoardPlay.PLAIN;
            paint();
        });
        reset.setOnClickListener(v -> {
            clear();
            paint();
        });
    }

    private void toggle(View button, Runnable change) {
        button.setOnClickListener(v -> {
            change.run();
            paint();
        });
        button.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.ToggleButton.class.getName());
                info.setCheckable(true);
                info.setChecked(host.isSelected());
                info.setSelected(false);
            }
        });
    }

    /** {@code rack} wrote the word, around {@code onBoard}; null when it was typed, and counted with the tiles of one game. */
    void begin(String next, Lexicon lex, String rack, String onBoard, Bundle saved) {
        word = next;
        values = lex.table;
        places = rack == null ? Collections.emptyList() : BoardPlay.spots(word, onBoard, rack, values);
        lacking = lex.bagBlanks(word);
        run = places.isEmpty() ? 0 : onBoard.length();
        whole = !places.isEmpty() && word.length() - run == BoardPlay.RACK_SIZE;
        open = false;
        sel = 0;
        clear();
        if (saved != null && word.equals(saved.getString("word"))) {
            place(Math.min(saved.getInt("place"), Math.max(0, places.size() - 1)));
            under = saved.getIntArray("under");
            blanks = saved.getBooleanArray("blanks");
            fifty = saved.getBoolean("fifty");
            sel = saved.getInt("sel");
            open = saved.getBoolean("open");
        }
        tiles.removeAllViews();
        for (int i = 0; i < word.length(); i++) tiles.addView(new Cell(i));
        // Around letters of the board, the number of tiles played is known.
        bonus.setVisibility((run > 0 ? whole : word.length() >= BoardPlay.RACK_SIZE) ? View.VISIBLE : View.GONE);
        java.util.Set<String> names = new java.util.LinkedHashSet<>();
        // The player's own blanks need no explanation.
        boolean own = !places.isEmpty() && Integer.bitCount(places.get(0).jokers) <= BoardPlay.blanks(rack);
        for (int i = 0; i < word.length() && !own; i++) if ((lacking & (1 << i)) != 0) names.add(Lexicon.tileGlyph(word.charAt(i)));
        lack.setText(names.isEmpty() ? "" : ctx.getString(R.string.calc_bag, String.join(", ", names)));
        lack.setVisibility(names.isEmpty() ? View.GONE : View.VISIBLE);
        line.setBackgroundResource(R.drawable.bg_score_line);
        line.setPadding(px(12), 0, px(12), 0);
        line.setTextColor(ctx.getColor(R.color.ink));
        line.setTextSize(15);
        line.setMinHeight(px(48));
        line.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_edit, 0);
        line.setOnClickListener(v -> {
            open = !open;
            if (!open) sel = 0;
            paint();
            if (open) reveal();
        });
        line.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Button.class.getName());
                info.addAction(open ? AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE
                        : AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, ctx.getString(R.string.calc_title)));
            }

            @Override
            public boolean performAccessibilityAction(View host, int action, Bundle args) {
                if (action == AccessibilityNodeInfo.ACTION_COLLAPSE || action == AccessibilityNodeInfo.ACTION_EXPAND) return host.performClick();
                return super.performAccessibilityAction(host, action, args);
            }
        });
        paint();
    }

    /** Nothing to count: another word, a refusal, an empty field. The line is an ordinary text again. */
    void end() {
        word = "";
        tiles.removeAllViews();
        tiles.setVisibility(View.GONE);
        panel.setVisibility(View.GONE);
        lack.setVisibility(View.GONE);
        line.setBackground(null);
        line.setPadding(0, 0, 0, 0);
        line.setTextColor(ctx.getColor(R.color.muted));
        line.setTextSize(13);
        line.setMinHeight(0);
        line.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0);
        line.setOnClickListener(null);
        line.setClickable(false);
        line.setAccessibilityDelegate(null);
        line.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
    }

    /** Null when no word is being counted. */
    Bundle save() {
        if (word.isEmpty()) return null;
        Bundle out = new Bundle();
        out.putString("word", word);
        out.putInt("place", place);
        out.putIntArray("under", under);
        out.putBooleanArray("blanks", blanks);
        out.putBoolean("fifty", fifty);
        out.putInt("sel", sel);
        out.putBoolean("open", open);
        return out;
    }

    /** What the player counted, or the points as printed, for the message they share. */
    String shared() {
        return text(fifty || changed());
    }

    private String text(boolean asSum) {
        int total = BoardPlay.score(word, values, under, blanks, fifty);
        String points = Tiles.pointsLabel(ctx, total);
        if (!asSum) return ctx.getString(R.string.letters_pts, word.length(), total, Lang.pointsEnd(ctx, total));
        String sum = BoardPlay.formula(word, values, under, blanks, fifty);
        return sum.equals(String.valueOf(total)) ? points : sum + " = " + points;
    }

    private void clear() {
        under = new int[word.length()];
        fifty = whole;
        place(0);
    }

    private void place(int next) {
        place = next;
        blanks = dealt(next);
    }

    private boolean[] dealt(int at) {
        boolean[] out = new boolean[word.length()];
        int bits = at < places.size() ? places.get(at).jokers : lacking;
        for (int i = 0; i < out.length; i++) out[i] = (bits & (1 << i)) != 0;
        return out;
    }

    private boolean onBoard(int i) {
        return run > 0 && i >= places.get(place).at && i < places.get(place).at + run;
    }

    private boolean squared() {
        return Arrays.stream(under).anyMatch(square -> square != BoardPlay.PLAIN);
    }

    private boolean changed() {
        return squared() || fifty != whole || place != 0 || !Arrays.equals(blanks, dealt(0));
    }

    private int px(float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    private void paint() {
        int count = word.length();
        int label = open || squared() ? px(15) : 0;
        // The cells touch: the space between two tiles answers too.
        tiles.shape(0, px(count > 8 ? 38 : 30), px(count >= 8 ? 48 : count == 7 ? 55 : count == 6 ? 60 : 64), false,
                width -> Math.max(Math.round((width - px(5)) * 1.18f), px(48)) + px(6) + label);
        for (int i = 0; i < count; i++) ((Cell) tiles.getChildAt(i)).paint();
        tiles.setVisibility(View.VISIBLE);
        panel.setVisibility(open ? View.VISIBLE : View.GONE);
        // Tiles adding up to 24 over "74 pts": the 50 points are said.
        line.setText(text(open || fifty || changed()));
        line.setAccessibilityLiveRegion(open ? View.ACCESSIBILITY_LIVE_REGION_POLITE : View.ACCESSIBILITY_LIVE_REGION_NONE);
        boolean placed = onBoard(sel);
        panel.findViewById(R.id.calc_squares).setVisibility(placed ? View.GONE : View.VISIBLE);
        // Two places for the board's letters: the choice stays in view, whatever tile is in hand.
        panel.findViewById(R.id.calc_placed).setVisibility(placed || places.size() > 1 ? View.VISIBLE : View.GONE);
        panel.findViewById(R.id.calc_spot).setVisibility(places.size() > 1 ? View.VISIBLE : View.GONE);
        if (run > 0) {
            int at = places.get(place).at;
            ((TextView) panel.findViewById(R.id.calc_placed_text)).setText(placed ? ctx.getString(R.string.calc_on_board)
                    : ctx.getString(R.string.play_board, Lexicon.display(word.substring(at, at + run))));
        }
        for (int square = 1; square < BUTTONS.length; square++) {
            TextView button = panel.findViewById(BUTTONS[square]);
            boolean on = under[sel] == square;
            face(button, on, COLORS[square], COLORS[square]);
            button.setTextColor(on ? 0xFF14211A : COLORS[square]);
        }
        choice(blank, R.string.calc_blank, "0", blanks[sel]);
        // A game holds two blanks.
        int used = 0;
        for (boolean on : blanks) if (on) used++;
        enable(blank, blanks[sel] || used < 2);
        choice(bonus, R.string.calc_bonus, "+" + BoardPlay.RACK_BONUS, fifty);
        enable(reset, changed());
    }

    /** On its side or with a large text, the controls may open below the screen. */
    private void reveal() {
        panel.post(() -> panel.requestRectangleOnScreen(
                new android.graphics.Rect(0, 0, panel.getWidth(), Math.min(panel.getHeight(), px(112))), false));
    }

    private void choice(TextView button, int label, String points, boolean on) {
        String name = ctx.getString(label);
        SpannableString shown = new SpannableString(name + "  " + points);
        if (!on) shown.setSpan(new ForegroundColorSpan(ctx.getColor(R.color.gold)), name.length(), shown.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(shown);
        button.setTextColor(ctx.getColor(on ? R.color.tile_ink : R.color.ink));
        face(button, on, ctx.getColor(R.color.gold), 0x33F4EFE4);
    }

    private void face(View button, boolean on, int fill, int edge) {
        button.setSelected(on);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(px(12));
        shape.setColor(on ? fill : 0x59090F0B);
        shape.setStroke(px(1), on ? fill : (edge >>> 24) == 0xFF ? (edge & 0xFFFFFF) | 0x8C000000 : edge);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape, null));
    }

    private static void enable(View button, boolean on) {
        button.setEnabled(on);
        button.setAlpha(on ? 1f : 0.4f);
    }

    /** A tile of the word, the square it covers written under it. */
    private final class Cell extends View {
        private final int index;
        private final String glyph;
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Drawable face;
        private Boolean loan;

        Cell(int index) {
            super(WordScore.this.ctx);
            this.index = index;
            glyph = Lexicon.tileGlyph(word.charAt(index));
            setFocusable(true);
            setOnClickListener(v -> {
                boolean opening = !open;
                sel = index;
                open = true;
                WordScore.this.paint();
                if (opening) reveal();
            });
        }

        void paint() {
            if (loan == null || loan != blanks[index]) {
                loan = blanks[index];
                face = getContext().getDrawable(loan ? R.drawable.bg_tile_blank_set : R.drawable.bg_tile);
            }
            boolean chosen = open && sel == index;
            // Its rim goes over the tiles beside it.
            setTranslationZ(chosen ? 1 : 0);
            setSelected(chosen);
            StringBuilder said = new StringBuilder(getContext().getString(R.string.calc_tile, glyph, index + 1, word.length(),
                    Tiles.pointsLabel(getContext(), points())));
            if (loan) said.append(", ").append(getContext().getString(R.string.calc_blank));
            if (onBoard(index)) said.append(", ").append(getContext().getString(R.string.onboard_label));
            if (under[index] != BoardPlay.PLAIN) said.append(", ").append(getContext().getString(NAMES[under[index]]));
            setContentDescription(said);
            invalidate();
        }

        private int points() {
            return blanks[index] ? 0 : values.of(word.charAt(index));
        }

        @Override
        public CharSequence getAccessibilityClassName() {
            return android.widget.Button.class.getName();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float side = px(2.5f), top = px(3);
            float left = side, right = getWidth() - side;
            float width = right - left;
            float height = Math.max(Math.round(width * 1.18f), px(48));
            float bottom = top + height;
            face.setBounds(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
            face.draw(canvas);
            float flat = height - px(3);
            ink.setStyle(Paint.Style.FILL);
            ink.setTypeface(getResources().getFont(R.font.verimots_tiles));
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setColor(getContext().getColor(R.color.tile_ink));
            ink.setTextSize(Math.min(width, flat) * (glyph.length() > 1 ? 0.34f : 0.54f));
            canvas.drawText(glyph, left + width * 0.48f, top + flat * 0.48f - (ink.ascent() + ink.descent()) / 2, ink);
            ink.setTextAlign(Paint.Align.RIGHT);
            ink.setColor(0xCA312414);
            ink.setTextSize(Math.max(px(8), width * 0.21f));
            canvas.drawText(String.valueOf(points()), right - width * (loan ? 0.14f : 0.08f), top + flat - px(loan ? 5 : 3), ink);
            float round = px(8);
            if (onBoard(index)) {
                ink.setColor(0x66101C18);
                canvas.drawRoundRect(left, top, right, bottom, round, round, ink);
            }
            int square = under[index];
            ink.setStyle(Paint.Style.STROKE);
            if (square != BoardPlay.PLAIN) {
                ink.setColor(COLORS[square]);
                ink.setStrokeWidth(px(3));
                canvas.drawRoundRect(left, top, right, bottom, round, round, ink);
            }
            if (isSelected()) {
                float out = square == BoardPlay.PLAIN ? px(1.5f) : px(3);
                ink.setColor(getContext().getColor(R.color.gold));
                ink.setStrokeWidth(px(2.5f));
                canvas.drawRoundRect(left - out, top - out, right + out, bottom + out, round + out, round + out, ink);
            }
            if (square == BoardPlay.PLAIN) return;
            ink.setStyle(Paint.Style.FILL);
            ink.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setColor(COLORS[square]);
            ink.setTextSize(px(11));
            canvas.drawText(getContext().getString(SHORT[square]), getWidth() / 2f, bottom + px(16), ink);
        }
    }
}
