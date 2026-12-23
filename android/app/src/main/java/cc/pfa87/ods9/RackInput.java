package cc.pfa87.ods9;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;
import java.util.Random;

/** Shared rack interaction for live rounds and saved reviews. */
final class RackInput {
    private final Activity activity;
    private final LinearLayout row;
    private final EditText input;
    private final RackSelection selection = new RackSelection();
    private final View.OnClickListener tap = this::tap;
    private Lexicon lex;
    private String rack;
    private int generation;
    private int[] shuffled;
    private AlertDialog picker;

    RackInput(Activity activity, LinearLayout row, EditText input) {
        this.activity = activity;
        this.row = row;
        this.input = input;
    }

    void dismissPicker() {
        if (picker != null) picker.dismiss();
        picker = null;
    }

    void reset() {
        dismissPicker();
        generation++;
        shuffled = null;
        selection.sync("", "");
        Tiles.clear(row);
    }

    void paint(Lexicon list, String letters, String typed, boolean closed, int bonus, boolean alpha) {
        generation++;
        rack = letters;
        lex = list;
        selection.sync(letters, closed ? "" : typed);
        Tiles.fill(row, letters, selection.used, closed ? null : tap, bonus,
                sorted(alpha), selection.faces, shuffled);
    }

    int usedCount() {
        return selection.used.size();
    }

    boolean sorted(boolean preference) {
        return preference && shuffled == null;
    }

    void resetOrder() {
        shuffled = null;
    }

    void shuffle(boolean alpha, Random random) {
        int[] order = shuffled == null ? Tiles.displayOrder(rack, alpha, new Locale(Lang.get(activity))) : shuffled;
        shuffled = RackSelection.shuffled(rack, order, random);
    }

    private void tap(View cell) {
        int index = (Integer) cell.getTag();
        if (Tiles.isBlank(rack.charAt(index))) pickJoker(index);
        else show(selection.tap(index));
    }

    void undo() {
        show(selection.undo());
    }

    private void show(String encoded) {
        input.setText(Lexicon.display(encoded));
        // An IME or LengthFilter can shorten the displayed string. Never
        // position the cursor beyond the text the view actually accepted.
        input.setSelection(input.length());
    }

    private boolean current(int ticket) {
        return generation == ticket && row.isShown() && input.isEnabled() && !activity.isDestroyed();
    }

    private void pickJoker(int rackIndex) {
        if (lex == null || picker != null) return;
        int ticket = generation;
        Character current = selection.faces.get(rackIndex);
        String codes = lex.blankLetters();
        float d = activity.getResources().getDisplayMetrics().density;
        // One scrolling panel lets Android pin the title and action buttons
        // even with large text or very little landscape height.
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(true);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(Math.round(8 * d), 0, Math.round(8 * d), Math.round(6 * d));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView note = new TextView(activity);
        note.setText(R.string.joker_pick_note);
        note.setTextColor(activity.getColor(R.color.muted));
        note.setTextSize(13);
        note.setPadding(Math.round(12 * d), Math.round(6 * d), Math.round(12 * d), Math.round(10 * d));
        content.addView(note, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        GridLayout grid = new GridLayout(activity);
        content.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int cell = Math.round(48 * d);
        int margin = Math.round(2 * d);
        int pitch = cell + margin * 2;
        int screen = activity.getResources().getDisplayMetrics().widthPixels;
        grid.setColumnCount(Math.max(1, Math.min(8, (screen - Math.round(52 * d)) / pitch)));
        content.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int room = r - l - v.getPaddingLeft() - v.getPaddingRight();
            if (room <= 0) return;
            int columns = Math.max(1, Math.min(8, room / pitch));
            if (grid.getColumnCount() != columns) grid.post(() -> grid.setColumnCount(columns));
        });
        for (int i = 0; i < codes.length(); i++) {
            char code = codes.charAt(i);
            String glyph = Lexicon.tileGlyph(code);
            TextView tile = new TextView(activity);
            tile.setText(glyph);
            tile.setGravity(Gravity.CENTER);
            tile.setTextColor(activity.getColor(R.color.tile_ink));
            tile.setTextSize(TypedValue.COMPLEX_UNIT_SP, glyph.length() > 1 ? 12 : 16);
            tile.setTypeface(activity.getResources().getFont(R.font.verimots_tiles));
            tile.setFocusable(true);
            boolean on = current != null && current == code;
            tile.setBackgroundResource(on ? R.drawable.bg_tile_blank_set : R.drawable.bg_tile);
            tile.setContentDescription(on
                    ? activity.getString(R.string.joker_tile_set, glyph)
                    : glyph);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = cell;
            lp.height = Math.round(50 * d);
            lp.setMargins(margin, margin, margin, margin);
            tile.setLayoutParams(lp);
            tile.setOnClickListener(v -> {
                if (current(ticket)) show(selection.choose(rackIndex, code));
                dismissPicker();
            });
            grid.addView(tile);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle(R.string.joker_pick_title)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null);
        if (current != null) b.setPositiveButton(R.string.joker_pick_clear, (dlg, w) -> {
            if (current(ticket)) show(selection.tap(rackIndex));
        });
        AlertDialog dialog = b.create();
        picker = dialog;
        View host = activity.getWindow().getDecorView();
        View.OnLayoutChangeListener resize = (v, l, t, r, bottom, ol, ot, or, ob) -> {
            if (dialog.isShowing() && r - l != or - ol) sizePicker(dialog, r - l, d);
        };
        dialog.setOnDismissListener(ignored -> {
            host.removeOnLayoutChangeListener(resize);
            if (picker == dialog) picker = null;
        });
        dialog.show();
        host.addOnLayoutChangeListener(resize);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(
                    activity.getDrawable(R.drawable.bg_result_card), Math.round(12 * d)));
        }
        sizePicker(dialog, host.getWidth(), d);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(activity.getColor(R.color.muted));
        if (current != null) dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(activity.getColor(R.color.gold));
    }

    private static void sizePicker(AlertDialog dialog, int width, float density) {
        if (width <= 0 || dialog.getWindow() == null) return;
        dialog.getWindow().setLayout(Math.min(width, Math.round(500 * density)),
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
