package cc.pfa87.ods9;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Random;

/**
 * The player's name, as on the web (dashboard/s/player.js): a name of the
 * player's choice, checked with the server while it is typed, or Google.
 * It opens over a ranked game when the server knows no named player for this
 * device (first = true) and can be closed: the caller then leaves that game.
 * From Options (first = false) it renames.
 */
final class PlayerNameDialog extends Dialog {
    interface Listener {
        void named(JSONObject user, String sessionToken);

        /** The player prefers a Google account. */
        void google();

        /** The privacy policy, read before a name is given. */
        void privacy();
    }

    private final Activity activity;
    private final boolean first;
    private final Listener listener;
    private final String current;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final EditText input;
    private final TextView avatar;
    private final TextView count;
    private final TextView status;
    private final TextView submit;
    private final TextView later;
    private final FlowLayout ideas;
    private Runnable pendingCheck;
    private int ticket;
    private boolean busy;
    private boolean answered;
    private boolean offline;
    private boolean retriedSession;
    /** What waits while the server saves the name. */
    private final java.util.List<View> held = new java.util.ArrayList<>();
    /** The name the server last called free; only that one enables the button. */
    private String freeName = "";

    PlayerNameDialog(Activity activity, boolean first, String currentName, int waiting,
                     boolean linked, Listener listener) {
        super(activity);
        this.activity = activity;
        this.first = first;
        this.listener = listener;
        this.current = first || currentName == null ? "" : currentName.trim();
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        // A stray tap beside the card must not close a game that has just opened.
        setCanceledOnTouchOutside(!first);

        LinearLayout card = column();
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(20), dp(20), dp(20), dp(16));

        LinearLayout hero = row();
        avatar = text("?", 26, R.color.tile_ink);
        avatar.setBackgroundResource(R.drawable.bg_tile);
        avatar.setGravity(Gravity.CENTER);
        avatar.setPadding(0, 0, 0, dp(3));
        avatar.setTypeface(activity.getResources().getFont(R.font.verimots_tiles));
        avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.addView(avatar, new LinearLayout.LayoutParams(dp(48), dp(54)));
        LinearLayout heading = column();
        TextView title = text(activity.getString(first ? R.string.pn_gate_title : R.string.pn_account_title), 19, R.color.ink);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setLetterSpacing(-0.02f);
        heading.addView(title);
        TextView lead = text(activity.getString(first ? R.string.pn_gate_lead : R.string.pn_account_lead), 13, R.color.muted);
        lead.setLineSpacing(0, 1.25f);
        heading.addView(lead, top(4));
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        headingParams.setMarginStart(dp(14));
        hero.addView(heading, headingParams);
        ImageButton close = new ImageButton(activity);
        close.setImageResource(R.drawable.ic_clear);
        close.setBackgroundResource(R.drawable.bg_icon_action);
        // Over a game, closing the question leaves that game.
        close.setContentDescription(activity.getString(first ? R.string.menu_back : R.string.close_dialog));
        close.setOnClickListener(v -> dismiss());
        held.add(close);
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        closeParams.setMarginStart(dp(6));
        hero.addView(close, closeParams);
        card.addView(hero);

        if (first && waiting > 0) {
            TextView note = text(activity.getResources().getQuantityString(R.plurals.pn_waiting, waiting, waiting), 13, R.color.ok);
            note.setBackgroundResource(R.drawable.bg_status_ok);
            note.setPadding(dp(12), dp(9), dp(12), dp(9));
            note.setLineSpacing(0, 1.2f);
            card.addView(note, top(14));
        }

        TextView label = text(activity.getString(R.string.pn_label).toUpperCase(new java.util.Locale(Lang.get(activity))), 11, R.color.muted);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setLetterSpacing(0.08f);
        card.addView(label, top(16));

        LinearLayout field = row();
        field.setBackgroundResource(R.drawable.bg_input);
        field.setAddStatesFromChildren(true);
        input = new EditText(activity);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setTextSize(17);
        input.setTextColor(activity.getColor(R.color.ink));
        input.setHintTextColor(activity.getColor(R.color.dim));
        input.setHint(R.string.pn_placeholder);
        input.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(PlayerName.MAX + 4)});
        input.setPadding(dp(14), 0, dp(4), 0);
        input.setContentDescription(activity.getString(R.string.pn_label));
        input.setMinHeight(dp(52));
        field.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        count = text("0/" + PlayerName.MAX, 11, R.color.dim);
        count.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        field.addView(count);
        ImageButton dice = new ImageButton(activity);
        dice.setImageResource(R.drawable.ic_dice);
        dice.setBackgroundResource(R.drawable.bg_icon_action);
        dice.setContentDescription(activity.getString(R.string.pn_dice));
        dice.setOnClickListener(v -> fill(PlayerName.propose(Lang.get(activity), random)));
        held.add(input);
        held.add(dice);
        LinearLayout.LayoutParams diceParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        diceParams.setMarginStart(dp(6));
        diceParams.setMarginEnd(dp(2));
        field.addView(dice, diceParams);
        card.addView(field, top(6));

        status = text(activity.getString(R.string.pn_rules), 13, R.color.dim);
        status.setLineSpacing(0, 1.25f);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(status, top(8));

        ideas = new FlowLayout(activity);
        ideas.setVisibility(View.GONE);
        card.addView(ideas, top(8));

        submit = button(first ? R.string.pn_start : R.string.pn_save, true);
        submit.setOnClickListener(v -> save());
        card.addView(submit, sized(50, 14));

        later = button(R.string.pn_later, false);
        later.setVisibility(View.GONE);
        later.setOnClickListener(v -> {
            offline = true;
            answer();
        });
        held.add(later);
        card.addView(later, sized(48, 8));

        if (BuildConfig.GOOGLE_SIGN_IN && !linked) {
            TextView or = text(activity.getString(R.string.pn_or).toUpperCase(new java.util.Locale(Lang.get(activity))), 11, R.color.dim);
            or.setGravity(Gravity.CENTER);
            or.setLetterSpacing(0.12f);
            card.addView(or, top(14));
            TextView google = button(R.string.pn_google, false);
            google.setOnClickListener(v -> {
                answer();
                listener.google();
            });
            held.add(google);
            card.addView(google, sized(48, 10));
        }
        if (BuildConfig.GOOGLE_SIGN_IN) {
            TextView googleLead = text(activity.getString(linked ? R.string.pn_google_on : first ? R.string.pn_google_gate : R.string.pn_google_link), 12, R.color.muted);
            googleLead.setGravity(Gravity.CENTER);
            googleLead.setLineSpacing(0, 1.25f);
            card.addView(googleLead, top(linked ? 16 : 10));
        }

        TextView fine = text(activity.getString(R.string.pn_fine), 11, R.color.dim);
        fine.setGravity(Gravity.CENTER);
        fine.setLineSpacing(0, 1.3f);
        card.addView(fine, top(12));
        TextView privacy = text(activity.getString(R.string.privacy_title), 13, R.color.gold);
        privacy.setGravity(Gravity.CENTER);
        privacy.setMinHeight(dp(48));
        privacy.setBackgroundResource(R.drawable.bg_row_tap);
        privacy.setFocusable(true);
        privacy.setOnClickListener(v -> listener.privacy());
        card.addView(privacy, top(0));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(card);
        setContentView(scroll);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int before, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int after) {}
            @Override public void afterTextChanged(Editable s) { review(false); }
        });
        input.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            save();
            return true;
        });
        if (!current.isEmpty()) {
            input.setText(current);
            input.setSelection(0, current.length());
        }
        paintTile();
        ready();
    }

    @Override protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window == null) return;
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        int width = activity.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(Math.max(1, Math.min(width - dp(24), dp(440))), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    @Override protected void onStop() {
        ticket++;
        ui.removeCallbacksAndMessages(null);
        super.onStop();
    }

    /** Opened over a ranked game, rather than from Options. */
    boolean asksFirst() {
        return first;
    }

    /** A name, Google or "continue offline" was chosen; closing the dialog is not an answer. */
    boolean answered() {
        return answered;
    }

    /** "Continue offline": this round is played without a name. */
    boolean offline() {
        return offline;
    }

    private void answer() {
        answered = true;
        dismiss();
    }

    /** While the server saves the name, the dialog stays: closed then, the player would not know it was taken. */
    private void setBusy(boolean on) {
        busy = on;
        setCancelable(!on);
        for (View view : held) {
            view.setEnabled(!on);
            view.setAlpha(on ? 0.42f : 1f);
        }
        submit.setText(on ? R.string.pn_saving : first ? R.string.pn_start : R.string.pn_save);
        ready();
    }

    private String name() {
        return PlayerName.tidy(input.getText().toString());
    }

    private void say(int message, int color) {
        status.setText(message);
        status.setTextColor(activity.getColor(color));
    }

    private void paintTile() {
        String name = name();
        avatar.setText(PlayerName.initial(name));
        count.setText(name.codePointCount(0, name.length()) + "/" + PlayerName.MAX);
    }

    private void ready() {
        String name = name();
        boolean on = !busy && !name.isEmpty() && name.equals(freeName);
        submit.setEnabled(on);
        // Still readable while it waits for a free name.
        submit.setBackgroundResource(on ? R.drawable.bg_gold_btn : R.drawable.bg_quiet_button);
        submit.setTextColor(activity.getColor(on ? R.color.tile_ink : R.color.dim));
    }

    private void offer(JSONArray names) {
        ideas.removeAllViews();
        int shown = 0;
        for (int i = 0; names != null && i < names.length() && shown < 3; i++) {
            String name = names.optString(i, "");
            if (!PlayerName.problem(name).isEmpty()) continue;
            TextView chip = text(name, 13, R.color.gold);
            chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            chip.setBackgroundResource(R.drawable.bg_pill_quiet);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(dp(48));
            chip.setPadding(dp(14), 0, dp(14), 0);
            chip.setOnClickListener(v -> fill(name));
            ideas.addView(chip);
            shown++;
        }
        ideas.setVisibility(shown > 0 ? View.VISIBLE : View.GONE);
    }

    private void refuse(String error, String reason, JSONArray suggestions) {
        freeName = "";
        if ("pseudo_taken".equals(error)) {
            say(R.string.pn_taken, R.color.no);
            offer(suggestions);
        } else if ("pseudo_reserved".equals(error)) say(R.string.pn_reserved, R.color.no);
        else if ("invalid_pseudo".equals(error)) say(problemText(reason), R.color.no);
        else if ("too_many".equals(error)) say(R.string.pn_too_many, R.color.no);
        else {
            say(R.string.pn_network, R.color.no);
            // The connection went after the dialog opened: the round can go on
            // offline. The question returns with the server.
            if (first) later.setVisibility(View.VISIBLE);
        }
        ready();
    }

    private int problemText(String problem) {
        return "short".equals(problem) ? R.string.pn_short : "long".equals(problem) ? R.string.pn_long
                : "letters".equals(problem) ? R.string.pn_letters : "empty".equals(problem) ? R.string.pn_rules : R.string.pn_chars;
    }

    /** Explain a local problem at once, then ask the server after a pause in typing. */
    private void review(boolean immediate) {
        if (pendingCheck != null) ui.removeCallbacks(pendingCheck);
        final int mine = ++ticket;
        paintTile();
        offer(null);
        freeName = "";
        final String name = name();
        String problem = PlayerName.problem(name);
        if (!problem.isEmpty() || name.equals(current)) {
            boolean quiet = problem.isEmpty() || "empty".equals(problem) || ("short".equals(problem) && !immediate);
            if (quiet) say(R.string.pn_rules, R.color.dim);
            else say(problemText(problem), R.color.no);
            ready();
            return;
        }
        say(R.string.pn_checking, R.color.dim);
        ready();
        pendingCheck = () -> RemoteApi.checkPseudo(name, new RemoteApi.NameCb() {
            @Override public void ok(JSONObject user, String sessionToken) {
                if (mine != ticket || !isShowing()) return;
                freeName = name;
                say(R.string.pn_available, R.color.ok);
                ready();
            }

            @Override public void refused(String error, String reason, JSONArray suggestions) {
                if (mine != ticket || !isShowing()) return;
                if ("offline".equals(error) || "too_many".equals(error)) {
                    // The check is a courtesy: with no answer, let the player try to save.
                    freeName = name;
                    if (first && "offline".equals(error)) later.setVisibility(View.VISIBLE);
                    say("offline".equals(error) ? R.string.pn_network : R.string.pn_rules,
                            "offline".equals(error) ? R.color.no : R.color.dim);
                    ready();
                } else refuse(error, reason, suggestions);
            }
        });
        ui.postDelayed(pendingCheck, immediate ? 0 : 350);
    }

    private void fill(String name) {
        if (busy) return;
        input.setText(name);
        input.setSelection(input.getText().length());
        review(true);
    }

    private void save() {
        final String name = name();
        if (busy) return;
        if (!PlayerName.problem(name).isEmpty() || name.equals(current)) {
            review(true);
            return;
        }
        ticket++;
        if (pendingCheck != null) ui.removeCallbacks(pendingCheck);
        setBusy(true);
        final String session = Session.token(activity);
        RemoteApi.choosePseudo(name, new RemoteApi.NameCb() {
            @Override public void ok(JSONObject user, String sessionToken) {
                setBusy(false);
                // A Google sign-in finished first: that account is the player.
                boolean replaced = !session.equals(Session.token(activity));
                if (isShowing()) answer();
                // A link can have closed the dialog meanwhile: the name is the player's all the same.
                if (!replaced) listener.named(user, sessionToken);
            }

            @Override public void refused(String error, String reason, JSONArray suggestions) {
                setBusy(false);
                if (!isShowing()) return;
                if ("session_changed".equals(error) && !retriedSession) {
                    // The saved session is no longer the server's: start from a new player.
                    retriedSession = true;
                    Session.clear(activity);
                    freeName = name;
                    save();
                    return;
                }
                refuse(error, reason, suggestions);
            }
        });
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private TextView text(String value, float size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(activity.getColor(color));
        view.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        view.setIncludeFontPadding(false);
        return view;
    }

    private TextView button(int label, boolean primary) {
        TextView view = text(activity.getString(label), primary ? 15 : 14, primary ? R.color.tile_ink : R.color.ink);
        view.setTypeface(Typeface.create("sans-serif-medium", primary ? Typeface.BOLD : Typeface.NORMAL));
        view.setGravity(Gravity.CENTER);
        view.setBackgroundResource(primary ? R.drawable.bg_gold_btn : R.drawable.bg_pill_quiet);
        view.setClickable(true);
        view.setFocusable(true);
        view.setPadding(dp(14), dp(6), dp(14), dp(6));
        view.setMaxLines(2);
        return view;
    }

    private LinearLayout.LayoutParams top(int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(margin);
        return params;
    }

    private LinearLayout.LayoutParams sized(int height, int margin) {
        // A large text needs the room of a second line.
        float scale = Math.max(1f, activity.getResources().getConfiguration().fontScale);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                dp(Math.round(height * scale)));
        params.topMargin = dp(margin);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
