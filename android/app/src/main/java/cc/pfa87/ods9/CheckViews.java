package cc.pfa87.ods9;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.BooleanSupplier;

/** The small views the checker is built from: foldable headings, word chips, quiet buttons. */
final class CheckViews {
    private CheckViews() {}

    private static int px(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    private static TextView text(Context ctx, int color, float size) {
        TextView view = new TextView(ctx);
        view.setTextColor(ctx.getColor(color));
        view.setTextSize(size);
        return view;
    }

    static TextView note(Context ctx, CharSequence message) {
        TextView view = text(ctx, R.color.muted, 13);
        view.setText(message);
        view.setPadding(0, px(ctx, 6), 0, px(ctx, 6));
        return view;
    }

    /** "5 lettres  312", with a chevron: a tap folds or unfolds what follows. */
    static TextView heading(Context ctx, String label, int count, BooleanSupplier open, Runnable toggle) {
        TextView view = text(ctx, R.color.gold, 14);
        String full = label + "\u00A0\u00A0" + count;
        SpannableString styled = new SpannableString(full);
        styled.setSpan(new ForegroundColorSpan(ctx.getColor(R.color.muted)), label.length(), full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(styled);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setMinHeight(px(ctx, 48));
        Runnable chevron = () -> view.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0,
                open.getAsBoolean() ? R.drawable.ic_chevron_up : R.drawable.ic_chevron_down, 0);
        chevron.run();
        view.setBackgroundResource(R.drawable.bg_row_tap);
        view.setPadding(px(ctx, 4), px(ctx, 6), px(ctx, 8), px(ctx, 6));
        view.setFocusable(true);
        androidx.core.view.ViewCompat.setAccessibilityHeading(view, true);
        view.setOnClickListener(v -> {
            toggle.run();
            chevron.run();
        });
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.addAction(open.getAsBoolean() ? AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE
                        : AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND);
            }

            @Override
            public boolean performAccessibilityAction(View host, int action, android.os.Bundle args) {
                if (action == AccessibilityNodeInfo.ACTION_COLLAPSE || action == AccessibilityNodeInfo.ACTION_EXPAND) {
                    return host.performClick();
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
        return view;
    }

    static TextView groupTitle(Context ctx, int label) {
        TextView view = text(ctx, R.color.muted, 12);
        view.setText(label);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setPadding(0, px(ctx, 8), 0, px(ctx, 6));
        return view;
    }

    /** A word without its points; {@code gold} is the tile that makes it (-1 for none). */
    static TextView chip(Context ctx, String word, int gold) {
        TextView view = text(ctx, R.color.ink, 14);
        String shown = Lexicon.display(word);
        SpannableString styled = new SpannableString(shown);
        if (gold >= 0) {
            int from = Lexicon.display(word.substring(0, gold)).length();
            int to = from + Lexicon.tileGlyph(word.charAt(gold)).length();
            styled.setSpan(new ForegroundColorSpan(ctx.getColor(R.color.gold)), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(styled);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setLetterSpacing(0.04f);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(px(ctx, 48));
        view.setMinWidth(px(ctx, 48));
        view.setPadding(px(ctx, 12), 0, px(ctx, 12), 0);
        view.setBackgroundResource(R.drawable.bg_word_chip);
        view.setFocusable(true);
        return view;
    }

    /** One word of a play checked at once: accepted or not, its points, a tap from its page. */
    static TextView wordLine(Context ctx, String word, boolean ok, String detail) {
        TextView view = text(ctx, R.color.ink, 17);
        String shown = Lexicon.display(word);
        SpannableString styled = new SpannableString(shown + "   " + detail);
        styled.setSpan(new android.text.style.RelativeSizeSpan(0.8f), shown.length(), styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new ForegroundColorSpan(ctx.getColor(ok ? R.color.muted : R.color.no)), shown.length(), styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        view.setText(styled);
        view.setContentDescription(shown + ", " + detail);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setMinHeight(px(ctx, 48));
        view.setCompoundDrawablesRelativeWithIntrinsicBounds(ok ? R.drawable.ic_check : R.drawable.ic_clear, 0, R.drawable.ic_forward, 0);
        view.getCompoundDrawablesRelative()[0].mutate().setTint(ctx.getColor(ok ? R.color.ok : R.color.no));
        view.getCompoundDrawablesRelative()[2].mutate().setTint(ctx.getColor(R.color.dim));
        view.setCompoundDrawablePadding(px(ctx, 10));
        view.setBackgroundResource(R.drawable.bg_row_tap);
        view.setPadding(0, px(ctx, 4), px(ctx, 4), px(ctx, 4));
        view.setFocusable(true);
        return view;
    }

    static TextView button(Context ctx, CharSequence label, View.OnClickListener action) {
        TextView view = text(ctx, R.color.gold, 14);
        view.setText(label);
        view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(px(ctx, 48));
        view.setPadding(px(ctx, 14), px(ctx, 8), px(ctx, 14), px(ctx, 8));
        view.setBackgroundResource(R.drawable.bg_quiet_button);
        view.setFocusable(true);
        view.setOnClickListener(action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(ctx, 8);
        view.setLayoutParams(lp);
        return view;
    }
}
