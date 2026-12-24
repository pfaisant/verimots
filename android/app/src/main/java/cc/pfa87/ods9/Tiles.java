package cc.pfa87.ods9;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.Collator;
import java.util.Collections;
import java.util.Map;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

final class Tiles {
    static void fill(LinearLayout row, String word, Set<Integer> used, View.OnClickListener tap) {
        fill(row, word, used, tap, -1, false);
    }

    static void fill(LinearLayout row, String word, Set<Integer> used, View.OnClickListener tap, int bonusIndex) {
        fill(row, word, used, tap, bonusIndex, false);
    }

    static int[] displayOrder(String rack, boolean alpha, Locale locale) {
        int n = rack == null ? 0 : rack.length();
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        if (alpha && n > 1) {
            Collator col = Collator.getInstance(locale != null ? locale : Locale.FRENCH);
            col.setStrength(Collator.PRIMARY);
            Arrays.sort(idx, (a, b) -> {
                char ca = rack.charAt(a);
                char cb = rack.charAt(b);
                boolean ba = ca == '?' || ca == '.' || ca == '*';
                boolean bb = cb == '?' || cb == '.' || cb == '*';
                if (ba != bb) return ba ? 1 : -1;
                int c = col.compare(Lexicon.tileGlyph(ca), Lexicon.tileGlyph(cb));
                return c != 0 ? c : Integer.compare(a, b);
            });
        }
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = idx[i];
        return out;
    }

    static void fill(LinearLayout row, String word, Set<Integer> used, View.OnClickListener tap, int bonusIndex, boolean alpha) {
        fill(row, word, used, tap, bonusIndex, alpha, Collections.emptyMap(), null);
    }

    static boolean isBlank(char ch) {
        return ch == '?' || ch == '.' || ch == '*';
    }

    static void clear(LinearLayout row) {
        RackLayout layout = (RackLayout) row.getTag(R.id.tile_render_token);
        if (layout != null) layout.viewport.removeOnLayoutChangeListener(layout);
        row.setTag(R.id.tile_render_token, null);
        row.removeAllViews();
    }

    /** A tap changes a tile face in place. Never tear down the sibling views
     *  while another finger, keyboard focus or TalkBack is using the rack. */
    static void fill(LinearLayout row, String word, Set<Integer> used, View.OnClickListener tap, int bonusIndex,
                     boolean alpha, Map<Integer, Character> blankFaces, int[] customOrder) {
        RackLayout layout = (RackLayout) row.getTag(R.id.tile_render_token);
        if (word == null || word.isEmpty()) {
            clear(row);
            return;
        }
        if (layout == null || !word.equals(layout.word) || row.getChildCount() < word.length()) {
            clear(row);
            layout = new RackLayout(row, word);
            row.setTag(R.id.tile_render_token, layout);
        }
        if (layout.order == null || layout.alpha != alpha || layout.custom != customOrder) {
            layout.alpha = alpha;
            layout.custom = customOrder;
            layout.order = customOrder != null ? customOrder
                    : displayOrder(word, alpha, new Locale(Lang.get(row.getContext())));
        }
        for (int slot = 0; slot < word.length(); slot++) {
            int i = layout.order[slot];
            Cell cell = (Cell) row.getChildAt(slot);
            cell.bind(i, word.charAt(i), used != null && used.contains(i),
                    i == bonusIndex, blankFaces.get(i), tap);
        }
    }

    private static final class RackLayout implements View.OnLayoutChangeListener {
        final LinearLayout row;
        final String word;
        final View viewport;
        boolean alpha;
        int[] order;
        int[] custom;

        RackLayout(LinearLayout row, String word) {
            this.row = row;
            this.word = word;
            viewport = row.getParent() instanceof HorizontalScrollView ? (View) row.getParent() : row;
            for (int slot = 0; slot < word.length(); slot++) row.addView(new Cell(row.getContext()));
            resize();
            viewport.addOnLayoutChangeListener(this);
        }

        @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
            if (r - l == or - ol || r <= l) return;
            // Covers first layout, split-screen and rotation without replacing
            // children inside the layout pass. Ignore detached racks.
            row.post(() -> {
                if (row.getTag(R.id.tile_render_token) == this) resize();
            });
        }

        void resize() {
            float d = row.getResources().getDisplayMetrics().density;
            int n = word.length();
            int available = viewport.getWidth() - viewport.getPaddingLeft() - viewport.getPaddingRight();
            if (available <= 0) available = row.getResources().getDisplayMetrics().widthPixels - Math.round(56 * d);
            int maxWidth = Math.round((n >= 8 ? 42 : n >= 7 ? 49 : n >= 6 ? 54 : 58) * d);
            int gap = Math.round((n >= 8 ? 3 : 5) * d);
            // Long checker entries can scroll. Short words should fit in full.
            int minWidth = viewport == row ? 1 : Math.round(26 * d);
            int width = Math.max(minWidth, Math.min(maxWidth, (available - (n - 1) * gap) / n));
            int height = Math.max(Math.round(width * 1.18f), Math.round(48 * d));
            for (int i = 0; i < n; i++) {
                View v = row.getChildAt(i);
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
                int margin = i == 0 ? 0 : gap;
                if (lp.width == width && lp.height == height && lp.getMarginStart() == margin) continue;
                lp.width = width;
                lp.height = height;
                lp.setMarginStart(margin);
                v.setLayoutParams(lp);
            }
        }
    }

    /** One accessible control per tile, including the score and joker mark. */
    private static final class Cell extends View {
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float density;
        private String glyph;
        private String points;
        private boolean spent;
        private boolean blank;
        private int background;

        Cell(Context ctx) {
            super(ctx);
            density = getResources().getDisplayMetrics().density;
            ink.setTypeface(getResources().getFont(R.font.verimots_tiles));
        }

        void bind(int index, char ch, boolean used, boolean bonus, Character face, OnClickListener tap) {
            boolean sameAction = isClickable() == (tap != null);
            setTag(index);
            setOnClickListener(tap);
            setClickable(tap != null);
            setFocusable(tap != null);
            boolean joker = isBlank(ch);
            String next = joker && face != null ? Lexicon.tileGlyph(face) : Lexicon.tileGlyph(ch);
            String pts = joker ? "0" : String.valueOf(Lexicon.letterScore(ch));
            int bg = joker ? (used ? R.drawable.bg_tile_blank_used
                    : face != null ? R.drawable.bg_tile_blank_set : R.drawable.bg_tile_blank)
                    : used ? R.drawable.bg_tile_used : bonus ? R.drawable.bg_tile_bonus : R.drawable.bg_tile;
            if (sameAction && background == bg && next.equals(glyph) && pts.equals(points)) return;
            boolean animateChange = glyph != null && spent != used && tap != null;
            spent = used;
            glyph = next;
            points = pts;
            background = bg;
            if (joker != blank) setLayerType(joker ? LAYER_TYPE_SOFTWARE : LAYER_TYPE_NONE, null);
            blank = joker;
            setBackgroundResource(bg);
            setSelected(used);
            Context ctx = getContext();
            // In the checker's preview, a tap takes the tile off the rack.
            boolean typed = getParent() instanceof View && ((View) getParent()).getId() == R.id.check_rack_row;
            String name = typed ? joker ? ctx.getString(R.string.remove_blank) : ctx.getString(R.string.rack_remove, glyph)
                    : joker ? (tap == null ? ctx.getString(R.string.joker_closed)
                    : face == null ? ctx.getString(R.string.joker_tile_free)
                    : ctx.getString(R.string.joker_tile_set, glyph))
                    : (bonus ? "+1 " : "") + glyph + ", " + pointsLabel(ctx, Lexicon.letterScore(ch));
            setContentDescription(name);
            animate().cancel();
            float offset = used ? 2 * density : 0;
            if (animateChange && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                animate().translationY(offset).setDuration(90).start();
            } else setTranslationY(offset);
            invalidate();
        }

        @Override public CharSequence getAccessibilityClassName() {
            return isClickable() ? android.widget.Button.class.getName() : android.widget.TextView.class.getName();
        }

        @Override protected void onDraw(Canvas c) {
            if (glyph == null) return;
            float w = getWidth(), h = getHeight() - 3 * density;
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setColor(getContext().getColor(spent ? R.color.muted : R.color.tile_ink));
            ink.setTextSize(Math.min(w, h) * (glyph.length() > 1 ? 0.34f : 0.54f));
            c.drawText(glyph, w * 0.48f, h * 0.48f - (ink.ascent() + ink.descent()) / 2, ink);
            ink.setTextAlign(Paint.Align.RIGHT);
            ink.setColor(spent ? 0xD0BED4C8 : 0xCA312414);
            ink.setTextSize(Math.max(8 * density, w * 0.21f));
            // Inside the dashes that go round a blank.
            c.drawText(points, w - w * (blank ? 0.14f : 0.08f), h - (blank ? 5 : 3) * density, ink);
            if (blank) {
                ink.setColor(0xFFE7AE3C);
                c.drawCircle(w * 0.17f, w * 0.17f, w * 0.0625f, ink);
            }
        }
    }

    static String pointsLabel(Context context, int points) {
        return context.getString(Lang.pointsEnd(context, points).isEmpty() ? R.string.point_one : R.string.pts_n, points);
    }

    /** Always show the solution. Underline each letter supplied by a blank,
     *  taking the full displayed width of CH, L·L and other digraphs. */
    private static CharSequence answer(String word, int[] jokers) {
        String shown = Lexicon.display(word);
        if (jokers == null || jokers.length == 0) return shown;
        SpannableString styled = new SpannableString(shown);
        for (int i : jokers) {
            if (i < 0 || i >= word.length()) continue;
            int start = Lexicon.display(word.substring(0, i)).length();
            int end = start + Lexicon.tileGlyph(word.charAt(i)).length();
            styled.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return styled;
    }

    private static ColorStateList resultInk(Context context, int base) {
        return new ColorStateList(new int[][]{new int[]{android.R.attr.state_selected}, new int[]{}},
                new int[]{context.getColor(R.color.gold), base});
    }

    /** A flat result row: word and score align without individual cards. */
    static LinearLayout wordRow(Context ctx, Lexicon.Play play, boolean selected, boolean mine, int inkColor) {
        String word = play.word;
        int pts = play.pts();
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Math.round(48 * d));
        row.setPadding(Math.round(8 * d), 0, Math.round(8 * d), 0);
        row.setBackgroundResource(R.drawable.bg_word_row);
        row.setSelected(selected);
        row.setFocusable(true);
        row.setTag(word);
        CharSequence shown = answer(word, play.jokers);
        row.setContentDescription(shown + ", " + pointsLabel(ctx, pts));
        TextView label = new TextView(ctx);
        label.setText(shown);
        label.setDuplicateParentStateEnabled(true);
        if (inkColor != 0) label.setTextColor(inkColor);
        else label.setTextColor(resultInk(ctx, ctx.getColor(mine ? R.color.ok : R.color.ink)));
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setTextSize(13);
        label.setIncludeFontPadding(false);
        label.setMaxLines(1);
        label.setAutoSizeTextTypeUniformWithConfiguration(10, 13, 1, TypedValue.COMPLEX_UNIT_SP);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(label, new LinearLayout.LayoutParams(0, Math.round(48 * d), 1));
        label.setGravity(Gravity.CENTER_VERTICAL);
        TextView score = new TextView(ctx);
        score.setText(String.valueOf(pts));
        score.setTextSize(12);
        score.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        score.setFontFeatureSettings("tnum");
        score.setDuplicateParentStateEnabled(true);
        score.setTextColor(resultInk(ctx, ctx.getColor(R.color.dim)));
        score.setPadding(Math.round(8 * d), 0, 0, 0);
        score.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(score, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    static TextView studyTile(Context ctx, String word) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView tile = new TextView(ctx);
        tile.setMinWidth(Math.round(52 * d));
        tile.setMinHeight(Math.round(56 * d));
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(Math.round(5 * d), Math.round(5 * d), Math.round(5 * d), Math.round(5 * d));
        tile.setIncludeFontPadding(false);
        tile.setLineSpacing(d, 1f);
        tile.setMaxLines(2);
        tile.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tile.setTypeface(ctx.getResources().getFont(R.font.verimots_tiles));
        // A three-tile word may display more letters (NY, QU, L·L, CH…).
        // Fit both the complete word and its separate, smaller points line.
        tile.setHorizontallyScrolling(false);
        tile.setAutoSizeTextTypeUniformWithConfiguration(12, 17, 1, TypedValue.COMPLEX_UNIT_SP);
        tile.setBackgroundResource(R.drawable.bg_study_tile);
        tile.setTag(word);
        tile.setFocusable(true);
        setStudySelected(tile, false);
        return tile;
    }

    static void setStudySelected(TextView tile, boolean selected) {
        Context ctx = tile.getContext();
        String word = String.valueOf(tile.getTag());
        int pts = Lexicon.worth(word);
        String shown = Lexicon.display(word);
        String label = shown + "\n" + pts + " " + ctx.getString(R.string.pts_unit);
        android.text.SpannableString styled = new android.text.SpannableString(label);
        int start = shown.length() + 1;
        styled.setSpan(new android.text.style.AbsoluteSizeSpan(10, true), start, label.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new android.text.style.StyleSpan(Typeface.NORMAL), start, label.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new android.text.style.ForegroundColorSpan(ctx.getColor(selected ? R.color.muted : R.color.tile_used_ink)), start, label.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tile.setSelected(selected);
        tile.setTextColor(ctx.getColor(selected ? R.color.gold : R.color.tile_ink));
        tile.setText(styled);
        tile.setContentDescription(shown + ", " + pts + " " + ctx.getString(R.string.pts_unit)
                + (selected ? ", " + ctx.getString(R.string.polish_selected) : ""));
    }

    static TextView resultChip(Context ctx, String word, int pts, int[] jokers) {
        return resultChip(ctx, word, pts, jokers, 0);
    }

    /** Letters of the board inside a word: a tile already in its square. */
    private static final class Square extends android.text.style.ReplacementSpan {
        private final float d;

        Square(float density) {
            d = density;
        }

        @Override
        public int getSize(android.graphics.Paint paint, CharSequence text, int start, int end, android.graphics.Paint.FontMetricsInt metrics) {
            if (metrics != null) paint.getFontMetricsInt(metrics);
            return Math.round(paint.measureText(text, start, end) + 5 * d);
        }

        @Override
        public void draw(android.graphics.Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, android.graphics.Paint paint) {
            int ink = paint.getColor();
            float width = paint.measureText(text, start, end) + 5 * d;
            paint.setColor(0x3DF4EFE4);
            canvas.drawRoundRect(x + d / 2, y + paint.ascent() * 0.98f, x + width - d / 2, y + paint.descent() * 1.1f, 4 * d, 4 * d, paint);
            paint.setColor(0xFFFFFFFF);
            canvas.drawText(text, start, end, x + 3 * d, y, paint);
            paint.setColor(ink);
        }
    }

    /** A word made around {@code run} letters of the board: these are set in the chip like tiles in their squares. */
    static TextView boardChip(Context ctx, Lexicon.Play play, int run) {
        TextView chip = resultChip(ctx, play.word, play.pts(), play.jokers);
        StringBuilder said = new StringBuilder(chip.getContentDescription());
        if (play.jokers.length > 0) {
            StringBuilder blanks = new StringBuilder();
            for (int i : play.jokers) blanks.append(blanks.length() == 0 ? "" : ", ").append(Lexicon.tileGlyph(play.word.charAt(i)));
            said.append(", ").append(ctx.getString(R.string.play_blank, blanks));
        }
        if (play.at >= 0 && run > 0) {
            SpannableString shown = new SpannableString(chip.getText());
            int from = Lexicon.display(play.word.substring(0, play.at)).length();
            String glyphs = Lexicon.display(play.word.substring(play.at, play.at + run));
            shown.setSpan(new Square(ctx.getResources().getDisplayMetrics().density), from, from + glyphs.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            chip.setText(shown);
            // The room the square takes: three words still hold on a line of a phone.
            int side = chip.getPaddingStart() - Math.round(2.5f * ctx.getResources().getDisplayMetrics().density);
            chip.setPadding(side, chip.getPaddingTop(), side, chip.getPaddingBottom());
            said.append(", ").append(ctx.getString(R.string.play_board, glyphs));
        }
        chip.setContentDescription(said);
        return chip;
    }

    static TextView resultChip(Context ctx, String word, int pts, int[] jokers, int inkColor) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView t = new TextView(ctx);
        CharSequence label = android.text.TextUtils.concat(answer(word, jokers), "  " + pts);
        SpannableString styled = new SpannableString(label);
        t.setContentDescription(Lexicon.display(word) + ", " + pointsLabel(ctx, pts));
        int numberAt = label.length() - String.valueOf(pts).length();
        styled.setSpan(new android.text.style.RelativeSizeSpan(0.78f), numberAt, label.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new android.text.style.ForegroundColorSpan(ctx.getColor(R.color.muted)), numberAt, label.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(styled);
        t.setMinHeight(Math.round(48 * d));
        t.setMinWidth(Math.round(48 * d));
        t.setGravity(Gravity.CENTER);
        t.setTextColor(inkColor != 0 ? inkColor : ctx.getColor(R.color.ink));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setLetterSpacing(0.04f);
        t.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
        t.setBackgroundResource(R.drawable.bg_word_chip);
        t.setTag(word);
        return t;
    }
}
