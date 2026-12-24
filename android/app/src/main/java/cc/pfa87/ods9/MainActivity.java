package cc.pfa87.ods9;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.StyleSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.KeyEvent;
import android.util.TypedValue;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.widget.EditText;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import androidx.core.graphics.drawable.RoundedBitmapDrawable;
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.PopupWindow;
import android.widget.PopupMenu;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;

public class MainActivity extends Activity {
    private int historyGeneration;
    private Lexicon lex;
    // Ranked Spanish rounds use FISE even if the checker uses North America.
    // Retain the other list only for the duration of such a round.
    private Lexicon preferredLex;
    private Lexicon roundLex;
    private int lexiconGeneration;
    private View paneCheck;
    private View paneGame;
    private View paneAbout;
    private TextView tabCheck;
    private TextView tabGame;
    private TextView tabAbout;
    private TextView tabBoard;
    private PopupMenu dictPop;
    private View studyDefPanel;
    private TextView studyDefHead;
    private TextView studyDefBody;
    private TextView studyDefLemma;
    private View studyFav;
    private String studyDefWord = "";
    private String studyDefShown = "";
    private int studyDefSeq;
    private View tabBar;
    private boolean imeOpen;
    private TextView live;
    private TextView brandSub;
    private int tab;
    // First visit lands on the game menu, never straight into Bingo.
    private boolean welcomeCompetition = false;
    
    private CompetitiveMode competitiveMode;
    private boolean isCompetitiveMode = false;
    private boolean isKidsMode = false;
    private boolean isTrainingMode = false;

    private EditText checkQ;
    private View checkCard;
    private TextView checkStatus;
    private TextView checkWord;
    private LinearLayout checkTiles;
    private TextView checkMeta;
    private TextView checkPos;
    private TextView checkDef;
    private TextView checkLemma;
    private TextView checkWiki;
    private View checkShare;
    private View checkTilesScroll;
    // The three tools (one word, my letters, lists), then the three kinds of list.
    private TextView[] checkTools;
    private TextView[] checkKinds;
    private View checkGem;
    private TextView checkBack;
    private TextView checkSum;
    private LinearLayout checkMatches;
    private LinearLayout checkRelated;
    private TextView checkJoker;
    private View checkRackScroll;
    private LinearLayout checkRackRow;
    private TextView checkRackCap;
    private EvenRows checkLens;
    private View checkBoardRow;
    private EditText checkBoard;
    private TextView checkBoardHelp;
    private View checkBoardClear;
    private LinearLayout checkSeveral;
    private WordScore wordScore;
    // The count of a word before the screen was built again.
    private Bundle countedWord;
    private View checkRackHelp;
    private int rackLen;
    private View authStats;
    private TextView histOpen;
    private Dialog historyDialog;
    private Dialog favoritesDialog;
    private LinearLayout historyList;
    private boolean officialDeal;
    private boolean bubblesOn;
    private int dealRequestGeneration;
    private final ExecutorService dictionaryIo = Executors.newSingleThreadExecutor();
    private Future<?> matchJob;
    private Future<?> drawJob;
    private boolean dealPending;
    private boolean lexiconFailed;
    private boolean rankedSubmitInFlight;
    private int rankedSubmitGeneration;
    private static final String[] LIST_KINDS = {"prefix", "suffix", "has"};
    private String findMode = "exact";
    private String listMode = "prefix";
    private boolean settingQuery;
    // Words unfolded in each block of the list on screen, by length.
    private java.util.Map<Integer, Integer> unfolded = new java.util.HashMap<>();
    // Where the words now on screen were opened from, the latest first.
    private final java.util.ArrayDeque<CheckStep> trail = new java.util.ArrayDeque<>();
    private CheckStep returning;
    // The words on screen answer the previous search: they wait for the new ones.
    private boolean matchesStale;
    private int lemmaSeq;
    // The player chose to play this round offline, without a name.
    private boolean offlineRound;
    // Whether the hooks and anagrams of the word on screen are unfolded.
    private boolean relatedOpen;
    // The word list what is open in the checker was looked up in. Choosing another
    // language changes the setting first and restarts the screen after.
    private String checkList = "";

    /** What the checker showed before a word was opened from it (or from a game). */
    private static final class CheckStep {
        String mode;
        String query;
        String board = "";
        String daily;
        boolean dailyRandom;
        String opened;
        int rackLen;
        int scroll;
        boolean game;
        boolean related;
        java.util.Map<Integer, Integer> unfolded;

        Bundle save() {
            Bundle out = new Bundle();
            out.putString("mode", mode);
            out.putString("query", query);
            out.putString("board", board);
            out.putString("daily", daily);
            out.putBoolean("dailyRandom", dailyRandom);
            out.putString("opened", opened);
            out.putInt("rackLen", rackLen);
            out.putInt("scroll", scroll);
            out.putBoolean("related", related);
            // Lengths and words shown, one after the other.
            ArrayList<Integer> blocks = new ArrayList<>();
            unfolded.forEach((length, shown) -> {
                blocks.add(length);
                blocks.add(shown);
            });
            out.putIntegerArrayList("unfolded", blocks);
            return out;
        }

        static CheckStep from(Bundle in) {
            CheckStep step = new CheckStep();
            step.mode = in.getString("mode", "exact");
            step.query = in.getString("query", "");
            step.board = in.getString("board", "");
            step.daily = in.getString("daily");
            step.dailyRandom = in.getBoolean("dailyRandom");
            step.opened = in.getString("opened");
            step.rackLen = in.getInt("rackLen");
            step.scroll = in.getInt("scroll");
            step.related = in.getBoolean("related");
            step.unfolded = new java.util.HashMap<>();
            ArrayList<Integer> blocks = in.getIntegerArrayList("unfolded");
            for (int i = 0; blocks != null && i + 1 < blocks.size(); i += 2) step.unfolded.put(blocks.get(i), blocks.get(i + 1));
            return step;
        }
    }
    private java.util.function.Supplier<String> lastShare;
    private String lastPlayedWord = "";
    private int lastPlayedPts;
    private String lastPlayedDef = "";
    private View checkClear;
    private View gameClear;
    private View gameSkip;
    private TextView gameAlpha;
    private View headerBack;
    private View gameRackTools;
    private boolean rackAlpha;
    private Switch alphaToggle;
    private boolean syncingAlphaToggle;
    private View gameFav;
    private View checkFav;
    private String gameDefWord = "";
    private String checkWordShown = "";
    // Which game the user picked in the menu — the header title follows this,
    // never the deal's category alone (a "hard letters" draw inside Find a
    // word used to read as a silent switch to Bingo).
    private String gameKind = "bingo";
    private RackInput rackInput;
    private View gameMenu;
    private View gamePlay;
    private View gameStudy;
    private View gameReview;
    private ReviewScreen reviews;
    private TextView gameReviewSaved;
    private TextView aboutLex;
    private TextView gameStudyBody;
    private TextView levelBeginner;
    private TextView levelConfirmed;
    private final Handler checkHandler = new Handler(Looper.getMainLooper());
    private int checkSeq;
    private final Handler activityHandler = new Handler(Looper.getMainLooper());
    private String lastActivityCheck = "";
    private TextView authStatus;
    private TextView authGoogle;
    private View authLogout;
    private View trainingTools;
    private TextView trainingPresetBtn;
    private TextView trainingMinBtn;
    private int trainingMinLen = 6;
    private TextView trainingProgress;
    private FlowLayout trainingFoundRow;
    private TextView trainingReveal;
    private TextView trainingRevealWordBtn;
    private View trainingDefBox;
    private TextView trainingDefPos;
    private View trainingDefFav;
    private TextView trainingDefBody;
    private TextView trainingDefLemma;
    private TextView trainingDefWiki;
    private View gameDefPanel;
    private String trainingDefWord = "";
    private int trainingDefSeq;
    // Revealed answers count toward completion, but are saved for review.
    private final HashSet<String> trainingRevealed = new HashSet<>();
    private final java.util.Random rnd = new java.util.Random();
    private View roundExits;
    private boolean passArmed;
    private final Runnable disarmPass = this::paintRoundExits;
    private TextView findGiveupBtn;
    private int statStreak;
    private int statBest;
    private int statWords;
    private String trainingPreset = "all";
    private final HashSet<String> trainingFound = new HashSet<>();
    private final HashSet<String> trainingNeeded = new HashSet<>();
    private boolean trainingRecorded;
    private View gameActionContent;
    private View gameOptions;
    private PopupWindow gameActionPopup;
    private LeaderboardDialog boardDialog;
    private PlayerNameDialog nameDialog;
    private String activityRoundId = java.util.UUID.randomUUID().toString();
    private Dialog statsDialog;
    private LinearLayout statsBody;
    private View gameLiveRow;
    private View authUserRow;
    private View authHelpRow;
    private TextView authName;
    private ImageView authPic;
    private TextView authPicFallback;

    private LinearLayout gameRack;
    private TextView jokerNote;
    private LinearLayout gameForm;
    private EditText gameQ;
    private TextView gameLive;
    private TextView gameCat;
    private View gameAgain;
    private TextView gameAvg;
    private View gameResult;
    private ScrollView gameScroll;
    private ScoreRing gamePct;
    private TextView gameBreak;
    private TextView gameVs;
    private LinearLayout gameTop;
    private View selectedAnswer;
    private static final int ANSWER_PAGE_SIZE = 24;
    private TextView gamePos;
    private TextView gameDef;
    private TextView gameLemma;
    private View gameWa;
    private ScoreChartView gameChart;
    private TextView gameChartAvg;
    private TextView gameChartAvgUnit;
    private TextView gameLast;
    private TextView gameLastUnit;
    private View gameSpacer;
    private View gameDock;
    private TextView gameGoal;
    private LinearLayout rackMeter;
    private TextView rackCount;
    private TextView headerDictionary;
    private boolean compactTable;
    private boolean tightTable;
    private boolean wideEntry;
    private Lexicon.Deal deal;
    private boolean closed;
    private String waText;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(Lang.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Android can deliver the original launch intent again on a locale
        // or density change, long after a shared rack was finished.
        if (savedInstanceState != null && savedInstanceState.getBoolean("linkHandled")) {
            getIntent().setData(null);
        }
        DiagLog.init(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(false);
        bars.setAppearanceLightNavigationBars(false);
        setContentView(R.layout.activity_main);
        applySystemInsets();
        bindAdaptiveHeader();
        placeCheckField();
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::navigateBack);
        }

        paneCheck = findViewById(R.id.pane_check);
        paneGame = findViewById(R.id.pane_game);
        paneAbout = findViewById(R.id.pane_about);
        tabCheck = findViewById(R.id.tab_check);
        tabGame = findViewById(R.id.tab_game);
        tabAbout = findViewById(R.id.tab_about);
        tabBoard = findViewById(R.id.tab_board);
        tabBar = findViewById(R.id.tabs);
        live = findViewById(R.id.live);
        brandSub = findViewById(R.id.brand_sub);
        aboutLex = findViewById(R.id.about_lex);
        studyDefPanel = findViewById(R.id.study_def_panel);
        studyDefHead = findViewById(R.id.study_def_head);
        studyDefBody = findViewById(R.id.study_def_body);
        studyDefLemma = findViewById(R.id.study_def_lemma);
        studyFav = findViewById(R.id.study_fav);
        headerDictionary = findViewById(R.id.header_dictionary);
        if (brandSub != null) brandSub.setOnClickListener(this::toggleDictPop);
        headerDictionary.setOnClickListener(this::toggleDictPop);
        View.OnTouchListener closeDict = (v, e) -> {
            setDictPopOpen(false);
            return false;
        };
        if (paneCheck != null) paneCheck.setOnTouchListener(closeDict);
        if (paneGame != null) paneGame.setOnTouchListener(closeDict);
        if (paneAbout != null) paneAbout.setOnTouchListener(closeDict);
        View.OnClickListener goHome = v -> {
            if (checkQ != null) checkQ.setText("");
            showTab(1);
            boolean playOn = gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
            boolean studyOn = gameStudy != null && gameStudy.getVisibility() == View.VISIBLE;
            boolean reviewOn = reviews != null && reviews.visible();
            if (!playOn && !studyOn && !reviewOn) showGameView("menu");
        };
        View mark = findViewById(R.id.mark);
        View brandTitle = findViewById(R.id.brand_title);
        if (mark != null) mark.setOnClickListener(goHome);
        if (brandTitle != null) brandTitle.setOnClickListener(goHome);
        tabCheck.setOnClickListener(v -> showTab(0));
        tabGame.setOnClickListener(v -> {
            if (tab == 1) showGameView("menu");
            else showTab(1);
        });
        tabAbout.setOnClickListener(v -> {
            showTab(2);
            if (competitiveMode != null && !competitiveMode.loggedIn() && paneAbout instanceof ScrollView) {
                paneAbout.post(() -> ((ScrollView) paneAbout).smoothScrollTo(0, 0));
            }
        });
        tabBoard.setOnClickListener(v -> showBoardDialog());

        competitiveMode = new CompetitiveMode(this);
        bubblesOn = getSharedPreferences("verimots-prefs", MODE_PRIVATE).getBoolean("bubbles", false);
        paintBuildStamp();
        offerShortcuts();
        bindLang();
        bindDicts();
        if (savedInstanceState != null) {
            findMode = savedInstanceState.getString("findMode", "exact");
            listMode = savedInstanceState.getString("listMode", "prefix");
            rackLen = savedInstanceState.getInt("rackLen", 0);
        }
        bindCheck();
        bindGame();
        bindGameMenu();
        bindAuth();
        bindOptions();
        bindStudy();
        bindDefinitionPreview(R.id.study_def_body, R.id.study_def_more, 4);
        bindDefinitionPreview(R.id.check_def, R.id.check_def_more, 6);
        bindDefinitionPreview(R.id.game_def, R.id.game_def_more, 5);
        bindDefinitionPreview(R.id.training_def_body, R.id.training_def_more, 4);
        bindFeedback();
        findViewById(R.id.privacy_link).setOnClickListener(v -> openPrivacy("#delete-account"));
        competitiveMode.setSessionChanged(this::paintAuth);
        competitiveMode.setNameNeeded(() -> { if (scoredGameOpen() && !offlineRound) showNameDialog(true); });
        paintAuth();
        paintHistory();
        if (competitiveMode.loggedIn()) syncHistory();
        // A player is a name or a Google account. With neither, the server is
        // asked (onResume): its "none" opens the name dialog over a game that
        // counts on a board. Checking words and the solo games never ask.
        competitiveMode.ensurePlayer(() -> {
            paintAuth();
            ActivityStore.flush(this);
        });
        paintChart();
        setEnabled(false);
        final int initialLexiconRequest = lexiconGeneration;
        final String initialDictionary = Dict.get(this);
        final String initialEdition = Dict.esEdition(this);
        dictionaryIo.execute(() -> {
            try {
                Lexicon loaded = Lexicon.load(this, initialDictionary, initialEdition);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || initialLexiconRequest != lexiconGeneration) return;
                    lex = preferredLex = loaded.activate();
                    checkList = listKey();
                    paintWordCount();
                    setEnabled(true);
                    if (gameStudy.getVisibility() == View.VISIBLE) paintStudy();
                    if (reviews != null) reviews.paintMenu();
                    applyIntent(getIntent());
                    maybeOpenWelcomeCompetition();
                    // A hidden checker should not fetch a definition on every launch.
                    if (tab == 0 && checkCard.getVisibility() != View.VISIBLE) doCheck(false);
                    // First-launch safety: the play pane can already be open
                    // with no deal (empty rack) — request one now.
                    boolean playOn = gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
                    if (tab == 1 && playOn && deal == null) requestDeal();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || initialLexiconRequest != lexiconGeneration) return;
                    if (aboutLex != null) aboutLex.setText(R.string.lex_unavailable);
                    if (live != null) live.setText(R.string.lex_unavailable);
                    lexiconFailed = true;
                    showDrawStatus(true);
                });
            }
        });
        android.content.SharedPreferences prefs = getSharedPreferences("verimots-prefs", MODE_PRIVATE);
        if (!prefs.getBoolean("nav-v3", false)) {
            prefs.edit().putBoolean("nav-v3", true).putInt("tab", 1).apply();
        }
        int savedTab = prefs.getInt("tab", 1);
        if (savedTab > 2) savedTab = 2;
        showTab(savedTab);
        applyBubbles();
    }

    /** A long press on the icon goes straight to a word or to one's letters, in the language of the app. */
    private void offerShortcuts() {
        List<androidx.core.content.pm.ShortcutInfoCompat> shortcuts = new ArrayList<>();
        String[] ids = {"check", "tiroir"};
        int[] labels = {R.string.shortcut_word, R.string.nav_letters};
        int[] icons = {R.drawable.ic_shortcut_word, R.drawable.ic_shortcut_letters};
        for (int i = 0; i < ids.length; i++) {
            shortcuts.add(new androidx.core.content.pm.ShortcutInfoCompat.Builder(this, ids[i])
                    .setShortLabel(getString(labels[i]))
                    .setIcon(androidx.core.graphics.drawable.IconCompat.createWithResource(this, icons[i]))
                    .setIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(RemoteApi.HOST + "/?vue=" + ids[i]), this, MainActivity.class))
                    .build());
        }
        dictionaryIo.execute(() -> androidx.core.content.pm.ShortcutManagerCompat.setDynamicShortcuts(this, shortcuts));
    }

    private void openPrivacy(String section) {
        String lang = Lang.get(this);
        String page = "en".equals(lang) ? "privacy.html" : "es".equals(lang) ? "privacidad.html"
                : "ca".equals(lang) ? "privadesa.html" : "confidentialite.html";
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RemoteApi.HOST + "/" + page + section)));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.browser_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (competitiveMode != null) competitiveMode.resumed();
        // Draws reviewed on another device show up in the badge on return.
        if (reviews != null) reviews.syncIfStale();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (competitiveMode != null) competitiveMode.stopped();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("linkHandled", getIntent().getData() == null);
        out.putString("findMode", findMode);
        out.putString("listMode", listMode);
        out.putInt("rackLen", rackLen);
        out.putString("checkList", checkList);
        out.putString("lastActivityCheck", lastActivityCheck);
        out.putBundle("checkStep", stepNow(null).save());
        out.putBundle("counted", wordScore.save());
        ArrayList<Bundle> steps = new ArrayList<>();
        // The round itself is not kept, so neither is the way back to it.
        for (CheckStep step : trail) if (!step.game) steps.add(step.save());
        out.putParcelableArrayList("trail", steps);
    }

    @Override
    protected void onRestoreInstanceState(Bundle in) {
        // The field gets its text back here: nobody is typing.
        settingQuery = true;
        super.onRestoreInstanceState(in);
        settingQuery = false;
        // Another word list: what was open belongs to the one before.
        Bundle now = in.getBundle("checkStep");
        ArrayList<Bundle> steps = in.getParcelableArrayList("trail");
        if (now == null || steps == null || !listKey().equals(in.getString("checkList"))) return;
        checkList = listKey();
        lastActivityCheck = in.getString("lastActivityCheck", "");
        for (Bundle step : steps) trail.addLast(CheckStep.from(step));
        countedWord = in.getBundle("counted");
        returning = CheckStep.from(now);
        unfolded = returning.unfolded;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyIntent(intent);
    }

    private void applyIntent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri u = intent.getData();
        if (!u.isHierarchical()) return;
        Uri authParams = u.getFragment() == null ? u : Uri.parse(RemoteApi.HOST + "/?" + u.getFragment());
        String token = authParams.getQueryParameter("token");
        if (token == null || token.isEmpty()) token = authParams.getQueryParameter("app_auth");
        String path = u.getPath() == null ? "" : u.getPath();
        boolean appAuth = ("verimots".equals(u.getScheme()) && "auth".equals(u.getHost()))
                || ("https".equals(u.getScheme()) && Uri.parse(RemoteApi.HOST).getHost().equals(u.getHost())
                    && "/auth-android-done.html".equals(path));
        if (BuildConfig.GOOGLE_SIGN_IN && appAuth && token != null && !token.isEmpty()) {
            intent.setData(null);
            competitiveMode.finishWebSignIn(token, authParams.getQueryParameter("state"), this::onSignedIn);
            return;
        }
        if ("/leaderboard.html".equals(path)) {
            intent.setData(null);
            showBoardDialog();
            return;
        }
        // Kept in the intent until the dictionary is there.
        if (lex == null || openLinkedList(u)) return;
        intent.setData(null);
        String w = linkValue(u, "w", "mot");
        String d = linkValue(u, "d", "tirage");
        String len = linkValue(u, "len", "len");
        // The page named in the link decides; without one, what the link carries does.
        String vue = linkValue(u, "vue", "vue");
        String kind = linkValue(u, "t", "t");
        if ("multi".equals(kind)) {
            // Several filters at once are for the web page: the longest one says the most here.
            String start = linkValue(u, "start", "start"), has = linkValue(u, "has", "has"), end = linkValue(u, "end", "end");
            kind = start.length() >= has.length() && start.length() >= end.length() ? "prefix" : has.length() >= end.length() ? "has" : "suffix";
            w = "prefix".equals(kind) ? start : "has".equals(kind) ? has : end;
        }
        boolean search = kind.matches("prefix|suffix|has");
        if (vue.isEmpty()) vue = d.length() >= 2 ? "jeu" : search ? "lists" : w.length() >= 2 ? "check" : "";
        if (("jeu".equals(vue) || "game".equals(vue)) && d.length() < 2) {
            // No draw in the link: the choice is the player's.
            welcomeCompetition = false;
            showTab(1);
            showGameView("menu");
        } else if ("jeu".equals(vue) || "game".equals(vue)) {
            welcomeCompetition = false;
            showTab(1);
            isKidsMode = isTrainingMode = isCompetitiveMode = false;
            gameKind = "find";
            deal = null;
            officialDeal = false;
            clearTable();
            paintAuth();
            showGameView("play");
            scheduleDraw(++dealRequestGeneration, Dict.esEdition(this),
                    list -> list.fromRack(d));
        } else if ("tiroir".equals(vue) || "rack".equals(vue)) {
            welcomeCompetition = false;
            leaveTrail();
            findMode = "rack";
            rackLen = len.matches("[2-9]|1[0-5]") ? Integer.parseInt(len) : 0;
            showQuery(Lexicon.displayRackOf(Lexicon.normalizeRack(w)), Lexicon.display(boardLetters(linkValue(u, "b", "b"))), false);
            if (w.isEmpty()) askLetters();
        } else if ("lists".equals(vue)) {
            welcomeCompetition = false;
            leaveTrail();
            if (search || !w.isEmpty()) listMode = search ? kind : "prefix";
            findMode = listMode;
            // The list the link names is the open one.
            if ("2".equals(len) || "3".equals(len)) unfolded.put("2".equals(len) ? 3 : 2, 0);
            showQuery(Lexicon.display(Lexicon.normalize(w)), false);
        } else if ("classement".equals(vue) || "board".equals(vue)) {
            showBoardDialog();
        } else if ("info".equals(vue)) {
            showTab(2);
        } else if (w.length() >= 2) {
            welcomeCompetition = false;
            // A '?' in the link is a letter to find; spaces part the words of one play.
            openTyped(Lexicon.several(w).size() > 1 ? w : Lexicon.display(Lexicon.normalizePattern(w)));
        } else if ("check".equals(vue)) {
            welcomeCompetition = false;
            openTyped("");
            askLetters();
        }
    }

    private static String linkValue(Uri u, String name, String alias) {
        String value = u.getQueryParameter(name);
        if (value == null || value.isEmpty()) value = u.getQueryParameter(alias);
        return value == null ? "" : value;
    }

    /**
     * A shared verdict or draw belongs to one word list. When it is not the
     * current one, that list is loaded first and the link opened after it.
     */
    private boolean openLinkedList(Uri u) {
        String dict = Dict.normalize(u.getQueryParameter("dict"));
        String lang = u.getQueryParameter("lang");
        if (dict.isEmpty() && lang != null && Lang.supported(lang) && !lang.equals(Lang.get(this))) {
            dict = Lang.EN.equals(lang) ? Dict.lastEnglish(this) : Dict.defaultFor(lang);
        }
        if (dict.isEmpty()) return false;
        String edition = u.getQueryParameter("ed");
        boolean table = Dict.RLA.equals(dict) && edition != null && !Dict.esEdition(this).equals(edition)
                && (Dict.ES_NA.equals(edition) || Dict.ES_FISE.equals(edition));
        if (table) {
            stopLookups();
            Dict.setEsEdition(this, edition);
        }
        if (!dict.equals(Dict.get(this))) {
            setDictionary(dict);
            return true;
        }
        if (table) {
            paintDicts();
            reloadLexicon();
        }
        return table;
    }

    private void setEnabled(boolean on) {
        if (checkQ != null) checkQ.setEnabled(on);
        View go = findViewById(R.id.game_go);
        if (go != null) go.setEnabled(on);
        if (gameQ != null) gameQ.setEnabled(on);
    }

    private void applySystemInsets() {
        View root = findViewById(R.id.root);
        if (root == null) return;
        int extraTop = root.getPaddingTop();
        int extraBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            boolean keyboard = ime.bottom > bars.bottom + 40;
            v.setPadding(
                    Math.max(bars.left, cutout.left),
                    Math.max(bars.top, cutout.top) + extraTop,
                    Math.max(bars.right, cutout.right),
                    Math.max(bars.bottom, ime.bottom) + extraBottom);
            setImeOpen(keyboard);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void bindAdaptiveHeader() {
        View chrome = findViewById(R.id.header_chrome);
        chrome.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) dismissGameActions();
            syncHeaderLayout();
        });
        chrome.post(this::syncHeaderLayout);
    }

    private void syncHeaderLayout() {
        View chrome = findViewById(R.id.header_chrome);
        if (chrome == null) return;
        if (chrome.getLayoutParams().height != dp(56)) {
            ViewGroup.LayoutParams params = chrome.getLayoutParams();
            params.height = dp(56);
            chrome.setLayoutParams(params);
        }
    }

    private void setImeOpen(boolean on) {
        if (imeOpen == on) return;
        imeOpen = on;
        dismissGameActions();
        syncChrome();
        if (gamePlay != null) updateTableSize();
    }

    private void syncGameDock() {
        if (gameDock == null) return;
        boolean playOn = tab == 1 && gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
        // Hide the chart until there are two scores or a ranked standing.
        if (imeOpen || !playOn) {
            gameDock.setVisibility(View.GONE);
            return;
        }
        boolean show = !compactTable && !isTrainingMode && gameChartAvg != null && gameChartAvg.length() > 0;
        gameDock.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void syncChrome() {
        boolean play = tab == 1 && gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
        int height = findViewById(R.id.root).getHeight();
        boolean shortScreen = height > 0 && height < dp(440);
        if (tabBar != null) tabBar.setVisibility(imeOpen || (play && shortScreen) ? View.GONE : View.VISIBLE);
        findViewById(R.id.header_chrome).setVisibility(imeOpen && shortScreen ? View.GONE : View.VISIBLE);
        TextView title = findViewById(R.id.brand_title);
        CharSequence label = play && compactTable ? kickerLabel("") : getString(R.string.app_name);
        if (!label.equals(title.getText())) title.setText(label);
        float sp = play && compactTable ? 19f : 24f;
        title.setTextSize(sp);
        syncGameDock();
    }

    /** Size against the actual play area after system bars, keyboard and
     *  navigation. Moving the title into the header keeps the rack reachable. */
    private void updateTableSize() {
        int available = gamePlay.getHeight();
        compactTable = available > 0 && available < dp(515);
        tightTable = available > 0 && available < dp(325);
        boolean inline = compactTable && gamePlay.getWidth() >= dp(525);
        if (inline != wideEntry) {
            wideEntry = inline;
            LinearLayout entry = findViewById(R.id.game_entry);
            entry.setOrientation(inline ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tools = (LinearLayout.LayoutParams) gameRackTools.getLayoutParams();
            tools.width = inline ? dp(244) : ViewGroup.LayoutParams.MATCH_PARENT;
            gameRackTools.setLayoutParams(tools);
            LinearLayout.LayoutParams form = (LinearLayout.LayoutParams) gameForm.getLayoutParams();
            form.width = inline ? 0 : ViewGroup.LayoutParams.MATCH_PARENT;
            form.weight = inline ? 1 : 0;
            form.setMarginStart(inline ? dp(10) : 0);
            gameForm.setLayoutParams(form);
        }
        // Side by side, the row carries the margin: centred views would add it twice and be cut off.
        setTopMargin(findViewById(R.id.game_entry), !inline ? 0 : tightTable ? 6 : 14);
        View stage = findViewById(R.id.game_stage);
        stage.setPadding(dp(12), dp(tightTable ? 6 : 16), dp(12), dp(tightTable ? 6 : 12));
        setTopMargin(stage, tightTable ? 4 : 12);
        setTopMargin(gameRackTools, inline ? 0 : tightTable ? 6 : 14);
        setTopMargin(gameForm, inline ? 0 : tightTable ? 6 : 16);
        setTopMargin(gameLiveRow, tightTable ? 2 : 10);
        setTopMargin(trainingTools, tightTable ? 2 : 14);
        syncChrome();
        syncTableSections();
        if (imeOpen && !closed && gameQ.hasFocus()) {
            gameForm.post(() -> {
                if (!imeOpen || !gameForm.isShown()) return;
                android.graphics.Rect bounds = new android.graphics.Rect(0, 0,
                        gameForm.getWidth(), gameForm.getHeight() + dp(6));
                gameForm.requestRectangleOnScreen(bounds, true);
            });
        } else if (!closed && gameScroll != null) {
            gameScroll.post(() -> gameScroll.scrollTo(0, 0));
        }
    }

    /** On a short, wide screen the word is written beside the three modes: the answer keeps the height. */
    private void placeCheckField() {
        android.content.res.Configuration screen = getResources().getConfiguration();
        boolean beside = screen.screenHeightDp < 480 && screen.screenWidthDp >= 600;
        placeTabs(beside, screen.screenWidthDp);
        LinearLayout head = findViewById(R.id.check_head);
        View field = findViewById(R.id.check_field), bar = findViewById(R.id.check_mode_bar), kinds = findViewById(R.id.check_kinds);
        if (beside == (field.getParent() == head)) return;
        boolean writing = checkQ != null && checkQ.hasFocus();
        ViewGroup column = (ViewGroup) head.getParent();
        ((ViewGroup) field.getParent()).removeView(field);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(beside ? 0 : ViewGroup.LayoutParams.MATCH_PARENT, dp(56), beside ? 1 : 0);
        at.setMarginStart(beside ? dp(10) : 0);
        if (beside) head.addView(field, at);
        else column.addView(field, column.indexOfChild(kinds) + 1, at);
        bar.setLayoutParams(new LinearLayout.LayoutParams(beside ? 0 : ViewGroup.LayoutParams.MATCH_PARENT, dp(beside ? 56 : 52), beside ? 1 : 0));
        ((ViewGroup.MarginLayoutParams) head.getLayoutParams()).bottomMargin = beside ? 0 : dp(10);
        ((ViewGroup.MarginLayoutParams) kinds.getLayoutParams()).bottomMargin = beside ? 0 : dp(10);
        setTopMargin(kinds, beside ? 10 : 0);
        if (writing) checkQ.requestFocus();
    }

    /** On a phone held sideways the tabs join the title: below, they would cover half of what is left. */
    private void placeTabs(boolean above, int screenWidth) {
        LinearLayout tabs = findViewById(R.id.tabs), title = findViewById(R.id.header_identity);
        if (above == (tabs.getParent() == title)) return;
        ((ViewGroup) tabs.getParent()).removeView(tabs);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(
                above ? dp(Math.min(400, screenWidth - 390)) : ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        at.setMargins(dp(above ? 4 : 12), dp(above ? 0 : 4), dp(above ? 8 : 12), dp(above ? 0 : 6));
        tabs.setPadding(dp(above ? 0 : 4), dp(above ? 0 : 4), dp(above ? 0 : 4), dp(above ? 0 : 4));
        tabs.setBackgroundResource(above ? 0 : R.drawable.bg_dock);
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView tab = (TextView) tabs.getChildAt(i);
            tab.setMinHeight(dp(above ? 48 : 56));
            tab.setPadding(tab.getPaddingLeft(), dp(above ? 4 : 6), tab.getPaddingRight(), dp(above ? 3 : 5));
            tab.setCompoundDrawablePadding(dp(above ? 2 : 4));
        }
        if (above) title.addView(tabs, title.indexOfChild(findViewById(R.id.header_dictionary)), at);
        else ((ViewGroup) findViewById(R.id.root)).addView(tabs, at);
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration screen) {
        super.onConfigurationChanged(screen);
        placeCheckField();
    }

    private void setTopMargin(View v, int margin) {
        if (v == null) return;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        if (lp.topMargin == dp(margin)) return;
        lp.topMargin = dp(margin);
        v.setLayoutParams(lp);
    }

    private void syncTableSections() {
        findViewById(R.id.game_heading).setVisibility(compactTable ? View.GONE : View.VISIBLE);
        gameGoal.setVisibility(closed || deal == null || compactTable ? View.GONE : View.VISIBLE);
        findViewById(R.id.rack_heading).setVisibility(closed || tightTable ? View.GONE : View.VISIBLE);
        boolean open = !closed && deal != null;
        if (trainingTools != null) trainingTools.setVisibility(isTrainingMode && !(tightTable && imeOpen)
                && !(closed && compactTable) ? View.VISIBLE : View.GONE);
        gameRackTools.setVisibility(open && !(imeOpen && tightTable) ? View.VISIBLE : View.GONE);
        jokerNote.setVisibility(open && !compactTable && deal.rack.indexOf('?') >= 0 ? View.VISIBLE : View.GONE);
    }

    private void paintBuildStamp() {
        TextView stamp = findViewById(R.id.about_version);
        if (stamp == null) return;
        String name = "3.1";
        int code = 20;
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi.versionName != null) name = pi.versionName;
            code = pi.versionCode;
        } catch (Exception ignored) {
        }
        RemoteApi.setAppLabel(name, code);
        stamp.setText(getString(R.string.build_stamp, name, code, BuildConfig.BUILD_TIME));
    }

    private static final String[] DICT_IDS = {Dict.ODS, Dict.CSW, Dict.WOW24, Dict.RLA, Dict.DISC};
    private static final int[] DICT_LABELS = {R.string.dict_using_ods, R.string.dict_using_csw,
            R.string.dict_using_wow24, R.string.dict_using_rla, R.string.dict_using_disc};

    private void bindDicts() {
        View edFise = findViewById(R.id.es_edition_fise);
        View edNa = findViewById(R.id.es_edition_na);
        if (edFise != null) edFise.setOnClickListener(v -> setEsEdition(Dict.ES_FISE));
        if (edNa != null) edNa.setOnClickListener(v -> setEsEdition(Dict.ES_NA));
        paintDicts();
    }

    private void toggleDictPop(View anchor) {
        if (dictPop != null) { setDictPopOpen(false); return; }
        dictPop = new PopupMenu(this, anchor);
        String selected = Dict.get(this);
        for (int i = 0; i < DICT_IDS.length; i++) {
            String label = languageName(Dict.langOf(DICT_IDS[i])) + " · " + getString(DICT_LABELS[i]);
            dictPop.getMenu().add(0, i, i, label).setCheckable(true).setChecked(DICT_IDS[i].equals(selected));
        }
        dictPop.getMenu().setGroupCheckable(0, true, true);
        dictPop.setOnMenuItemClickListener(item -> {
            setDictionary(DICT_IDS[item.getItemId()]);
            return true;
        });
        dictPop.setOnDismissListener(menu -> dictPop = null);
        dictPop.show();
    }

    private void setDictPopOpen(boolean on) {
        if (on) { if (dictPop == null) toggleDictPop(brandSub); }
        else if (dictPop != null) { dictPop.dismiss(); dictPop = null; }
    }

    private void paintDicts() {
        paintEsEdition();
        paintCaTiles();
        paintDictBadge();
    }

    /** Spanish tile set picker, shown under the RLA-ES card. */
    private void paintEsEdition() {
        View box = findViewById(R.id.es_edition);
        if (box == null) return;
        box.setVisibility(Dict.RLA.equals(Dict.get(this)) ? View.VISIBLE : View.GONE);
        String edition = Dict.esEdition(this);
        View fise = findViewById(R.id.es_edition_fise);
        View na = findViewById(R.id.es_edition_na);
        if (fise != null) fise.setBackgroundResource(Dict.ES_FISE.equals(edition) ? R.drawable.bg_dict_on : R.drawable.bg_dict_off);
        if (na != null) na.setBackgroundResource(Dict.ES_NA.equals(edition) ? R.drawable.bg_dict_on : R.drawable.bg_dict_off);
    }

    /** Catalan tile note, shown under the DISC card. */
    private void paintCaTiles() {
        View box = findViewById(R.id.ca_tiles);
        if (box == null) return;
        box.setVisibility(Dict.DISC.equals(Dict.get(this)) ? View.VISIBLE : View.GONE);
    }

    private void setEsEdition(String edition) {
        if (edition.equals(Dict.esEdition(this))) return;
        stopLookups();
        Dict.setEsEdition(this, edition);
        paintDicts();
        if (Dict.RLA.equals(Dict.get(this))) reloadLexicon();
    }

    private void paintDictBadge() {
        if (brandSub == null) return;
        String label = Dict.label(this);
        brandSub.setText(label);
        brandSub.setContentDescription(getString(R.string.dict_open) + " · " + label);
        String lang = Dict.langOf(Dict.get(this));
        int flag = Lang.EN.equals(lang) ? R.drawable.flag_en : Lang.ES.equals(lang) ? R.drawable.flag_es
                : Lang.CA.equals(lang) ? R.drawable.flag_ca : R.drawable.flag_fr;
        headerDictionary.setText(label);
        headerDictionary.setCompoundDrawablesWithIntrinsicBounds(flag, 0, R.drawable.ic_chevron_down, 0);
        headerDictionary.setContentDescription(brandSub.getContentDescription());
    }

    private void paintWordCount() {
        if (lex == null) return;
        java.util.Locale locale = new java.util.Locale(Lang.get(this));
        String n = String.format(locale, "%,d", lex.size()).replace('\u00a0', ' ');
        String label = getString(R.string.word_count, n);
        SpannableString bold = new SpannableString(label);
        int end = Math.min(n.length(), label.length());
        bold.setSpan(new StyleSpan(Typeface.BOLD), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        // Web .info-lex strong: the count reads gold inside the muted pill.
        bold.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.gold)), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (aboutLex != null) aboutLex.setText(bold);
        if (live != null) live.setText(label);
        paintDictBadge();
    }

    private void bindLang() {
        TextView choice = findViewById(R.id.language_choice);
        choice.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, choice);
            for (int i = 0; i < Lang.ALL.length; i++) {
                String code = Lang.ALL[i];
                menu.getMenu().add(0, i, i, languageName(code)).setCheckable(true).setChecked(code.equals(Lang.get(this)));
            }
            menu.getMenu().setGroupCheckable(0, true, true);
            menu.setOnMenuItemClickListener(item -> { setLang(Lang.ALL[item.getItemId()]); return true; });
            menu.show();
        });
        paintLangToggle();
        paintDicts();
    }

    private String languageName(String code) {
        Locale locale = new Locale(code);
        String name = locale.getDisplayLanguage(locale);
        return name.isEmpty() ? code : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }

    private void paintLangToggle() {
        TextView choice = findViewById(R.id.language_choice);
        if (choice == null) return;
        String language = languageName(Lang.get(this));
        choice.setText(language);
        choice.setContentDescription(getString(R.string.lang_switch) + " · " + language);
    }

    private void setLang(String lang) {
        if (lang.equals(Lang.get(this))) return;
        stopLookups();
        Dict.syncFromLang(this, lang);
        Lang.set(this, lang);
        if (Build.VERSION.SDK_INT < 33) recreate();
    }

    private void setDictionary(String dict) {
        if (dict.equals(Dict.get(this))) return;
        String nextLang = Dict.langOf(dict);
        stopLookups();
        Dict.set(this, dict);
        paintDicts();
        if (!nextLang.equals(Lang.get(this))) {
            Lang.set(this, nextLang);
            if (Build.VERSION.SDK_INT < 33) recreate();
            return;
        }
        reloadLexicon();
    }

    /** The word list, with its set of tiles, that the checker's words belong to. */
    private String listKey() {
        return Dict.get(this) + ":" + Dict.esEdition(this);
    }

    /** What the checker is still looking up belongs to the search, or the word list, being left. */
    private void stopLookups() {
        checkSeq++;
        checkHandler.removeCallbacksAndMessages(null);
        activityHandler.removeCallbacksAndMessages(null);
        if (matchJob != null) matchJob.cancel(false);
    }

    private void reloadLexicon() {
        final int request = ++lexiconGeneration;
        final String dictionary = Dict.get(this);
        final String edition = Dict.esEdition(this);
        // Options can change the dictionary while an old game is off screen.
        // Invalidate its answers and pending callbacks before loading the new list.
        cancelDraw();
        lexiconFailed = false;
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        stopLookups();
        defSeq++;
        deal = null;
        lex = preferredLex = roundLex = null;
        officialDeal = false;
        clearTable();
        leaveTrail();
        paintCheckBack();
        hideMatches();
        checkCard.setVisibility(View.GONE);
        checkRelated.setVisibility(View.GONE);
        setEnabled(false);
        if (aboutLex != null) aboutLex.setText(R.string.loading);
        if (live != null) live.setText(R.string.loading);
        dictionaryIo.execute(() -> {
            try {
                Lexicon loaded = Lexicon.load(this, dictionary, edition);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || request != lexiconGeneration) return;
                    lex = preferredLex = loaded.activate();
                    checkList = listKey();
                    paintWordCount();
                    setEnabled(true);
                    if (gameStudy.getVisibility() == View.VISIBLE) paintStudy();
                    boolean linked = getIntent() != null && getIntent().getData() != null;
                    if (linked) applyIntent(getIntent());
                    else if (tab == 0) doCheck(false);
                    // Révisions are per dictionary: a replay of the old list ends.
                    if (reviews != null) {
                        reviews.paintMenu();
                        if (reviews.visible()) reviews.open(null, false);
                    }
                    if (tab == 1 && gamePlay != null && gamePlay.getVisibility() == View.VISIBLE) {
                        requestDeal();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || request != lexiconGeneration) return;
                    if (aboutLex != null) aboutLex.setText(R.string.lex_unavailable);
                    if (live != null) live.setText(R.string.lex_unavailable);
                    lexiconFailed = true;
                    showDrawStatus(true);
                });
            }
        });
    }

    private String defMessage(String key) {
        if ("offline".equals(key)) return getString(R.string.def_need_net);
        if ("unavailable".equals(key)) return getString(R.string.def_unavailable);
        if ("missing".equals(key)) return getString(R.string.def_missing);
        return key == null || key.isEmpty() ? getString(R.string.def_need_net) : key;
    }

    // The header names the game the user picked, full stop. The deal's
    // category ("hard letters", "long word"\u2026) used to leak in here and read
    // as the app hopping between games on every deal.
    private String kickerLabel(String cat) {
        if ("find".equals(gameKind)) return getString(isKidsMode ? R.string.kids_cat : R.string.menu_find);
        if ("combi".equals(gameKind)) return getString(R.string.menu_training);
        if ("bingo".equals(gameKind)) return getString(R.string.menu_comp);
        return categoryLabel(cat);
    }

    private String categoryLabel(String cat) {
        if ("bingo".equals(cat)) return getString(R.string.cat_bingo);
        if ("long".equals(cat)) return getString(R.string.cat_long);
        if ("hard".equals(cat)) return getString(R.string.cat_hard);
        if ("kids".equals(cat)) return getString(R.string.kids_cat);
        if ("training-all".equals(cat)) return getString(R.string.training_all);
        if ("training-seven".equals(cat)) return getString(R.string.training_seven);
        if ("training-eight".equals(cat)) return getString(R.string.training_eight);
        if ("training-plusOne".equals(cat)) return getString(R.string.training_plus_one);
        if ("training-joker".equals(cat)) return getString(R.string.training_joker);
        if ("training-hard".equals(cat)) return getString(R.string.training_hard);
        if ("training-small".equals(cat)) return getString(R.string.training_small);
        return getString(R.string.challenge);
    }

    private void showTab(int which) {
        dismissGameActions();
        if (which != tab) hideKeyboard();
        if (which != 1 && dealPending) cancelDraw();
        tab = which;
        getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .edit().putInt("tab", which).apply();
        setDictPopOpen(false);
        paneCheck.setVisibility(which == 0 ? View.VISIBLE : View.GONE);
        paneGame.setVisibility(which == 1 ? View.VISIBLE : View.GONE);
        paneAbout.setVisibility(which == 2 ? View.VISIBLE : View.GONE);
        styleTab(tabCheck, which == 0);
        styleTab(tabGame, which == 1);
        styleTab(tabAbout, which == 2);
        styleTab(tabBoard, false);
        paintDictBadge();
        syncHeaderBack();
        closeNameQuestion();
        Lexicon active = which == 1 && roundLex != null ? roundLex : preferredLex;
        if (active != null && lex != active) lex = active.activate();
        if (which == 0 && lex != null && checkQ != null && checkCard.getVisibility() != View.VISIBLE) {
            doCheck(false);
        }
        if (which == 1) {
            boolean playOn = gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
            boolean studyOn = gameStudy != null && gameStudy.getVisibility() == View.VISIBLE;
            if (!playOn && !studyOn && !reviews.visible()) {
                if (welcomeCompetition && lex != null) openWelcomeCompetition();
                else showGameView("menu");
            } else if (playOn && deal == null && lex != null) {
                // Sign-in/out emptied the table while another tab was up.
                requestDeal();
            }
            checkPlayer();
        }
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void requestDeal() {
        if (deal != null || tab != 1 || dealPending || gamePlay.getVisibility() != View.VISIBLE) return;
        showDrawStatus(lexiconFailed);
        if (lex == null) return;
        dealPending = true;
        final int request = ++dealRequestGeneration;
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        final boolean requestKids = isKidsMode;
        final boolean requestCompetitive = isCompetitiveMode;
        final String requestLang = Lang.get(this);
        if (requestKids) {
            competitiveMode.fetchTrail(true, new CompetitiveMode.TrailCallback() {
                @Override
                public void onTrail(String trailId, String category, String rack) {
                    onTrail(trailId, category, rack, "");
                }

                @Override
                public void onTrail(String trailId, String category, String rack, String seed) {
                    if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                    RemoteApi.fetchBoard(trailId, requestLang, true, new RemoteApi.BoardCb() {
                        @Override
                        public void ok(org.json.JSONArray top, org.json.JSONObject me) {
                            if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                            officialDeal = competitiveMode.ranked();
                            scheduleDraw(request, Dict.ES_FISE, list -> me != null ? list.kidsDeal() : list.fromRack(rack, seed));
                        }

                        @Override
                        public void error(String message) {
                            if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                            officialDeal = true;
                            scheduleDraw(request, Dict.ES_FISE, list -> list.fromRack(rack, seed));
                        }
                    });
                }

                @Override
                public void onError(String message) {
                    if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                    officialDeal = false;
                    scheduleDraw(request, Dict.esEdition(MainActivity.this), Lexicon::kidsDeal);
                }
            });
        } else if (requestCompetitive) {
            competitiveMode.fetchTrail(new CompetitiveMode.TrailCallback() {
                @Override
                public void onTrail(String trailId, String category, String rack) {
                    if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                    RemoteApi.fetchBoard(trailId, requestLang, new RemoteApi.BoardCb() {
                        @Override
                        public void ok(org.json.JSONArray top, org.json.JSONObject me) {
                            if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                            officialDeal = competitiveMode.ranked();
                            scheduleDraw(request, Dict.ES_FISE, list -> me != null ? list.challenge() : list.fromRack(rack));
                        }

                        @Override
                        public void error(String message) {
                            if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                            officialDeal = true;
                            scheduleDraw(request, Dict.ES_FISE, list -> list.fromRack(rack));
                        }
                    });
                }

                @Override
                public void onError(String message) {
                    if (!isDealRequestCurrent(request, requestKids, requestCompetitive, requestLang)) return;
                    Toast.makeText(MainActivity.this, R.string.play_offline, Toast.LENGTH_SHORT).show();
                    officialDeal = false;
                    scheduleDraw(request, Dict.esEdition(MainActivity.this), Lexicon::challenge);
                }
            });
        } else {
            officialDeal = false;
            localDraw(request, Dict.esEdition(this));
        }
    }

    private void cancelDraw() {
        dealRequestGeneration++;
        dealPending = false;
        if (drawJob != null) drawJob.cancel(false);
        drawJob = null;
    }

    private void showDrawStatus(boolean failed) {
        View stage = findViewById(R.id.game_stage);
        TextView loading = findViewById(R.id.game_loading);
        stage.setVisibility(View.GONE);
        loading.setVisibility(View.VISIBLE);
        loading.setText(failed ? getString(R.string.lex_unavailable) + " · " + getString(R.string.retry_action)
                : getString(lex == null ? R.string.loading : R.string.preparing_rack));
        loading.setEnabled(failed);
    }

    private void nextDraw() {
        if (lex == null) return;
        deal = null;
        clearTable();
        officialDeal = competitiveMode.ranked() && (isKidsMode || isCompetitiveMode);
        localDraw(dealRequestGeneration, officialDeal ? Dict.ES_FISE : Dict.esEdition(this));
        checkPlayer();
    }

    private void localDraw(int request, String edition) {
        // Snapshot every choice before handing the job to the worker.
        boolean kids = isKidsMode, training = isTrainingMode;
        String preset = trainingPreset;
        int min = trainingMinLen;
        scheduleDraw(request, edition, list -> kids ? list.kidsDeal()
                : training ? list.training(preset, min) : list.challenge());
    }

    private void scheduleDraw(int request, String edition, Function<Lexicon, Lexicon.Deal> factory) {
        dealPending = true;
        showDrawStatus(false);
        String dictionary = Dict.get(this);
        Lexicon preferred = preferredLex;
        drawJob = dictionaryIo.submit(() -> {
            try {
                Lexicon list = preferred != null && (!Dict.RLA.equals(dictionary) || preferred.edition().equals(edition))
                        ? preferred : Lexicon.load(this, dictionary, edition);
                Lexicon.Deal next = factory.apply(list);
                runOnUiThread(() -> {
                    if (!currentDraw(request)) return;
                    lex = roundLex = list.activate();
                    dealPending = false;
                    startDeal(next);
                });
            } catch (Exception e) {
                DiagLog.error("game", "draw", e);
                runOnUiThread(() -> {
                    if (!currentDraw(request)) return;
                    dealPending = false;
                    showDrawStatus(true);
                });
            }
        });
    }

    private boolean currentDraw(int request) {
        return !isFinishing() && !isDestroyed() && request == dealRequestGeneration
                && tab == 1 && deal == null && gamePlay.getVisibility() == View.VISIBLE;
    }

    private boolean isDealRequestCurrent(int request, boolean kids, boolean competitive, String lang) {
        return currentDraw(request)
                && kids == isKidsMode
                && competitive == isCompetitiveMode
                && lang.equals(Lang.get(this));
    }

    private void styleTab(TextView t, boolean on) {
        t.setSelected(on);
        t.setBackgroundResource(on ? R.drawable.bg_nav_on : R.drawable.bg_nav);
        int color = getColor(on ? R.color.gold : R.color.dim);
        t.setTextColor(color);
        android.graphics.drawable.Drawable[] icons = t.getCompoundDrawables();
        for (android.graphics.drawable.Drawable icon : icons) {
            if (icon != null) icon.mutate().setTint(color);
        }
    }

    /** The Tools tab shows/hides the floating bubbles (feedback + share) that
     *  used to sit permanently over the chart and results — the overlap the
     *  bottom bar could not resolve. Hidden by default during play. */
    private void toggleBubbles() {
        bubblesOn = !bubblesOn;
        getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .edit().putBoolean("bubbles", bubblesOn).apply();
        applyBubbles();
    }

    private void applyBubbles() {
        View fab = findViewById(R.id.feedback_fab);
        if (fab != null) fab.setVisibility(View.GONE);
        // Sharing is now a menu action, independent of floating bubbles.
    }

    private void bindCheck() {
        checkQ = findViewById(R.id.check_q);
        checkCard = findViewById(R.id.check_card);
        checkStatus = findViewById(R.id.check_status);
        checkWord = findViewById(R.id.check_word);
        checkTiles = findViewById(R.id.check_tiles);
        checkTilesScroll = checkTiles != null && checkTiles.getParent() instanceof View
                ? (View) checkTiles.getParent() : null;
        checkMeta = findViewById(R.id.check_meta);
        checkPos = findViewById(R.id.check_pos);
        checkDef = findViewById(R.id.check_def);
        checkLemma = findViewById(R.id.check_lemma);
        checkWiki = findViewById(R.id.check_wiki);
        checkShare = findViewById(R.id.check_share);
        checkMatches = findViewById(R.id.check_matches);
        checkRelated = findViewById(R.id.check_related);
        checkSum = findViewById(R.id.check_sum);
        checkBack = findViewById(R.id.check_back);
        checkBack.setOnClickListener(v -> popTrail());
        checkGem = findViewById(R.id.check_gem);
        checkGem.setOnClickListener(v -> typeInQuery("L·L"));
        bindTools();
        checkJoker = findViewById(R.id.check_joker);
        checkRackScroll = findViewById(R.id.check_rack_scroll);
        checkRackRow = findViewById(R.id.check_rack_row);
        checkRackCap = findViewById(R.id.check_rack_cap);
        checkLens = findViewById(R.id.check_lens);
        checkSeveral = findViewById(R.id.check_several);
        wordScore = new WordScore(checkCard, checkMeta);
        bindBoardField();
        checkRackHelp = findViewById(R.id.check_rack_help);
        checkClear = findViewById(R.id.check_clear);
        checkFav = findViewById(R.id.check_fav);
        if (checkFav != null) {
            checkFav.setOnClickListener(v -> {
                if (checkWordShown.isEmpty() || lex == null) return;
                FavStore.toggle(this, checkWordShown, lex.tableScore(checkWordShown));
                paintFavStar(checkFav, checkWordShown);
            });
        }
        if (checkClear != null) {
            checkClear.setOnClickListener(v -> {
                checkQ.setText("");
                checkQ.requestFocus();
                scrollCheck(0);
            });
        }
        if (checkJoker != null) {
            checkJoker.setOnClickListener(v -> {
                if ("rack".equals(findMode)) addJoker();
                else typeInQuery("?");
            });
        }
        TextView ex = findViewById(R.id.check_rack_ex);
        if (ex != null) {
            ex.setOnClickListener(v -> {
                checkBoard.setText("");
                checkQ.setText("AERTIN?");
                checkQ.setSelection(checkQ.length());
            });
        }
        checkQ.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (settingQuery) return;
                // Typing starts a new search: nothing to go back to.
                leaveTrail();
                doCheck(false);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        checkQ.setOnEditorActionListener((v, action, e) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE
                    || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                doCheck(true);
                // The answer is under the keyboard.
                hideKeyboard();
                return true;
            }
            return false;
        });
        // Back at the table for another word: the first key replaces the last one. Entering the
        // field does it (paintModes); so does a tap when only the keyboard had been put away.
        checkQ.setOnClickListener(v -> {
            boolean screenKeys = getResources().getConfiguration().keyboard == android.content.res.Configuration.KEYBOARD_NOKEYS;
            if (!imeOpen && screenKeys && "exact".equals(findMode) && checkQ.length() > 0) checkQ.post(checkQ::selectAll);
        });
        checkShare.setOnClickListener(v -> {
            if (lastShare != null) share(lastShare.get());
        });
    }

    private void bindBoardField() {
        checkBoardRow = findViewById(R.id.check_board_row);
        checkBoard = findViewById(R.id.check_board);
        checkBoardHelp = findViewById(R.id.check_board_help);
        checkBoardClear = findViewById(R.id.check_board_clear);
        checkBoard.setFilters(new android.text.InputFilter[]{
                new android.text.InputFilter.AllCaps(),
                // On the board a blank stands for one letter, and that letter is what counts.
                (source, start, end, dest, at, to) -> {
                    String typed = source.subSequence(start, end).toString();
                    if (typed.indexOf('?') < 0 && typed.indexOf('*') < 0) return null;
                    sayBoardHelp(R.string.onboard_blank);
                    return typed.replace("?", "").replace("*", "");
                },
                new android.text.InputFilter.LengthFilter(24)});
        checkBoard.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                if (settingQuery) return;
                sayBoardHelp(R.string.onboard_help);
                leaveTrail();
                doCheck(false);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        checkBoard.setOnEditorActionListener((v, action, e) -> {
            hideKeyboard();
            return true;
        });
        checkBoardClear.setOnClickListener(v -> {
            checkBoard.setText("");
            checkBoard.requestFocus();
        });
    }

    private void sayBoardHelp(int message) {
        checkBoardHelp.setText(message);
        checkBoardHelp.setTextColor(getColor(message == R.string.onboard_blank ? R.color.hint_orange : R.color.dim));
        checkBoardHelp.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    }

    /** Letters side by side on the board: known ones, and room for one of the rack at least. */
    private static String boardLetters(String typed) {
        String run = Lexicon.normalize(typed);
        return run.length() > 14 ? run.substring(0, 14) : run;
    }

    /** Opened from the launcher to write something: the keyboard is already there. */
    private void askLetters() {
        checkQ.post(() -> {
            checkQ.requestFocus();
            WindowCompat.getInsetsController(getWindow(), checkQ).show(WindowInsetsCompat.Type.ime());
        });
    }

    private String shareOk(String word, String line, String def) {
        return getString(R.string.share_check_ok, Lexicon.display(word), line, def, Dict.label(this), wordLink(word, Dict.esEdition(this)));
    }

    private String lettersPts(String word, int pts) {
        return getString(R.string.letters_pts, word.length(), pts, Lang.pointsEnd(this, pts));
    }

    /** Empty checker → the word of the day, with its definition, in the card. */
    private boolean discoverSeen;

    private String dailyStepKey = "";
    private int dailyStep;
    private boolean dailyRandom;

    private void paintDailyWord() {
        paintDailyWord(returning != null && returning.daily != null ? returning.dailyRandom : discoverSeen);
    }

    /** Empty checker → a word to discover: the day's word first, a random one
     *  afterwards (each clear, or the ↻ button). */
    private void paintDailyWord(boolean random) {
        if (lex == null || checkCard == null) return;
        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        keyFmt.setTimeZone(TimeZone.getTimeZone("Europe/Paris"));
        String day = keyFmt.format(new Date());
        // The web key is day|lang|dict|edition, the edition being the Spanish
        // tile set and "fise" for every other language (worker.js dailyWord).
        String lang = Lang.get(this);
        String dailyKey = day + "|" + lang + "|" + Dict.get(this) + "|"
                + (Lang.ES.equals(lang) ? Dict.esEdition(this) : Dict.ES_FISE);
        if (!dailyKey.equals(dailyStepKey)) {
            dailyStepKey = dailyKey;
            dailyStep = 0;
        }
        CheckStep back = returning;
        returning = null;
        // Coming back from a word of its definition, the same card is waiting.
        final String word = back != null && back.daily != null ? back.daily
                : random ? lex.randomWord() : lex.dailyWord(dailyKey, dailyStep);
        discoverSeen = true;
        dailyRandom = random;
        if (word == null) {
            checkCard.setVisibility(View.GONE);
            return;
        }
        Locale loc = "en".equals(Lang.get(this)) ? Locale.UK
                : "es".equals(Lang.get(this)) ? new Locale("es", "ES")
                : Lang.CA.equals(Lang.get(this)) ? new Locale("ca", "ES")
                : Locale.FRANCE;
        String when = new SimpleDateFormat("EEEE d MMMM", loc).format(new Date());
        int pts = lex.tableScore(word);
        checkCard.setVisibility(View.VISIBLE);
        View next = findViewById(R.id.check_daily_next);
        if (next != null) {
            next.setVisibility(View.VISIBLE);
            next.setOnClickListener(v -> paintDailyWord(true));
        }
        checkStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
        checkStatus.setContentDescription(null);
        checkStatus.setText(random ? getString(R.string.daily_random_title) : getString(R.string.daily_title) + " · " + when);
        checkStatus.setTextColor(getColor(R.color.muted));
        checkStatus.setBackground(null);
        checkStatus.setPadding(0, dp(4), 0, dp(4));
        checkWord.setVisibility(View.GONE);
        checkSeveral.setVisibility(View.GONE);
        wordScore.end();
        checkWordShown = word;
        if (checkFav != null) {
            checkFav.setVisibility(View.VISIBLE);
            paintFavStar(checkFav, word);
        }
        if (checkTilesScroll != null) checkTilesScroll.setVisibility(View.VISIBLE);
        Tiles.fill(checkTiles, word, null, null);
        if (checkTiles != null) checkTiles.setOnClickListener(v -> openFrom(word));
        checkRelated.setVisibility(View.GONE);
        findViewById(R.id.check_meta_row).setVisibility(View.VISIBLE);
        checkMeta.setText(lettersPts(word, pts) + " · " + getString(R.string.daily_tap));
        checkPos.setText("");
        showDefinition(true);
        checkDef.setText(R.string.def_pending);
        if (checkLemma != null) checkLemma.setVisibility(View.GONE);
        showPage(checkWiki, null);
        checkShare.setVisibility(View.VISIBLE);
        lastShare = () -> shareOk(word, lettersPts(word, pts), "");
        final int seq = ++checkSeq;
        comeBack(back, checkCard);
        RemoteApi.define(word, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != checkSeq) return;
                if (!random && onlyInflections(text) && skipDailyWord()) return;
                checkPos.setText(pos);
                paintDef(checkDef, checkLemma, text, lemma, word);
                showPage(checkWiki, url);
            }

            @Override
            public void empty(String message) {
                if (seq != checkSeq) return;
                if (!random && "missing".equals(message) && skipDailyWord()) return;
                checkPos.setText("");
                checkDef.setText(defMessage(message));
                if (checkLemma != null) checkLemma.setVisibility(View.GONE);
            }
        }, Lang.get(this));
    }

    /** A word worth discovering has a definition of its own: like the web, step
     *  past up to three undefined or inflection-only candidates for the day. */
    private boolean skipDailyWord() {
        if (dailyStep >= 3) return false;
        dailyStep++;
        paintDailyWord(false);
        return true;
    }

    private static final java.util.regex.Pattern INFLECTION = java.util.regex.Pattern.compile(
            "personne du|impératif de|participe |pluriel de|féminin de|masculin de|singulier de|forme de "
                    + "|forma (?:verbal|flexiva|del)|plural de|femenino de|masculino de|participio de|conjugación de",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

    /** Same test as isInflectionDef() in game.js, applied to every sense line. */
    static boolean onlyInflections(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        boolean any = false;
        for (String line : text.split("\n")) {
            if (line.trim().isEmpty()) continue;
            any = true;
            if (!INFLECTION.matcher(line).find()) return false;
        }
        return any;
    }

    private void doCheck(boolean immediateDef) {
        // Invalidate earlier lookups even if this edit is empty or invalid.
        stopLookups();
        if (checkQ == null) return;
        String typed = checkQ.getText().toString();
        boolean blank = typed.trim().isEmpty();
        if (blank) lastActivityCheck = "";
        if (checkClear != null) checkClear.setVisibility(blank ? View.GONE : View.VISIBLE);
        paintCheckBack();
        if (lex == null) return;
        if ("rack".equals(findMode)) {
            findWords("rack", Lexicon.normalizeRack(typed));
        } else if (!"exact".equals(findMode)) {
            String query = Lexicon.normalize(typed);
            findWords(query.isEmpty() ? "short" : findMode, query);
        } else if (typed.indexOf('?') >= 0) {
            findWords("pattern", Lexicon.normalizePattern(typed));
        } else {
            hideMatches();
            List<String> words = Lexicon.several(typed);
            if (words.size() > 1) showSeveral(words);
            else showVerdict(words.isEmpty() ? Lexicon.normalize(typed) : words.get(0), immediateDef);
        }
    }

    private void showVerdict(String word, boolean immediateDef) {
        CheckStep back = word.length() < 2 ? null : returning;
        if (word.length() < 2) {
            if (word.isEmpty()) paintDailyWord();
            else checkCard.setVisibility(View.GONE);
            wordScore.end();
            countedWord = null;
            returning = null;
            return;
        }
        returning = null;
        // At the table, a verdict must not hand out words: only the way back finds them unfolded.
        relatedOpen = back != null && back.related;
        if (checkTiles != null) checkTiles.setOnClickListener(null);
        View dailyNext = findViewById(R.id.check_daily_next);
        if (dailyNext != null) dailyNext.setVisibility(View.GONE);
        boolean ok = lex.has(word);
        boolean unplayable = ok && lex.unplayable(word);
        int pts = ok && !unplayable ? lex.tableScore(word) : 0;
        String shown = Lexicon.display(word);
        String status = getString(unplayable ? R.string.listed_unplayable : ok ? R.string.playable : R.string.not_in_list, Dict.label(this));
        checkCard.setVisibility(View.VISIBLE);
        checkSeveral.setVisibility(View.GONE);
        paintStatus(status, unplayable ? R.color.hint_orange : ok ? R.color.ok : R.color.no,
                unplayable ? R.drawable.bg_status_warn : ok ? R.drawable.bg_status_ok : R.drawable.bg_status_no);
        sayVerdict(shown + ", " + status, immediateDef ? 0 : 700);
        // Tiles already spell the word — the headline only shows when refused.
        checkWord.setText(shown);
        checkWord.setVisibility(ok ? View.GONE : View.VISIBLE);
        checkWordShown = ok ? word : "";
        if (checkFav != null) {
            checkFav.setVisibility(ok ? View.VISIBLE : View.GONE);
            paintFavStar(checkFav, checkWordShown);
        }
        boolean counted = ok && !unplayable;
        boolean tooLong = word.length() > 15;
        if (checkTilesScroll != null) checkTilesScroll.setVisibility(unplayable ? View.VISIBLE : View.GONE);
        Tiles.fill(checkTiles, unplayable ? word : "", null, null);
        findViewById(R.id.check_meta_row).setVisibility(ok || tooLong ? View.VISIBLE : View.GONE);
        if (counted) {
            // Made with the player's letters, it keeps their blanks, the board's letters and the bonus.
            CheckStep from = trail.peek();
            boolean made = from != null && "rack".equals(from.mode) && word.equals(from.opened);
            wordScore.begin(word, lex, made ? Lexicon.normalizeRack(from.query) : null, made ? boardLetters(from.board) : "", countedWord);
        } else {
            wordScore.end();
            checkMeta.setText(unplayable ? getString(R.string.unplayable_kw) : tooLong ? getString(R.string.too_long, word.length()) : "");
        }
        countedWord = null;
        checkPos.setText("");
        showDefinition(ok);
        checkDef.setText(ok ? getString(R.string.def_pending) : "");
        if (checkLemma != null) checkLemma.setVisibility(View.GONE);
        showPage(checkWiki, null);
        checkShare.setVisibility(View.VISIBLE);
        String link = wordLink(word, Dict.esEdition(this));
        lastShare = counted ? () -> shareOk(word, wordScore.shared(), "")
                : () -> getString(unplayable ? R.string.share_unplayable : R.string.share_check_no, shown, Dict.label(this), link);
        if (tooLong) checkRelated.setVisibility(View.GONE);
        else findRelated(word, ok, back);
        if (!ok) return;
        // Coming back to a word is not another lookup.
        if (back != null && back.opened != null) lastActivityCheck = lookupKey(word);
        else if (immediateDef) rememberLookup(word, pts);
        else activityHandler.postDelayed(() -> rememberLookup(word, pts), 700);
        final String lang = Lang.get(this);
        final int seq = checkSeq;
        Runnable fetch = () -> RemoteApi.define(word, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != checkSeq) return;
                checkPos.setText(pos);
                paintDef(checkDef, checkLemma, text, lemma, word);
                showPage(checkWiki, url);
                String def = text == null || text.isEmpty() ? "" : text + "\n";
                if (counted) lastShare = () -> shareOk(word, wordScore.shared(), def);
            }

            @Override
            public void empty(String message) {
                if (seq != checkSeq) return;
                checkPos.setText("");
                checkDef.setText(defMessage(message));
                if (checkLemma != null) checkLemma.setVisibility(View.GONE);
            }
        }, lang);
        if (immediateDef) fetch.run();
        else checkHandler.postDelayed(fetch, 180);
    }

    private void paintStatus(String text, int ink, int background) {
        checkStatus.setText(text);
        checkStatus.setTextColor(getColor(ink));
        checkStatus.setBackgroundResource(background);
        checkStatus.setPadding(dp(10), dp(4), dp(10), dp(4));
    }

    /** Every word one play makes: a single verdict, then each word, a tap away from its page. */
    private void showSeveral(List<String> words) {
        CheckStep back = returning;
        returning = null;
        wordScore.end();
        checkWordShown = "";
        checkSeveral.removeAllViews();
        StringBuilder refused = new StringBuilder();
        int no = 0;
        for (String word : words) {
            boolean listed = lex.has(word), ok = listed && !lex.unplayable(word);
            if (!ok) {
                no++;
                refused.append(refused.length() == 0 ? "" : ", ").append(Lexicon.display(word));
            }
            TextView row = CheckViews.wordLine(this, word, ok, ok ? Tiles.pointsLabel(this, lex.tableScore(word))
                    : getString(listed ? R.string.listed_unplayable : R.string.not_in_list, Dict.label(this)));
            row.setTag(word);
            row.setOnClickListener(v -> openFrom(word));
            checkSeveral.addView(row);
        }
        String status = no == 0 ? getString(R.string.several_ok, Dict.label(this))
                : no == 1 ? getString(R.string.several_no_one, Dict.label(this)) : getString(R.string.several_no_n, no, Dict.label(this));
        checkCard.setVisibility(View.VISIBLE);
        checkSeveral.setVisibility(View.VISIBLE);
        paintStatus(status, no == 0 ? R.color.ok : R.color.no, no == 0 ? R.drawable.bg_status_ok : R.drawable.bg_status_no);
        sayVerdict(status + (no == 0 ? "" : ": " + refused), 700);
        for (int id : new int[]{R.id.check_daily_next, R.id.check_fav, R.id.check_word, R.id.check_meta_row, R.id.check_related, R.id.check_lemma, R.id.check_share}) {
            findViewById(id).setVisibility(View.GONE);
        }
        if (checkTilesScroll != null) checkTilesScroll.setVisibility(View.GONE);
        showDefinition(false);
        checkDef.setText("");
        lastShare = null;
        comeBack(back, checkCard);
    }

    private void showDefinition(boolean on) {
        for (int id : new int[]{R.id.check_def_line, R.id.check_pos, R.id.check_def}) {
            findViewById(id).setVisibility(on ? View.VISIBLE : View.GONE);
        }
    }

    /** A screen reader hears the verdict once the typing pauses, not at each letter. */
    private void sayVerdict(String message, long delay) {
        checkStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
        checkStatus.setContentDescription(null);
        checkHandler.postDelayed(() -> {
            checkStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            checkStatus.setContentDescription(message);
        }, Math.max(1, delay));
    }

    /** The word's page on the web, with the list that gave the verdict. */
    private String wordLink(String word, String edition) {
        return RemoteApi.HOST + "/?w=" + Uri.encode(Lexicon.display(word)) + listOf(edition);
    }

    private String listOf(String edition) {
        String dict = Dict.get(this);
        return "&lang=" + Lang.get(this) + "&dict=" + dict + (Dict.RLA.equals(dict) ? "&ed=" + edition : "");
    }

    /** The tiles the round was drawn with: a ranked Spanish draw always uses the international set. */
    private String roundEdition() {
        return roundLex != null ? roundLex.edition() : Dict.esEdition(this);
    }

    private void bindGameMenu() {
        gameMenu = findViewById(R.id.game_menu);
        gamePlay = findViewById(R.id.game_play);
        gamePlay.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) updateTableSize();
        });
        paneGame.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int inset = Math.max(0, (r - l - dp(620)) / 2);
            // After this pass: asked for during it, the children would keep their first width.
            if (v.getPaddingLeft() != inset) v.post(() -> v.setPadding(inset, 0, inset, 0));
        });
        gameStudy = findViewById(R.id.game_study);
        levelBeginner = findViewById(R.id.level_beginner);
        levelConfirmed = findViewById(R.id.level_confirmed);
        View menuComp = findViewById(R.id.menu_comp);
        View menuTraining = findViewById(R.id.menu_training);
        View menuFind = findViewById(R.id.menu_find);
        View menuStudy = findViewById(R.id.menu_study);
        View backStudy = findViewById(R.id.study_back);
        if (menuComp != null) menuComp.setOnClickListener(v -> pickGame("competitive"));
        if (menuTraining != null) menuTraining.setOnClickListener(v -> pickGame("training"));
        if (menuFind != null) menuFind.setOnClickListener(v -> pickGame("find"));
        if (menuStudy != null) menuStudy.setOnClickListener(v -> pickGame("study"));
        gameReview = findViewById(R.id.game_review);
        reviews = new ReviewScreen(this, new ReviewScreen.Host() {
            @Override public Lexicon lexicon() { return lex; }
            @Override public void leave() { showGameView("menu"); }
            @Override public void hideKeyboard() { MainActivity.this.hideKeyboard(); }
            @Override public void onAlphaChanged() { syncAlphaFromPrefs(); }
        });
        View menuReview = findViewById(R.id.menu_review);
        if (menuReview != null) menuReview.setOnClickListener(v -> pickGame("review"));
        if (backStudy != null) backStudy.setOnClickListener(v -> showGameView("menu"));
        // One "Retour" lives in the top bar (same row as the brand, dictionary
        // and language pills): back to the game menu from a game, back to the
        // checker from the game menu.
        headerBack = findViewById(R.id.header_back);
        if (headerBack != null) headerBack.setOnClickListener(v -> {
            if (tab != 1) return;
            if (reviews != null && reviews.visible() && reviews.back()) return;
            showGameView("menu");
        });
        if (levelBeginner != null) levelBeginner.setOnClickListener(v -> setLevel("beginner"));
        if (levelConfirmed != null) levelConfirmed.setOnClickListener(v -> setLevel("confirmed"));
        paintLevel();
        showGameView("menu");
    }

    private boolean beginnerLevel() {
        return "beginner".equals(getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .getString("level", "confirmed"));
    }

    private void setLevel(String level) {
        getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .edit().putString("level", "beginner".equals(level) ? "beginner" : "confirmed")
                .apply();
        paintLevel();
    }

    private void paintLevel() {
        boolean beginner = beginnerLevel();
        styleLevelChip(levelBeginner, beginner);
        styleLevelChip(levelConfirmed, !beginner);
    }

    private void styleLevelChip(TextView chip, boolean on) {
        if (chip == null) return;
        chip.setSelected(on);
        chip.setBackgroundResource(on ? R.drawable.bg_seg_on : 0);
        chip.setTextColor(getColor(on ? R.color.tile_ink : R.color.muted));
    }

    /** "Comment ça marche" for the current game — replaces the old goal line. */
    private void showGameRules() {
        int title = isTrainingMode ? R.string.training_rules_title
                : isCompetitiveMode ? R.string.bingo_rules_title : R.string.find_rules_title;
        int body = isTrainingMode ? R.string.training_rules_body
                : isCompetitiveMode ? R.string.bingo_rules_body
                : isKidsMode ? R.string.kids_rules_body : R.string.find_rules_body;
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        if (dlg.getWindow() != null) {
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.94f);
            dlg.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void showGameView(String view) {
        dismissGameActions();
        if (!"play".equals(view)) {
            if (dealPending) cancelDraw();
            roundLex = null;
            if (preferredLex != null && preferredLex != lex) lex = preferredLex.activate();
            hideKeyboard();
        }
        if (gameMenu != null) gameMenu.setVisibility("menu".equals(view) ? View.VISIBLE : View.GONE);
        if (gamePlay != null) gamePlay.setVisibility("play".equals(view) ? View.VISIBLE : View.GONE);
        if (gameStudy != null) gameStudy.setVisibility("study".equals(view) ? View.VISIBLE : View.GONE);
        if (gameReview != null) gameReview.setVisibility("review".equals(view) ? View.VISIBLE : View.GONE);
        if ("menu".equals(view) && reviews != null) reviews.paintMenu();
        syncPlayBoard();
        syncGameDock();
        syncHeaderBack();
        closeNameQuestion();
    }

    /** The top-bar "Retour" leads from a game back to the game menu, as on the
     *  web; the menu itself is a tab root and keeps the brand mark. */
    private void syncHeaderBack() {
        if (headerBack == null) return;
        boolean inGame = tab == 1 && gameMenu != null && gameMenu.getVisibility() != View.VISIBLE;
        syncChrome();
        headerBack.setVisibility(inGame ? View.VISIBLE : View.GONE);
        headerDictionary.setVisibility(inGame || tab == 2 ? View.GONE : View.VISIBLE);
        gameOptions.setVisibility(inGame && gamePlay.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE);
        View mark = findViewById(R.id.mark);
        if (mark != null) mark.setVisibility(inGame ? View.GONE : View.VISIBLE);
    }

    private void pickGame(String choice) {
        if ("review".equals(choice)) {
            showGameView("review");
            if (reviews != null) reviews.open(null, false);
            return;
        }
        if ("study".equals(choice)) {
            paintStudy();
            showGameView("study");
            return;
        }
        isCompetitiveMode = "competitive".equals(choice);
        isTrainingMode = "training".equals(choice);
        isKidsMode = "find".equals(choice) && beginnerLevel();
        gameKind = isCompetitiveMode ? "bingo" : isTrainingMode ? "combi" : "find";
        if (isCompetitiveMode) {
            isKidsMode = false;
            isTrainingMode = false;
        }
        deal = null;
        officialDeal = false;
        clearTable();
        paintAuth();
        showGameView("play");
        requestDeal();
        checkPlayer();
    }

    /** Empties the play table while a deal is in flight, so the previous
     *  game's rack, chips and result never linger under the new kicker. */
    private void clearTable() {
        cancelDraw();
        roundLex = null;
        offlineRound = false;
        defSeq++;
        closed = false;
        rackInput.reset();
        if (gameQ != null) {
            gameQ.setText("");
            gameQ.setEnabled(false);
        }
        if (gameForm != null) gameForm.setVisibility(View.INVISIBLE);
        if (gameLive != null) gameLive.setText("");
        if (gameResult != null) gameResult.setVisibility(View.GONE);
        if (gameTop != null) {
            selectedAnswer = null;
            gameTop.removeAllViews();
        }
        if (gameAgain != null) gameAgain.setVisibility(View.GONE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.VISIBLE);
        if (gameRackTools != null) gameRackTools.setVisibility(View.GONE);
        if (gameCat != null) gameCat.setText(kickerLabel(""));
        syncTableSections();
        trainingFound.clear();
        trainingNeeded.clear();
        clearTrainingChips();
        hideTrainingDef();
        paintRoundExits();
        paintClearAll();
        paintShare(null);
        syncLiveRow();
    }

    /** Web parity: after a sign-in or sign-out the ranked view is rebuilt
     *  from scratch — same mode + same rack must not short-circuit it. */
    private void rebuildRanked() {
        if (isTrainingMode || !(isCompetitiveMode || isKidsMode)) return;
        deal = null;
        officialDeal = false;
        clearTable();
        boolean playOn = tab == 1 && gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
        if (playOn && lex != null) requestDeal();
    }

    private void onSignedIn() {
        // Signed in from the browser while the name was being asked here.
        closeNameQuestion();
        ActivityStore.flush(this);
        if (reviews != null) ReviewStore.sync(this, () -> reviews.paintMenu());
        paintAuth();
        syncHistory();
        refreshBoards();
        rebuildRanked();
    }

    /** The player's name: a gate when the device has no named player (first), otherwise a rename. */
    private void showNameDialog(boolean first) {
        if (isFinishing() || isDestroyed()) return;
        if (nameDialog != null && nameDialog.isShowing()) return;
        if (first && competitiveMode.named()) return;
        PlayerNameDialog dialog = new PlayerNameDialog(this, first, competitiveMode.userName(),
                competitiveMode.waitingActivities(), competitiveMode.loggedIn(), new PlayerNameDialog.Listener() {
            @Override public void named(org.json.JSONObject user, String sessionToken) {
                competitiveMode.playerNamed(user, sessionToken);
                if (isFinishing() || isDestroyed()) return;
                ActivityStore.flush(MainActivity.this);
                paintAuth();
                refreshBoards();
                // A new player starts on an official draw; a rename keeps the round in play.
                if (first) rebuildRanked();
            }

            @Override public void google() {
                competitiveMode.signIn(MainActivity.this::onSignedIn);
            }

            @Override public void privacy() {
                openPrivacy("");
            }
        });
        // No name, no ranked game: the other games are one tap away.
        if (first) dialog.setOnDismissListener(d -> {
            if (dialog.offline()) offlineRound = true;
            else if (!dialog.answered() && !competitiveMode.named() && scoredGameOpen()) showGameView("menu");
        });
        nameDialog = dialog;
        dialog.show();
    }

    /** A link can leave the ranked game, or a sign-in answer, while the name is being asked. */
    private void closeNameQuestion() {
        if (nameDialog != null && nameDialog.isShowing() && nameDialog.asksFirst()
                && (!scoredGameOpen() || competitiveMode.named())) nameDialog.dismiss();
    }

    /** A game that counts asks who is playing, however its table came on screen. */
    private void checkPlayer() {
        if (scoredGameOpen() && !offlineRound && !competitiveMode.named()) competitiveMode.refreshSession(true);
    }

    /** Bingo and the beginners' draws count on a board that shows names. */
    private boolean scoredGameOpen() {
        return tab == 1 && gamePlay != null && gamePlay.getVisibility() == View.VISIBLE && (isCompetitiveMode || isKidsMode);
    }

    private void signOutAndRebuild() {
        historyGeneration++;
        competitiveMode.signOut();
        // No player on this device any more: the server's "none" brings the name dialog.
        competitiveMode.refreshSession(true);
        statStreak = 0;
        statBest = 0;
        statWords = 0;
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        if (statsDialog != null && statsDialog.isShowing()) statsDialog.dismiss();
        paintAuth();
        paintHistory();
        refreshBoards();
        rebuildRanked();
    }

    private void maybeOpenWelcomeCompetition() {
        if (tab != 1 || !welcomeCompetition) return;
        boolean playOn = gamePlay != null && gamePlay.getVisibility() == View.VISIBLE;
        boolean studyOn = gameStudy != null && gameStudy.getVisibility() == View.VISIBLE;
        if (playOn || studyOn) {
            welcomeCompetition = false;
            return;
        }
        openWelcomeCompetition();
    }

    private void openWelcomeCompetition() {
        welcomeCompetition = false;
        pickGame("competitive");
    }

    private void bindAuth() {
        authStatus = findViewById(R.id.auth_status);
        authGoogle = findViewById(R.id.auth_google);
        authLogout = findViewById(R.id.auth_logout);
        authUserRow = findViewById(R.id.auth_user_row);
        authName = findViewById(R.id.auth_name);
        authPic = findViewById(R.id.auth_pic);
        authPicFallback = findViewById(R.id.auth_pic_fallback);
        trainingTools = findViewById(R.id.training_tools);
        trainingPresetBtn = findViewById(R.id.training_preset_btn);
        trainingMinBtn = findViewById(R.id.training_min_btn);
        trainingProgress = findViewById(R.id.training_progress);
        trainingFoundRow = findViewById(R.id.training_found_row);
        trainingReveal = findViewById(R.id.training_reveal);
        trainingRevealWordBtn = findViewById(R.id.training_reveal_word);
        trainingDefBox = findViewById(R.id.training_def_box);
        trainingDefPos = findViewById(R.id.training_def_pos);
        trainingDefFav = findViewById(R.id.training_def_fav);
        trainingDefBody = findViewById(R.id.training_def_body);
        trainingDefLemma = findViewById(R.id.training_def_lemma);
        trainingDefWiki = findViewById(R.id.training_def_wiki);
        gameDefPanel = findViewById(R.id.game_def_panel);
        if (trainingDefFav != null) trainingDefFav.setOnClickListener(v -> {
            if (trainingDefWord.isEmpty() || lex == null) return;
            FavStore.toggle(this, trainingDefWord, lex.tableScore(trainingDefWord));
            paintFavStar(trainingDefFav, trainingDefWord);
        });
        roundExits = findViewById(R.id.round_exits);
        findGiveupBtn = findViewById(R.id.find_giveup_btn);
        findGiveupBtn.setOnClickListener(v -> {
            if (!isCompetitiveMode) skipPlay();
            else if (passArmed) passRound();
            else armPass();
        });
        authStats = findViewById(R.id.auth_stats);
        if (authStats != null) authStats.setOnClickListener(v -> showUserStatsDialog());
        if (authGoogle != null) authGoogle.setOnClickListener(v -> competitiveMode.signIn(this::onSignedIn));
        authHelpRow = findViewById(R.id.auth_help_row);
        View authBrowser = findViewById(R.id.auth_browser);
        if (authBrowser != null) authBrowser.setOnClickListener(v -> competitiveMode.signInWithBrowser());
        View authLog = findViewById(R.id.auth_log);
        if (authLog != null) authLog.setOnClickListener(v -> showDiagDialog());
        View aboutLogs = findViewById(R.id.about_logs);
        if (aboutLogs != null) aboutLogs.setOnClickListener(v -> showDiagDialog());
        if (authLogout != null) authLogout.setOnClickListener(v -> signOutAndRebuild());
        if (authName != null) {
            authName.setContentDescription(getString(R.string.pn_edit));
            authName.setOnClickListener(v -> showNameDialog(false));
        }
        histOpen = findViewById(R.id.hist_open);
        if (histOpen != null) histOpen.setOnClickListener(v -> showHistoryDialog());
        TextView favOpen = findViewById(R.id.fav_open);
        if (favOpen != null) favOpen.setOnClickListener(v -> showFavoritesDialog());
        bindTrainingControls();
    }

    /** Web :disabled — opacity .4, no tap. */
    private void setPillEnabled(View pill, boolean on) {
        if (pill == null) return;
        pill.setEnabled(on);
        pill.setAlpha(on ? 1f : 0.4f);
    }

    /** Feedback keeps a stable height while composing a word. */
    private void syncLiveRow() {
        if (gameLiveRow == null || gameLive == null) return;
        boolean open = !closed && deal != null;
        gameLiveRow.setVisibility(open ? View.VISIBLE : View.GONE);
    }

    /** Closing a round clears validation feedback. */
    private void closeLiveRow() {
        if (gameLive != null) gameLive.setVisibility(View.GONE);
        syncLiveRow();
    }

    private void bindTrainingControls() {
        trainingPreset = getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .getString("training-preset", "all");
        if (!java.util.Arrays.asList(TRAINING_KEYS).contains(trainingPreset)) trainingPreset = "all";
        trainingMinLen = getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .getInt("training-min", 6);
        if (trainingMinLen < 2 || trainingMinLen > 7) trainingMinLen = 6;
        if (trainingPresetBtn != null) trainingPresetBtn.setOnClickListener(v -> pickTrainingPreset());
        if (trainingMinBtn != null) {
            trainingMinBtn.setOnClickListener(v -> {
                // Discreet cycle 2+ → … → 7 : the chip stays tiny, no dialog.
                trainingMinLen = trainingMinLen >= 7 ? 2 : trainingMinLen + 1;
                getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                        .edit().putInt("training-min", trainingMinLen).apply();
                paintTrainingSelectors();
                if (isTrainingMode && lex != null) nextDraw();
            });
        }
        paintTrainingSelectors();
        if (trainingReveal != null) trainingReveal.setOnClickListener(v -> finishTraining(false));
        if (trainingRevealWordBtn != null) trainingRevealWordBtn.setOnClickListener(v -> revealTrainingWord());
        paintTrainingProgress();
    }

    private static final String[] TRAINING_KEYS = {"all", "seven", "eight", "plusOne", "joker", "hard", "small"};
    private static final int[] TRAINING_LABELS = {
            R.string.training_all, R.string.training_seven, R.string.training_eight,
            R.string.training_plus_one, R.string.training_joker, R.string.training_hard,
            R.string.training_small
    };

    private int trainingPresetIndex() {
        for (int i = 0; i < TRAINING_KEYS.length; i++) {
            if (TRAINING_KEYS[i].equals(trainingPreset)) return i;
        }
        return 0;
    }

    /** One dropdown for the mode instead of the old chip row. */
    private void pickTrainingPreset() {
        String[] items = new String[TRAINING_LABELS.length];
        for (int i = 0; i < TRAINING_LABELS.length; i++) items[i] = getString(TRAINING_LABELS[i]);
        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_training)
                .setSingleChoiceItems(items, trainingPresetIndex(), (dialog, which) -> {
                    dialog.dismiss();
                    if (TRAINING_KEYS[which].equals(trainingPreset)) return;
                    trainingPreset = TRAINING_KEYS[which];
                    getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                            .edit().putString("training-preset", trainingPreset).apply();
                    paintTrainingSelectors();
                    if (isTrainingMode && lex != null) nextDraw();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void paintTrainingSelectors() {
        if (trainingPresetBtn != null) {
            trainingPresetBtn.setText(getString(TRAINING_LABELS[trainingPresetIndex()]) + "  ▾");
        }
        if (trainingMinBtn != null) {
            // The min-length filter only means something on the free "all" mode.
            boolean on = "all".equals(trainingPreset);
            trainingMinBtn.setVisibility(on ? View.VISIBLE : View.GONE);
            trainingMinBtn.setText(trainingMinLen >= 7 ? "7" : trainingMinLen + "+");
            trainingMinBtn.setContentDescription(getString(R.string.training_min_cd, trainingMinLen));
        }
    }

    private void paintTrainingProgress() {
        if (trainingProgress == null) return;
        trainingProgress.setText(getString(R.string.training_progress, trainingFound.size(), trainingNeeded.size(), ""));
    }

    private void paintTrainingStats() {
        if (gameAvg == null) return;
        String suffix = "-" + Lang.get(this);
        android.content.SharedPreferences prefs = getSharedPreferences("verimots-training", MODE_PRIVATE);
        int plays = prefs.getInt("plays" + suffix, 0);
        gameAvg.setVisibility(plays == 0 ? View.GONE : View.VISIBLE);
        int solved = prefs.getInt("solved" + suffix, 0);
        gameAvg.setText(getString(R.string.training_rounds, solved, plays));
        gameAvg.setContentDescription(getString(R.string.training_stats, solved, plays));
    }

    private void recordTraining(boolean solved) {
        if (trainingRecorded) return;
        trainingRecorded = true;
        String suffix = "-" + Lang.get(this);
        android.content.SharedPreferences prefs = getSharedPreferences("verimots-training", MODE_PRIVATE);
        prefs.edit()
                .putInt("plays" + suffix, prefs.getInt("plays" + suffix, 0) + 1)
                .putInt("solved" + suffix, prefs.getInt("solved" + suffix, 0) + (solved ? 1 : 0))
                .apply();
        paintTrainingStats();
    }

    private void paintAuth() {
        boolean on = competitiveMode.loggedIn();
        // A guest with a chosen name has an account row too: the name, and Google below to keep it everywhere.
        boolean named = competitiveMode.named();
        tabAbout.setText(R.string.options_title);
        tabAbout.setContentDescription(getString(R.string.options_title));
        tabAbout.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_tab_about, 0, 0);
        styleTab(tabAbout, tab == 2 && (boardDialog == null || !boardDialog.isShowing()));
        TextView authTitle = findViewById(R.id.auth_title);
        if (authTitle != null) authTitle.setText(on ? R.string.google_account : named ? R.string.player_account : R.string.login_title);
        boolean trouble = BuildConfig.GOOGLE_SIGN_IN && !on && competitiveMode.signInTrouble();
        if (authStatus != null) {
            authStatus.setText(competitiveMode.sessionOffline()
                    ? (on ? R.string.account_saved_offline : R.string.play_offline)
                    : trouble ? R.string.sign_in_failed : R.string.sign_in_hint);
            authStatus.setVisibility(on && !competitiveMode.sessionOffline() ? View.GONE : View.VISIBLE);
        }
        if (!BuildConfig.GOOGLE_SIGN_IN) {
            if (authTitle != null) authTitle.setText(R.string.player_account);
            if (authStatus != null) authStatus.setText(R.string.preview_profile);
        }
        if (authGoogle != null) authGoogle.setVisibility(on || !BuildConfig.GOOGLE_SIGN_IN ? View.GONE : View.VISIBLE);
        if (authHelpRow != null) authHelpRow.setVisibility(trouble ? View.VISIBLE : View.GONE);
        if (authUserRow != null) authUserRow.setVisibility(named ? View.VISIBLE : View.GONE);
        // Signing a guest out would orphan its standing: only a Google account can leave and come back.
        if (authLogout != null) authLogout.setVisibility(on ? View.VISIBLE : View.GONE);
        if (named) {
            String name = displayName();
            if (authName != null) {
                authName.setText(name);
                authName.setContentDescription(getString(R.string.pn_edit) + " : " + name);
            }
            paintAvatar(authPic, authPicFallback, name, on ? competitiveMode.userPicture() : "");
        }
        syncTableSections();
        if (!isTrainingMode) {
            hideTrainingDef();
        }
        paintRoundExits();
        if (gameAvg != null) {
            gameAvg.setVisibility(isTrainingMode ? View.VISIBLE : View.GONE);
            if (isTrainingMode) paintTrainingStats();
        }
        paintHistory();
    }

    private String displayName() {
        String name = competitiveMode.userName();
        return name == null || name.trim().isEmpty() ? getString(R.string.user_fallback) : name.trim();
    }

    /** Google photo clipped to a circle inside the gold ring; until it loads
     *  (or when there is none) a gold disc shows the initial. */
    private void paintAvatar(ImageView pic, TextView fallback, String name, String url) {
        if (fallback != null) {
            String initial = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
            fallback.setText(initial);
            fallback.setVisibility(View.VISIBLE);
        }
        if (pic == null) return;
        pic.setVisibility(View.GONE);
        if (url == null || url.isEmpty()) return;
        RemoteApi.fetchAvatar(url, bmp -> {
            if (bmp == null || isFinishing() || isDestroyed()) return;
            if (!url.equals(competitiveMode.userPicture())) return;
            RoundedBitmapDrawable round = RoundedBitmapDrawableFactory.create(getResources(), bmp);
            round.setCircular(true);
            pic.setImageDrawable(round);
            pic.setVisibility(View.VISIBLE);
            if (fallback != null) fallback.setVisibility(View.GONE);
        });
    }

    private void bindFeedback() {
        View fab = findViewById(R.id.feedback_fab);
        if (fab != null) fab.setOnClickListener(v -> showFeedbackDialog());
        View aboutFeedback = findViewById(R.id.about_feedback);
        if (aboutFeedback != null) aboutFeedback.setOnClickListener(v -> showFeedbackDialog());
    }

    private void showFeedbackDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_feedback, null);
        EditText msg = view.findViewById(R.id.feedback_msg);
        EditText email = view.findViewById(R.id.feedback_email);
        TextView status = view.findViewById(R.id.feedback_status);
        TextView send = view.findViewById(R.id.feedback_send);
        TextView close = view.findViewById(R.id.feedback_close);
        Dialog dialog = new Dialog(this);
        dialog.setContentView(view);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.color.felt_card);
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        if (close != null) close.setOnClickListener(v -> dialog.dismiss());
        if (send != null) send.setOnClickListener(v -> {
            String text = msg == null ? "" : msg.getText().toString().trim();
            if (text.length() < 4) {
                if (status != null) {
                    status.setVisibility(View.VISIBLE);
                    status.setTextColor(getColor(R.color.no));
                    status.setText(R.string.feedback_need);
                }
                return;
            }
            send.setEnabled(false);
            RemoteApi.sendFeedback(text, email == null ? "" : email.getText().toString().trim(), Lang.get(this), new RemoteApi.FeedbackCb() {
                @Override
                public void ok() {
                    Toast.makeText(MainActivity.this, R.string.feedback_ok, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }

                @Override
                public void error(String message) {
                    send.setEnabled(true);
                    if (status != null) {
                        status.setVisibility(View.VISIBLE);
                        status.setTextColor(getColor(R.color.no));
                        status.setText(R.string.feedback_err);
                    }
                }
            });
        });
        dialog.show();
        if (msg != null) msg.requestFocus();
    }

    /** Options → "Technical log": the install's identity (version, installer,
     *  signing certificate) and the last sign-in steps and failed calls, to
     *  read, copy or share. Nothing leaves the phone without one of those taps. */
    private void showDiagDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_diag, null);
        TextView body = view.findViewById(R.id.diag_body);
        ScrollView scroll = view.findViewById(R.id.diag_scroll);
        Dialog dialog = new Dialog(this);
        dialog.setContentView(view);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.color.felt_card);
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.94f);
            dialog.getWindow().setLayout(width, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        if (scroll != null) {
            scroll.getLayoutParams().height = Math.round(getResources().getDisplayMetrics().heightPixels * 0.55f);
        }
        Runnable paint = () -> {
            String report = DiagLog.report(this);
            if (body != null) body.setText(DiagLog.empty() ? report + getString(R.string.diag_empty) : report);
            if (scroll != null) scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        };
        paint.run();
        View close = view.findViewById(R.id.diag_close);
        if (close != null) close.setOnClickListener(v -> dialog.dismiss());
        View copy = view.findViewById(R.id.diag_copy);
        if (copy != null) copy.setOnClickListener(v -> {
            android.content.ClipboardManager clip = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clip == null) return;
            clip.setPrimaryClip(android.content.ClipData.newPlainText(getString(R.string.diag_title), DiagLog.report(this)));
            // Android 13+ confirms clipboard writes itself.
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.diag_copied, Toast.LENGTH_SHORT).show();
        });
        View send = view.findViewById(R.id.diag_share);
        if (send != null) send.setOnClickListener(v -> share(DiagLog.report(this)));
        View clear = view.findViewById(R.id.diag_clear);
        if (clear != null) clear.setOnClickListener(v -> {
            DiagLog.clear();
            paint.run();
        });
        dialog.show();
    }

    private void bindOptions() {
        alphaToggle = findViewById(R.id.alpha_toggle);
        if (alphaToggle != null) {
            syncingAlphaToggle = true;
            alphaToggle.setChecked(rackAlpha);
            syncingAlphaToggle = false;
            alphaToggle.setOnCheckedChangeListener((CompoundButton button, boolean checked) -> {
                if (syncingAlphaToggle) return;
                setRackAlpha(checked);
            });
        }
        paintModes();
    }

    private void bindStudy() {
        gameStudyBody = findViewById(R.id.game_study_body);
        View gameStudyShare = findViewById(R.id.game_study_share);
        if (gameStudyShare != null) gameStudyShare.setOnClickListener(v -> shareDailyStudy());
        // Petits Mots → "Mode défi": Combinaisons restricted to 2–3 letter words.
        View studyChallenge = findViewById(R.id.study_challenge);
        if (studyChallenge != null) studyChallenge.setOnClickListener(v -> {
            trainingPreset = "small";
            getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                    .edit().putString("training-preset", trainingPreset).apply();
            paintTrainingSelectors();
            pickGame("training");
        });
        if (studyFav != null) studyFav.setOnClickListener(v -> {
            if (studyDefShown.isEmpty() || lex == null) return;
            FavStore.toggle(this, studyDefShown, lex.tableScore(studyDefShown));
            paintFavStar(studyFav, studyDefShown);
        });
        for (int id : new int[]{R.id.game_study_twos_words, R.id.game_study_threes_words}) {
            android.view.ViewGroup words = findViewById(id);
            if (words != null) words.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                if (right - left != oldRight - oldLeft) sizeStudyTiles(words);
            });
        }
    }

    private void sizeStudyTiles(android.view.ViewGroup row) {
        int width = row.getWidth() - row.getPaddingLeft() - row.getPaddingRight();
        if (width <= 0) return;
        int gap = dp(6);
        int columns = Math.max(3, Math.min(6, (width + gap) / (dp(52) + gap)));
        int cell = Math.min(dp(76), (width - gap * (columns - 1)) / columns);
        for (int i = 0; i < row.getChildCount(); i++) {
            View tile = row.getChildAt(i);
            android.view.ViewGroup.LayoutParams params = tile.getLayoutParams();
            if (params == null || params.width != cell || params.height != dp(56)) {
                tile.setLayoutParams(new android.view.ViewGroup.LayoutParams(cell, dp(56)));
            }
        }
    }

    private void paintStudySelection() {
        for (int id : new int[]{R.id.game_study_twos_words, R.id.game_study_threes_words}) {
            android.view.ViewGroup row = findViewById(id);
            if (row == null) continue;
            for (int i = 0; i < row.getChildCount(); i++) {
                View tile = row.getChildAt(i);
                if (tile instanceof TextView) Tiles.setStudySelected((TextView) tile,
                        !studyDefWord.isEmpty() && studyDefWord.equals(tile.getTag()));
            }
        }
    }

    private void hideKeyboard() {
        View view = getCurrentFocus();
        if (view != null) {
            android.view.inputmethod.InputMethodManager keyboard = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(view.getWindowToken(), 0);
            view.clearFocus();
        }
        WindowInsetsControllerCompat insets = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insets.hide(WindowInsetsCompat.Type.ime());
    }

    private void bindDefinitionPreview(int bodyId, int moreId, int lines) {
        TextView body = findViewById(bodyId);
        TextView more = findViewById(moreId);
        if (body == null || more == null) return;
        new DefinitionPreview(body, more, lines);
    }

    private final class DefinitionPreview implements TextWatcher {
        private final TextView body;
        private final TextView more;
        private final int lines;
        private boolean expanded;
        DefinitionPreview(TextView body, TextView more, int lines) {
            this.body = body;
            this.more = more;
            this.lines = lines;
            body.addTextChangedListener(this);
            body.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
                if (r - l != oldR - oldL) body.post(this::paint);
            });
            more.setOnClickListener(v -> { expanded = !expanded; paint(); });
            body.post(this::paint);
        }
        private void paint() {
            if (isDestroyed()) return;
            body.setMaxLines(expanded ? Integer.MAX_VALUE : lines);
            body.setEllipsize(expanded ? null : android.text.TextUtils.TruncateAt.END);
            int width = body.getWidth() - body.getCompoundPaddingLeft() - body.getCompoundPaddingRight();
            if (width <= 0) return;
            CharSequence text = body.getText();
            android.text.StaticLayout full = android.text.StaticLayout.Builder.obtain(text, 0, text.length(), body.getPaint(), width)
                    .setLineSpacing(body.getLineSpacingExtra(), body.getLineSpacingMultiplier())
                    .setIncludePad(body.getIncludeFontPadding()).build();
            if (!expanded && full.getLineCount() > lines) {
                // Never end a preview on the next sense's "WORD · nom" header
                // or the blank line before it: that header belongs to hidden text.
                int shown = lines;
                while (shown > 1) {
                    String line = text.subSequence(full.getLineStart(shown - 1), full.getLineEnd(shown - 1)).toString().trim();
                    if (!line.isEmpty() && !SENSE_HEADER.matcher(line).matches()) break;
                    shown--;
                }
                body.setMaxLines(shown);
            }
            more.setVisibility(full.getLineCount() > lines ? View.VISIBLE : View.GONE);
            more.setText(expanded ? R.string.definition_less : R.string.definition_more);
            more.setSelected(expanded);
        }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable value) {
            expanded = false;
            body.post(this::paint);
        }
    }

    private String studyDate() {
        Calendar cal = Calendar.getInstance();
        int d = cal.get(Calendar.DAY_OF_MONTH);
        int m = cal.get(Calendar.MONTH) + 1;
        int y = cal.get(Calendar.YEAR);
        return String.format(java.util.Locale.US, "%02d/%02d/%d", d, m, y);
    }

    private void paintStudy() {
        if (gameStudyBody == null && findViewById(R.id.game_study_twos_words) == null) return;
        if (lex == null) {
            if (gameStudyBody != null) gameStudyBody.setText(R.string.loading);
            return;
        }
        Calendar cal = Calendar.getInstance();
        List<String> twos = Lexicon.dailyStudySlice(
                lex.wordsOfLength(2),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                10);
        List<String> threes = Lexicon.dailyStudySlice(
                lex.wordsOfLength(3),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                12);
        String pack = getString(
                R.string.study_pack,
                getString(R.string.study_today, studyDate()),
                Lexicon.joinWords(twos),
                Lexicon.joinWords(threes));
        if (gameStudyBody != null) gameStudyBody.setText(pack);
        TextView when = findViewById(R.id.game_study_when);
        if (when != null) when.setText(getString(R.string.study_today, studyDate()));
        TextView twosLabel = findViewById(R.id.game_study_twos_label);
        TextView threesLabel = findViewById(R.id.game_study_threes_label);
        if (twosLabel != null) twosLabel.setText(getString(R.string.study_section, getString(R.string.study_twos), twos.size()));
        if (threesLabel != null) threesLabel.setText(getString(R.string.study_section, getString(R.string.study_threes), threes.size()));
        if (studyDefPanel != null) studyDefPanel.setVisibility(View.GONE);
        studyDefWord = "";
        studyDefShown = "";
        studyDefSeq++;
        fillStudyWords(findViewById(R.id.game_study_twos_words), twos);
        fillStudyWords(findViewById(R.id.game_study_threes_words), threes);
    }

    private void fillStudyWords(android.view.ViewGroup row, List<String> words) {
        if (row == null) return;
        row.removeAllViews();
        for (String word : words) {
            TextView tile = Tiles.studyTile(this, word);
            tile.setOnClickListener(v -> showStudyDefinition(word));
            row.addView(tile);
        }
        sizeStudyTiles(row);
        paintStudySelection();
    }

    private void showStudyDefinition(String word) {
        if (studyDefPanel == null) return;
        if (word.equals(studyDefWord) && studyDefPanel.getVisibility() == View.VISIBLE) {
            studyDefPanel.setVisibility(View.GONE);
            studyDefWord = "";
            studyDefShown = "";
            paintStudySelection();
            return;
        }
        studyDefWord = word;
        paintStudySelection();
        studyDefPanel.setVisibility(View.VISIBLE);
        navigateStudyDef(word, word);
        // The panel lives at the bottom of the card — bring it into view so a
        // tap on a word visibly answers below.
        View sv = findViewById(R.id.study_scroll);
        if (sv instanceof ScrollView) {
            sv.post(() -> ((ScrollView) sv).requestChildFocus(studyDefPanel, studyDefPanel));
        }
    }

    // Same presentation and in-place navigation as the game result panel:
    // word · pos header, tappable root/gloss words, back chip to the word
    // that opened the panel.
    private void navigateStudyDef(String root, String home) {
        final int seq = ++studyDefSeq;
        studyDefShown = Lexicon.normalize(root);
        if (studyDefHead != null) studyDefHead.setText(defHeader(root, ""));
        paintFavStar(studyFav, studyDefShown);
        if (studyDefBody != null) {
            studyDefBody.setText(R.string.def_pending);
            studyDefBody.setMovementMethod(null);
        }
        if (studyDefLemma != null) studyDefLemma.setVisibility(View.GONE);
        RemoteApi.define(root, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != studyDefSeq || studyDefWord.isEmpty()) return;
                if (studyDefHead != null) studyDefHead.setText(defHeader(root, pos));
                paintStudyDefBody(text, lemma, root, home);
            }

            @Override
            public void empty(String message) {
                if (seq != studyDefSeq || studyDefWord.isEmpty()) return;
                if (studyDefHead != null) studyDefHead.setText(defHeader(root, ""));
                if (studyDefBody != null) studyDefBody.setText(defMessage(message));
                if (studyDefLemma != null && home != null
                        && !Lexicon.normalize(root).equals(Lexicon.normalize(home))) {
                    setDefinitionLink(studyDefLemma, "‹ " + home, v -> navigateStudyDef(home, home));
                }
            }
        }, Lang.get(this));
    }

    private void paintStudyDefBody(String text, String apiLemma, String current, String home) {
        if (studyDefBody == null) return;
        String extracted = Defs.extractFormOf(text);
        if (extracted.isEmpty() && apiLemma != null && !apiLemma.isEmpty()) {
            String folded = Lexicon.normalize(apiLemma);
            if (!folded.isEmpty() && current != null && !folded.equals(Lexicon.normalize(current))) extracted = apiLemma;
        }
        final String form = extracted;
        boolean away = home != null && current != null
                && !Lexicon.normalize(current).equals(Lexicon.normalize(home));
        if (form.isEmpty()) {
            paintLinkedDef(studyDefBody, text, w -> navigateStudyDef(w, home));
        } else {
            SpannableString span = new SpannableString(text);
            styleSenseHeaders(span);
            String hay = text.toLowerCase(java.util.Locale.FRENCH);
            int at = wholeWordIndex(hay, form.toLowerCase(java.util.Locale.FRENCH));
            if (at >= 0) {
                span.setSpan(
                        new DefTextView.Link(() -> navigateStudyDef(form, home), true),
                        at,
                        at + form.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            studyDefBody.setText(span);
            studyDefBody.setMovementMethod(LinkMovementMethod.getInstance());
            studyDefBody.setHighlightColor(getColor(R.color.gold_soft));
        }
        if (studyDefLemma == null) return;
        if (away) {
            setDefinitionLink(studyDefLemma, "‹ " + home, v -> navigateStudyDef(home, home));
        } else if (!form.isEmpty() && wholeWordIndex(text.toLowerCase(Locale.ROOT), form.toLowerCase(Locale.ROOT)) < 0) {
            setDefinitionLink(studyDefLemma, form, v -> navigateStudyDef(form, home));
        } else {
            studyDefLemma.setVisibility(View.GONE);
        }
    }

    private void shareDailyStudy() {
        if (lex == null) return;
        Calendar cal = Calendar.getInstance();
        List<String> twos = Lexicon.dailyStudySlice(
                lex.wordsOfLength(2),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                10);
        List<String> threes = Lexicon.dailyStudySlice(
                lex.wordsOfLength(3),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                12);
        share(getString(
                R.string.share_study_daily,
                studyDate()) + "\n\n" + getString(
                R.string.study_pack,
                "",
                Lexicon.joinWords(twos),
                Lexicon.joinWords(threes)).trim() + "\n");
    }

    private void shareTodayTwos() {
        if (lex == null) return;
        Calendar cal = Calendar.getInstance();
        List<String> twos = Lexicon.dailyStudySlice(
                lex.wordsOfLength(2),
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                10);
        share(getString(R.string.share_study_list, 2, twos.size(), Lexicon.joinWords(twos)));
    }

    private void shareTwoLetterList() {
        if (lex == null) return;
        List<String> twos = lex.wordsOfLength(2);
        share(getString(R.string.share_study_list, 2, twos.size(), Lexicon.joinWords(twos)));
    }

    private void addJoker() {
        if (checkQ == null) return;
        String rack = Lexicon.normalizeRack(checkQ.getText().toString());
        int blanks = 0;
        for (int i = 0; i < rack.length(); i++) if (rack.charAt(i) == '?') blanks++;
        if (blanks >= 2 || rack.length() >= 16) return;
        checkQ.append("?");
        checkQ.setSelection(checkQ.getText().length());
    }

    /** Characters the checker's field holds. */
    private int queryRoom = 40;

    private void typeInQuery(String text) {
        int from = Math.max(0, Math.min(checkQ.getSelectionStart(), checkQ.getSelectionEnd()));
        int to = Math.max(from, Math.max(checkQ.getSelectionStart(), checkQ.getSelectionEnd()));
        // No room left: half a tile would be another word.
        if (checkQ.length() - (to - from) + text.length() > queryRoom) return;
        // Entering the field selects the word: the key goes where the cursor was.
        checkQ.requestFocus();
        checkQ.getText().replace(from, to, text);
        checkQ.setSelection(Math.min(from + text.length(), checkQ.length()));
    }

    private void bindTools() {
        checkTools = new TextView[]{
                findViewById(R.id.check_mode_word), findViewById(R.id.check_mode_letters), findViewById(R.id.check_mode_lists)};
        checkTools[0].setOnClickListener(v -> setFindMode("exact"));
        checkTools[1].setOnClickListener(v -> setFindMode("rack"));
        checkTools[2].setOnClickListener(v -> setFindMode(listMode));
        LinearLayout row = findViewById(R.id.check_kinds);
        int[] labels = {R.string.find_start, R.string.find_end, R.string.find_has};
        checkKinds = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView kind = new TextView(this);
            kind.setText(labels[i]);
            kind.setGravity(Gravity.CENTER);
            kind.setTextSize(13);
            kind.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            kind.setMinHeight(dp(48));
            kind.setPadding(dp(8), dp(4), dp(8), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT, 1);
            if (i > 0) lp.setMarginStart(dp(6));
            kind.setLayoutParams(lp);
            String mode = LIST_KINDS[i];
            kind.setOnClickListener(v -> {
                setFindMode(mode);
                // Without letters there is nothing to search yet: ask for them.
                if (checkQ.length() > 0) return;
                checkQ.requestFocus();
                WindowCompat.getInsetsController(getWindow(), checkQ).show(WindowInsetsCompat.Type.ime());
            });
            checkKinds[i] = kind;
            row.addView(kind);
        }
    }

    private void setFindMode(String mode) {
        if (mode.equals(findMode)) return;
        findMode = mode;
        leaveTrail();
        paintModes();
        doCheck(false);
    }

    private void paintModes() {
        boolean rack = "rack".equals(findMode);
        boolean exact = "exact".equals(findMode);
        if (!rack && !exact) listMode = findMode;
        int tool = exact ? 0 : rack ? 1 : 2;
        for (int i = 0; i < checkTools.length; i++) {
            checkTools[i].setSelected(i == tool);
            checkTools[i].setBackgroundResource(i == tool ? R.drawable.bg_mode_on : R.drawable.bg_row_tap);
            checkTools[i].setTextColor(getColor(i == tool ? R.color.gold : R.color.muted));
        }
        findViewById(R.id.check_kinds).setVisibility(tool == 2 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < checkKinds.length; i++) {
            boolean on = LIST_KINDS[i].equals(findMode);
            checkKinds[i].setSelected(on);
            checkKinds[i].setBackgroundResource(on ? R.drawable.bg_mode_on : R.drawable.bg_pill_quiet);
            checkKinds[i].setTextColor(getColor(on ? R.color.gold : R.color.muted));
        }
        boolean gem = Lang.isCa(this);
        checkGem.setVisibility(gem ? View.VISIBLE : View.GONE);
        // On a rack a blank, in a word a letter to find.
        checkJoker.setVisibility(rack || exact ? View.VISIBLE : View.GONE);
        checkJoker.setContentDescription(getString(rack ? R.string.add_blank : R.string.unknown_letter));
        queryRoom = !rack ? 40 : Lang.isEs(this) || gem ? 26 : 16;
        checkQ.setFilters(new android.text.InputFilter[]{
                // Written as the words are shown, whatever the keyboard sends.
                new android.text.InputFilter.AllCaps(),
                // Multi-character tiles need room: eight L·L tiles are 24 characters. A word is
                // never cut: past the 15 squares of the board it is refused, and the card says why.
                new android.text.InputFilter.LengthFilter(queryRoom)
        });
        checkQ.setSelectAllOnFocus(exact);
        checkQ.setPaddingRelative(checkQ.getPaddingStart(), checkQ.getPaddingTop(),
                dp(52 + (rack || exact ? 50 : 0) + (gem ? 56 : 0)), checkQ.getPaddingBottom());
        checkQ.setHint(getString(rack ? R.string.rack_hint_short : exact ? R.string.word_hint : R.string.find_hint));
        if (checkRackHelp != null && !rack) checkRackHelp.setVisibility(View.GONE);
        paintLens();
        paintRackPreview();
    }

    private String board() {
        return "rack".equals(findMode) ? boardLetters(checkBoard.getText().toString()) : "";
    }

    /** The lengths these letters can reach, on as many rows as it takes; up to seven, the next ones wait greyed. */
    private void paintLens() {
        boolean on = "rack".equals(findMode);
        checkLens.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) return;
        int rack = Lexicon.normalizeRack(checkQ.getText().toString()).length();
        int run = board().length();
        int[] reach = BoardPlay.lengths(rack, run);
        int longest = run > 0 ? BoardPlay.lengths(BoardPlay.RACK_SIZE, run)[1] : Math.max(7, reach[1]);
        int count = longest - reach[0] + 2;
        // Chips are kept while the letters are typed: only their number changes.
        while (checkLens.getChildCount() > count) checkLens.removeViewAt(checkLens.getChildCount() - 1);
        while (checkLens.getChildCount() < count) checkLens.addView(lengthChip());
        for (int i = 0; i < count; i++) {
            TextView chip = (TextView) checkLens.getChildAt(i);
            int length = i == 0 ? 0 : reach[0] + i - 1;
            boolean chosen = rackLen == length;
            chip.setTag(length);
            chip.setText(length == 0 ? getString(R.string.len_all) : String.valueOf(length));
            chip.setContentDescription(length == 0 ? null : getString(R.string.letters_tiles, length));
            chip.setSelected(chosen);
            chip.setTextColor(getColor(chosen ? R.color.tile_ink : R.color.gold));
            chip.setBackgroundResource(chosen ? R.drawable.bg_gold_btn : R.drawable.bg_pill);
            chip.setPadding(length == 0 ? dp(12) : 0, 0, length == 0 ? dp(12) : 0, 0);
            chip.setEnabled(rack == 0 || length <= reach[1]);
            chip.setAlpha(chip.isEnabled() ? 1f : 0.4f);
        }
        checkLens.shape(dp(5), dp(26), dp(56), true, width -> dp(48));
    }

    private TextView lengthChip() {
        TextView chip = new TextView(this);
        chip.setGravity(Gravity.CENTER);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setTextSize(13);
        chip.setMaxLines(1);
        chip.setFocusable(true);
        chip.setOnClickListener(v -> {
            rackLen = (Integer) v.getTag();
            unfolded = new java.util.HashMap<>();
            paintLens();
            doCheck(false);
        });
        return chip;
    }

    private void paintRackPreview() {
        boolean on = "rack".equals(findMode);
        String rack = on && checkQ != null ? Lexicon.normalizeRack(checkQ.getText().toString()) : "";
        if (checkRackScroll != null) checkRackScroll.setVisibility(on && !rack.isEmpty() ? View.VISIBLE : View.GONE);
        int blanks = 0;
        for (int i = 0; i < rack.length(); i++) if (rack.charAt(i) == '?') blanks++;
        boolean canAdd = on && blanks < 2 && rack.length() < 16;
        if (checkRackCap != null) {
            checkRackCap.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) {
                String suffix = blanks == 0 ? "" : " · " + (blanks == 1
                        ? getString(R.string.jokers_bit_one) : getString(R.string.jokers_bit_n, blanks));
                checkRackCap.setText(rack.isEmpty() ? getString(R.string.rack_type_hint)
                        : getString(R.string.rack_cap, rack.length(), Lang.plural(this, rack.length()), suffix));
            }
        }
        // A word can miss as many letters as one likes.
        setPillEnabled(checkJoker, canAdd || "exact".equals(findMode));
        checkBoardRow.setVisibility(on && (!rack.isEmpty() || checkBoard.length() > 0) ? View.VISIBLE : View.GONE);
        checkBoardClear.setVisibility(checkBoard.length() > 0 ? View.VISIBLE : View.GONE);
        if (!on || checkRackRow == null) return;
        Tiles.fill(checkRackRow, rack, null, v -> {
            int i = (Integer) v.getTag();
            if (i < 0 || i >= rack.length() || checkQ == null) return;
            String next = Lexicon.displayRackOf(rack.substring(0, i) + rack.substring(i + 1));
            checkQ.setText(next);
            checkQ.setSelection(checkQ.length());
        });
    }

    /** "rack", "pattern", "short" or a kind of list: looks the words up, then draws them by length. */
    private void findWords(String mode, String query) {
        boolean rack = "rack".equals(mode);
        boolean pattern = "pattern".equals(mode);
        CheckStep back = returning;
        returning = null;
        wordScore.end();
        checkCard.setVisibility(View.GONE);
        String run = rack ? board() : "";
        int[] reach = BoardPlay.lengths(query.length(), run.length());
        if (rack) {
            // A length the letters cannot give any more is let go.
            if (!query.isEmpty() && rackLen != 0 && (rackLen < reach[0] || rackLen > reach[1])) rackLen = 0;
            paintRackPreview();
            paintLens();
        }
        int blanks = 0;
        for (int i = 0; i < query.length(); i++) if (query.charAt(i) == '?') blanks++;
        boolean few = rack && query.length() < (run.isEmpty() ? 2 : 1);
        checkRackHelp.setVisibility(few && run.isEmpty() ? View.VISIBLE : View.GONE);
        if (few) {
            hideMatches();
            if (!run.isEmpty()) paintSum(getString(R.string.rack_need));
            return;
        }
        if (pattern && (query.length() < 2 || blanks == query.length())) {
            hideMatches();
            paintSum(getString(R.string.pattern_hint));
            return;
        }
        int min = rackLen == 0 ? reach[0] : rackLen;
        int max = rackLen == 0 ? reach[1] : rackLen;
        boolean letters = pattern && blanks <= 2;
        int request = checkSeq;
        Lexicon list = lex;
        String bonus = getString(R.string.bonus_incl);
        matchesStale = checkMatches.getVisibility() == View.VISIBLE;
        // Greyed only when the answer takes its time, so typing does not flicker.
        checkHandler.postDelayed(() -> { if (matchesStale) checkMatches.setAlpha(0.45f); }, 200);
        checkHandler.postDelayed(() -> matchJob = dictionaryIo.submit(() -> {
            List<WordGroups.Block> blocks = new ArrayList<>();
            int found = 0;
            if (rack) {
                Lexicon.Matches matches = run.isEmpty() ? list.rackMatches(query, min, max, WordGroups.KEPT)
                        : list.boardMatches(query, run, min, max, WordGroups.KEPT);
                found = matches.total;
                // The longest first: those are the ones worth playing.
                for (int len = 15; len >= 2; len--) {
                    List<Lexicon.Play> plays = matches.groups.get(len);
                    if (!plays.isEmpty()) blocks.add(new WordGroups.Block(len, matches.counts[len], plays.size(),
                            plays.get(0).pts() > plays.get(0).score ? " · " + bonus : "", i -> openable(Tiles.boardChip(this, plays.get(i), run.length()))));
                }
            } else {
                for (Lexicon.Group group : list.list(mode, query, WordGroups.KEPT)) {
                    found += group.total;
                    blocks.add(new WordGroups.Block(group.length, group.total, group.words.size(), "", i -> {
                        String word = group.words.get(i);
                        return list.unplayable(word) ? unplayableChip(word) : openable(Tiles.resultChip(this, word, list.tableScore(word), null));
                    }));
                }
            }
            int total = found;
            runOnUiThread(() -> {
                if (request != checkSeq || isDestroyed() || isFinishing() || lex != list) return;
                paintSum(run.isEmpty() ? wordsFound(mode, query, total) : wordsAround(Lexicon.display(run), total));
                freshMatches();
                WordGroups.show(checkMatches, blocks, unfolded, rack ? 160 : 80);
                if (letters) checkMatches.addView(lettersButton(query));
                checkMatches.setVisibility(View.VISIBLE);
                comeBack(back, checkMatches);
            });
        }), 75);
    }

    private String wordsFound(String mode, String query, int total) {
        if ("short".equals(mode)) return getString(R.string.short_words);
        if ("rack".equals(mode)) return total == 0 ? getString(R.string.no_rack_words)
                : getString(R.string.playable_count, total, Lang.plural(this, total));
        if (total == 0) return "pattern".equals(mode) ? getString(R.string.pattern_none)
                : getString(R.string.find_none, Lexicon.display(query));
        return getString(R.string.word_count_label,
                java.text.NumberFormat.getIntegerInstance(new Locale(Lang.get(this))).format(total), Lang.plural(this, total));
    }

    private String wordsAround(String run, int total) {
        return total == 0 ? getString(R.string.rack_board_none, run)
                : total == 1 ? getString(R.string.rack_board_one, run) : getString(R.string.rack_board_n, total, run);
    }

    private TextView openable(TextView chip) {
        chip.setOnClickListener(v -> { if (!matchesStale) openFrom((String) chip.getTag()); });
        return chip;
    }

    /** In the list, but the tiles cannot write it: no points, and the reason is read aloud. */
    private TextView unplayableChip(String word) {
        TextView chip = CheckViews.chip(this, word, -1);
        chip.setTextColor(getColor(R.color.muted));
        chip.setContentDescription(Lexicon.display(word) + ", " + getString(R.string.listed_unplayable, Dict.label(this)));
        chip.setTag(word);
        return openable(chip);
    }

    private void freshMatches() {
        matchesStale = false;
        checkMatches.setAlpha(1f);
    }

    private void paintSum(String message) {
        checkSum.setVisibility(View.VISIBLE);
        // The same sentence twice is not news.
        if (!message.contentEquals(checkSum.getText())) checkSum.setText(message);
    }

    private void hideMatches() {
        checkSum.setVisibility(View.GONE);
        checkSum.setText("");
        checkMatches.setVisibility(View.GONE);
        checkMatches.removeAllViews();
        freshMatches();
    }

    private View lettersButton(String word) {
        return CheckViews.button(this, getString(R.string.letters_cta), v -> {
            pushStep(word);
            findMode = "rack";
            rackLen = 0;
            showQuery(Lexicon.displayRackOf(word), false);
        });
    }

    /** After a verdict: hooks and anagrams of an accepted word, or the real words close to a refused one. */
    private void findRelated(String word, boolean ok, CheckStep back) {
        checkRelated.setVisibility(View.GONE);
        int request = checkSeq;
        Lexicon list = lex;
        checkHandler.postDelayed(() -> matchJob = dictionaryIo.submit(() -> {
            java.util.function.Predicate<String> playable = w -> list.has(w) && !list.unplayable(w);
            String order = list.blankLetters();
            List<Character> front = ok ? RelatedWords.hooks(word, true, playable, order) : new ArrayList<>();
            List<Character> behind = ok ? RelatedWords.hooks(word, false, playable, order) : new ArrayList<>();
            List<String> others = ok
                    ? RelatedWords.anagrams(word, list.wordsOfLength(word.length()), RelatedWords.ANAGRAM_LIMIT)
                    : word.length() > 15 ? new ArrayList<>() : RelatedWords.near(word, playable, order, RelatedWords.NEAR_LIMIT);
            runOnUiThread(() -> {
                if (request != checkSeq || isDestroyed() || isFinishing() || lex != list) return;
                paintRelated(word, ok, front, behind, others);
                comeBack(back, checkRelated);
            });
        }), 75);
    }

    private void paintRelated(String word, boolean ok, List<Character> front, List<Character> behind, List<String> others) {
        checkRelated.removeAllViews();
        checkRelated.setVisibility(View.VISIBLE);
        int count = front.size() + behind.size() + others.size();
        if (count == 0) {
            checkRelated.addView(CheckViews.note(this, getString(ok ? R.string.related_none : R.string.near_none)));
        } else {
            LinearLayout inset = new LinearLayout(this);
            inset.setOrientation(LinearLayout.VERTICAL);
            inset.setBackgroundResource(R.drawable.bg_inset);
            inset.setPadding(dp(10), 0, dp(10), 0);
            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(0, 0, 0, dp(12));
            body.setVisibility(relatedOpen ? View.VISIBLE : View.GONE);
            inset.addView(CheckViews.heading(this, getString(ok ? R.string.related_title : R.string.near_title), count, () -> relatedOpen, () -> {
                relatedOpen = !relatedOpen;
                body.setVisibility(relatedOpen ? View.VISIBLE : View.GONE);
            }));
            FlowLayout before = new FlowLayout(this);
            for (char tile : front) before.addView(relatedChip(tile + word, 0));
            FlowLayout after = new FlowLayout(this);
            for (char tile : behind) after.addView(relatedChip(word + tile, word.length()));
            FlowLayout rest = new FlowLayout(this);
            for (String other : others) rest.addView(relatedChip(other, -1));
            addRelated(body, R.string.hooks_front, before);
            addRelated(body, R.string.hooks_back, after);
            addRelated(body, ok ? R.string.anagrams_title : 0, rest);
            inset.addView(body);
            checkRelated.addView(inset);
        }
        checkRelated.addView(lettersButton(word));
    }

    private void addRelated(LinearLayout body, int title, FlowLayout words) {
        if (words.getChildCount() == 0) return;
        if (title != 0) body.addView(CheckViews.groupTitle(this, title));
        body.addView(words);
    }

    private View relatedChip(String word, int gold) {
        TextView chip = CheckViews.chip(this, word, gold);
        chip.setTag(word);
        chip.setOnClickListener(v -> openFrom(word));
        return chip;
    }

    // --- Ways back: a word opened from a list, a rack, a definition or a game.

    private void leaveTrail() {
        trail.clear();
        returning = null;
        unfolded = new java.util.HashMap<>();
    }

    private void pushStep(String opened) {
        // Whatever was waiting to be shown again is left for the word just opened.
        returning = null;
        trail.push(stepNow(opened));
        while (trail.size() > 20) trail.removeLast();
        unfolded = new java.util.HashMap<>();
    }

    private CheckStep stepNow(String opened) {
        CheckStep step = new CheckStep();
        step.mode = findMode;
        step.query = checkQ.getText().toString();
        step.board = "rack".equals(findMode) ? checkBoard.getText().toString() : "";
        step.daily = step.query.trim().isEmpty() && "exact".equals(findMode) && !checkWordShown.isEmpty() ? checkWordShown : null;
        step.dailyRandom = dailyRandom;
        step.opened = opened;
        step.rackLen = rackLen;
        step.scroll = paneCheck.getScrollY();
        step.game = tab == 1;
        step.related = relatedOpen;
        step.unfolded = unfolded;
        return step;
    }

    /** Opens a word from a chip or a definition; "back" leads where it was tapped. */
    private void openFrom(String word) {
        if (word.length() < 2) return;
        pushStep(word);
        findMode = "exact";
        showQuery(Lexicon.display(word), true);
    }

    /** Opens a word from outside the checker: a link, the history, the favourites. */
    private void openExact(String word) {
        openTyped(Lexicon.display(word));
    }

    private void openTyped(String text) {
        leaveTrail();
        findMode = "exact";
        showQuery(text, true);
    }

    private void showQuery(String query, boolean submitted) {
        showQuery(query, "", submitted);
    }

    private void showQuery(String query, String board, boolean submitted) {
        hideKeyboard();
        paintModes();
        settingQuery = true;
        checkQ.setText(query);
        checkQ.setSelection(checkQ.length());
        checkBoard.setText(board);
        settingQuery = false;
        if (tab != 0) showTab(0);
        doCheck(submitted);
        scrollCheck(0);
    }

    private boolean popTrail() {
        CheckStep step = trail.poll();
        if (step == null) return false;
        findMode = step.mode;
        rackLen = step.rackLen;
        unfolded = step.unfolded;
        returning = step;
        showQuery(step.query, step.board, true);
        if (step.game) showTab(1);
        return true;
    }

    /** The list is drawn again: same place, and a screen reader back on the word it left. */
    @android.annotation.SuppressLint("AccessibilityFocus") // The chip it was on has been replaced.
    private void comeBack(CheckStep step, View box) {
        if (step == null) return;
        int request = checkSeq;
        // Just before it is drawn, the list has its full height: the page does not jump.
        paneCheck.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                paneCheck.getViewTreeObserver().removeOnPreDrawListener(this);
                if (request != checkSeq) return true;
                scrollCheck(step.scroll);
                View chip = step.opened == null ? null : box.findViewWithTag(step.opened);
                if (chip != null) chip.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null);
                return true;
            }
        });
        paneCheck.invalidate();
    }

    private void scrollCheck(int y) {
        paneCheck.scrollTo(0, y);
    }

    private void paintCheckBack() {
        CheckStep step = trail.peek();
        checkBack.setVisibility(step == null ? View.GONE : View.VISIBLE);
        if (step == null) return;
        boolean lists = !"exact".equals(step.mode) && !"rack".equals(step.mode);
        String from = step.query.trim() + (step.board.isEmpty() ? "" : " + " + step.board);
        checkBack.setText(step.game ? getString(R.string.game_back) : lists ? getString(R.string.lists_back)
                : from.isEmpty() ? getString(R.string.menu_back) : getString(R.string.rack_back, from));
    }

    /** A word tapped in the definition of the checker or of Combinaisons. */
    private void openTapped(String tapped, TextView def, TextView see, String text, String apiLemma, String current) {
        // A pronominal verb too: "s’abstenir" is checked as "abstenir".
        String word = ELIDED.matcher(tapped).replaceAll("");
        if (!compound(word)) {
            openFrom(Lexicon.normalize(word));
            return;
        }
        boolean training = def == trainingDefBody;
        TextView pos = training ? trainingDefPos : checkPos;
        TextView page = training ? trainingDefWiki : checkWiki;
        CharSequence head = pos.getText();
        String url = (String) page.getTag();
        openCompound(word, def, see, "\u2039 " + Lexicon.display(current), () -> {
            pos.setText(head);
            showPage(page, url);
            paintDef(def, see, text, apiLemma, current);
        });
    }

    private static boolean compound(String word) {
        return word.matches(".*[-'\u2019].*");
    }

    /**
     * "porte-avion" is on no word list, so it has no verdict to show: its
     * definition takes the place of the one it was tapped in, with a link back.
     */
    private void openCompound(String word, TextView def, TextView see, String home, Runnable back) {
        boolean training = def == trainingDefBody;
        TextView pos = training ? trainingDefPos : checkPos;
        TextView page = training ? trainingDefWiki : checkWiki;
        int panel = training ? trainingDefSeq : checkSeq;
        int request = ++lemmaSeq;
        java.util.function.BooleanSupplier awaited = () -> request == lemmaSeq && panel == (training ? trainingDefSeq : checkSeq);
        pos.setText(defHeader(word, ""));
        def.setMovementMethod(null);
        def.setText(R.string.def_pending);
        showPage(page, null);
        setDefinitionLink(see, home, v -> {
            lemmaSeq++;
            back.run();
        });
        RemoteApi.define(word, new RemoteApi.DefCb() {
            @Override
            public void ok(String kind, String text, String url, String lemma) {
                if (!awaited.getAsBoolean()) return;
                pos.setText(defHeader(word, kind));
                showPage(page, url);
                paintLinkedDef(def, text, next -> {
                    if (compound(next)) openCompound(next, def, see, home, back);
                    else openFrom(Lexicon.normalize(next));
                });
            }

            @Override
            public void empty(String message) {
                if (awaited.getAsBoolean()) def.setText(defMessage(message));
            }
        }, Lang.get(this));
    }

    /** The definition's own page, when there is one. */
    private void showPage(TextView link, String url) {
        link.setTag(url);
        link.setVisibility(url == null || url.isEmpty() ? View.GONE : View.VISIBLE);
        link.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
    }

    // "l’eau" is a tap on "eau", "bird’s" one on "bird"; "aujourd’hui" stays whole.
    private static final Pattern ELIDED = Pattern.compile(
            "^(?:[cdjlmnst]|qu|jusqu|lorsqu|puisqu)['\u2019](?=\\p{L})|['\u2019]s?$", Pattern.CASE_INSENSITIVE);

    private interface WordTap { void tap(String word); }

    /**
     * Last stand-alone occurrence of needle in hay, or -1. A plain
     * lastIndexOf underlined "broder" INSIDE "broderie", cutting the link off
     * mid-word — the root must match a whole word.
     */
    private static int wholeWordIndex(String hay, String needle) {
        if (needle.isEmpty()) return -1;
        int at = hay.lastIndexOf(needle);
        while (at >= 0) {
            boolean startOk = at == 0 || !Character.isLetter(hay.charAt(at - 1));
            int end = at + needle.length();
            boolean endOk = end >= hay.length() || !Character.isLetter(hay.charAt(end));
            if (startOk && endOk) return at;
            at = at > 0 ? hay.lastIndexOf(needle, at - 1) : -1;
        }
        return -1;
    }

    private static final java.util.Set<String> DEF_STOP = new java.util.HashSet<>(java.util.Arrays.asList(
            "ainsi", "alors", "apres", "aussi", "autre", "autres", "avant", "avec", "avoir",
            "chez", "comme", "contre", "dans", "depuis", "des", "donc", "dont", "entre",
            "est", "etre", "fait", "faire", "les", "lors", "mais", "meme", "moins", "ont",
            "parmi", "pas", "pendant", "plus", "pour", "quand", "que", "qui", "sans",
            "selon", "sont", "sous", "sur", "tout", "toute", "toutes", "tous", "tres",
            "une", "vers", "ils", "eux", "una"));

    private static final Pattern DEF_WORD =
            Pattern.compile("[A-Za-z\u00c0-\u00ff\u0152\u0153][A-Za-z\u00c0-\u00ff\u0152\u0153'\u2019-]*");

    // "RAPEZ · VERBE · râper" lines that RemoteApi.joinSenses puts between
    // sense blocks — the Vérifier-page pos header, inline.
    private static final Pattern SENSE_HEADER =
            Pattern.compile("(?m)^\\p{Lu}[\\p{Lu}\\p{M}'\u2019 -]* \u00b7 [^\\n]+$");

    private java.util.List<int[]> styleSenseHeaders(SpannableString span) {
        java.util.List<int[]> ranges = new java.util.ArrayList<>();
        java.util.regex.Matcher m = SENSE_HEADER.matcher(span);
        while (m.find()) {
            span.setSpan(new ForegroundColorSpan(getColor(R.color.muted)), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new RelativeSizeSpan(0.8f), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new StyleSpan(Typeface.BOLD), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ranges.add(new int[] {m.start(), m.end()});
        }
        return ranges;
    }

    private static boolean insideAny(java.util.List<int[]> ranges, int at) {
        for (int[] r : ranges) if (at >= r[0] && at < r[1]) return true;
        return false;
    }

    // Web parity: with no inflection root, every plain word of the gloss
    // (>= 4 letters, not a stopword) is tappable.
    private void paintLinkedDef(TextView def, String text, WordTap onWord) {
        if (def == null) return;
        if (text == null || text.isEmpty()) {
            def.setText("");
            def.setMovementMethod(null);
            return;
        }
        SpannableString span = new SpannableString(text);
        java.util.List<int[]> headers = styleSenseHeaders(span);
        java.util.regex.Matcher m = DEF_WORD.matcher(text);
        int linked = 0;
        while (m.find()) {
            if (insideAny(headers, m.start())) continue;
            final String word = ELIDED.matcher(m.group()).replaceAll("");
            String folded = Lexicon.normalize(word);
            // Three letters are enough after an elision: "l'eau".
            if (folded.length() < (word.length() < m.group().length() && m.group().endsWith(word) ? 3 : 4) || DEF_STOP.contains(folded.toLowerCase(java.util.Locale.ROOT))) continue;
            span.setSpan(
                    new DefTextView.Link(() -> onWord.tap(word), false),
                    m.start() + m.group().indexOf(word),
                    m.start() + m.group().indexOf(word) + word.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            linked++;
        }
        def.setText(span);
        def.setMovementMethod(linked > 0 ? LinkMovementMethod.getInstance() : null);
        def.setHighlightColor(getColor(R.color.gold_soft));
    }

    private void setDefinitionLink(TextView link, String word, View.OnClickListener onClick) {
        link.setVisibility(View.VISIBLE);
        link.setText(word);
        link.setPaintFlags(link.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        link.setOnClickListener(onClick);
    }

    // In-place definition navigation on the game result: tapping the root of
    // an inflection swaps the panel to that word's sense (the old behavior
    // yanked the user to the Vérifier tab), and a back link returns to the
    // played word.
    private void paintGameDef(String text, String apiLemma, String current, String home) {
        if (gameDef == null) return;
        String extracted = Defs.extractFormOf(text);
        if (extracted.isEmpty() && apiLemma != null && !apiLemma.isEmpty()) {
            String folded = Lexicon.normalize(apiLemma);
            if (!folded.isEmpty() && current != null && !folded.equals(Lexicon.normalize(current))) extracted = apiLemma;
        }
        final String form = extracted;
        boolean away = home != null && current != null && !Lexicon.normalize(current).equals(Lexicon.normalize(home));
        if (form.isEmpty()) {
            paintLinkedDef(gameDef, text, word -> navigateGameDef(word, home));
        } else {
            SpannableString span = new SpannableString(text);
            styleSenseHeaders(span);
            String hay = text.toLowerCase(java.util.Locale.FRENCH);
            int at = wholeWordIndex(hay, form.toLowerCase(java.util.Locale.FRENCH));
            if (at >= 0) {
                span.setSpan(
                        new DefTextView.Link(() -> navigateGameDef(form, home), true),
                        at,
                        at + form.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            gameDef.setText(span);
            gameDef.setMovementMethod(LinkMovementMethod.getInstance());
            gameDef.setHighlightColor(getColor(R.color.gold_soft));
        }
        if (gameLemma == null) return;
        if (away) {
            setDefinitionLink(gameLemma, "\u2039 " + home, v -> showDef(home));
        } else if (!form.isEmpty() && wholeWordIndex(text.toLowerCase(Locale.ROOT), form.toLowerCase(Locale.ROOT)) < 0) {
            setDefinitionLink(gameLemma, form, v -> navigateGameDef(form, home));
        } else {
            gameLemma.setVisibility(View.GONE);
        }
    }

    private void navigateGameDef(String root, String home) {
        final int seq = ++defSeq;
        gamePos.setText(defHeader(root, ""));
        setGameDefWord(root);
        gameDef.setText(R.string.def_pending);
        gameDef.setMovementMethod(null);
        RemoteApi.define(root, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != defSeq) return;
                gamePos.setText(defHeader(root, pos));
                paintGameDef(text, lemma, root, home);
            }

            @Override
            public void empty(String message) {
                if (seq != defSeq) return;
                gamePos.setText(defHeader(root, ""));
                gameDef.setText(defMessage(message));
                if (gameLemma != null && home != null) {
                    setDefinitionLink(gameLemma, "\u2039 " + home, v -> showDef(home));
                }
            }
        }, Lang.get(this));
    }

    private void paintDef(TextView def, TextView see, String text, String apiLemma, String current) {
        if (def == null) return;
        String extracted = Defs.extractFormOf(text);
        if (extracted.isEmpty() && apiLemma != null && !apiLemma.isEmpty()) {
            String folded = Lexicon.normalize(apiLemma);
            if (!folded.isEmpty() && current != null && !folded.equals(Lexicon.normalize(current))) extracted = apiLemma;
        }
        final String form = extracted;
        if (form.isEmpty()) {
            paintLinkedDef(def, text, word -> openTapped(word, def, see, text, apiLemma, current));
            if (see != null) see.setVisibility(View.GONE);
            return;
        }
        SpannableString span = new SpannableString(text);
        styleSenseHeaders(span);
        String hay = text.toLowerCase(java.util.Locale.FRENCH);
        String needle = form.toLowerCase(java.util.Locale.FRENCH);
        int at = wholeWordIndex(hay, needle);
        if (at >= 0) {
            final String go = form;
            span.setSpan(
                    new DefTextView.Link(() -> openTapped(go, def, see, text, apiLemma, current), true),
                    at,
                    at + form.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        def.setText(span);
        def.setMovementMethod(LinkMovementMethod.getInstance());
        def.setHighlightColor(getColor(R.color.gold_soft));
        if (see != null) {
            if (at < 0) setDefinitionLink(see, form, v -> openTapped(form, def, see, text, apiLemma, current));
            else see.setVisibility(View.GONE);
        }
    }

    private void recordActivity(String category, String word, String rack, String roundId) {
        ActivityStore.record(this, category, word, rack, roundId);
        // An installation first opened offline is asked for its player name
        // when a later lookup finds the server (at most one check every 30 s).
        if (!competitiveMode.ranked()) competitiveMode.ensurePlayer(null);
    }

    /** One lookup counts once: pressing Enter, or coming back to the word, adds nothing. */
    private void rememberLookup(String word, int pts) {
        if (isFinishing() || isDestroyed()) return;
        String key = lookupKey(word);
        if (key.equals(lastActivityCheck)) return;
        lastActivityCheck = key;
        recordActivity("checks", word, null, null);
        rememberChecked(word, pts);
    }

    private String lookupKey(String word) {
        return listKey() + ":" + word;
    }

    private void rememberChecked(String word, int pts) {
        HistoryStore.remember(this, word, pts, "dico");
        if (competitiveMode.loggedIn()) RemoteApi.saveHistory(word, pts, "dico");
        paintHistory();
    }

    private void syncHistory() {
        if (!competitiveMode.loggedIn()) return;
        final int request = ++historyGeneration;
        final String token = Session.token(this);
        RemoteApi.fetchHistory(new RemoteApi.HistoryCb() {
            @Override
            public void ok(org.json.JSONArray history, org.json.JSONObject stats) {
                if (isFinishing() || isDestroyed() || request != historyGeneration
                        || !token.equals(Session.token(MainActivity.this))) return;
                HistoryStore.merge(MainActivity.this, history);
                if (stats != null) {
                    statStreak = stats.optInt("streak");
                    statBest = stats.optInt("best");
                    statWords = stats.optInt("words");
                }
                paintHistory();
                if (statsDialog != null && statsDialog.isShowing()) paintUserStats();
            }

            @Override
            public void error(String message) {
                paintHistory();
            }
        });
    }

    private void paintHistory() {
        if (historyDialog != null && historyDialog.isShowing() && historyList != null) {
            fillHistoryList(historyList, historyDialog.findViewById(R.id.hist_clear));
        }
    }

    private void showHistoryDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_history, null);
        TextView title = view.findViewById(R.id.hist_dialog_title);
        TextView sub = view.findViewById(R.id.hist_dialog_sub);
        View close = view.findViewById(R.id.hist_dialog_close);
        TextView clear = view.findViewById(R.id.hist_clear);
        historyList = view.findViewById(R.id.hist_list);
        if (title != null) title.setText(R.string.hist_local);
        if (sub != null) {
            boolean on = competitiveMode.loggedIn();
            sub.setVisibility(on ? View.VISIBLE : View.GONE);
            if (on) sub.setText(R.string.hist_signed);
            else sub.setText("");
        }
        fillHistoryList(historyList, clear);
        historyDialog = new Dialog(this);
        historyDialog.setContentView(view);
        if (historyDialog.getWindow() != null) {
            historyDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f);
            int height = Math.round(getResources().getDisplayMetrics().heightPixels * 0.76f);
            historyDialog.getWindow().setLayout(width, height);
        }
        if (close != null) close.setOnClickListener(v -> historyDialog.dismiss());
        if (clear != null) clear.setOnClickListener(v -> confirmClearHistory());
        historyDialog.show();
    }

    private void fillHistoryList(LinearLayout list, TextView clear) {
        if (list == null) return;
        list.removeAllViews();
        List<HistoryStore.Row> rows = HistoryStore.load(this);
        if (clear != null) clear.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
        if (rows.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.hist_empty);
            empty.setTextColor(getColor(R.color.muted));
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setPadding(dp(16), dp(32), dp(16), dp(24));
            empty.setTextSize(15);
            list.addView(empty);
            return;
        }
        String lastDay = "";
        for (HistoryStore.Row row : rows) {
            String day = historyDayLabel(row.at);
            if (!day.isEmpty() && !day.equals(lastDay)) {
                lastDay = day;
                TextView head = new TextView(this);
                head.setText(day);
                head.setAllCaps(true);
                head.setTextColor(getColor(R.color.dim));
                head.setTextSize(11);
                head.setLetterSpacing(0.08f);
                head.setPadding(dp(6), dp(10), dp(6), dp(6));
                list.addView(head);
            }
            View line = getLayoutInflater().inflate(R.layout.hist_row, list, false);
            TextView word = line.findViewById(R.id.hist_row_word);
            TextView pts = line.findViewById(R.id.hist_row_pts);
            TextView meta = line.findViewById(R.id.hist_row_meta);
            if (word != null) word.setText(row.word);
            if (pts != null) pts.setText(String.valueOf(row.pts));
            if (meta != null) {
                meta.setText(getString("defi".equals(row.src) ? R.string.src_game : R.string.src_check));
            }
            TextView fav = line.findViewById(R.id.hist_row_fav);
            if (fav != null) {
                paintFavStar(fav, row.word);
                fav.setOnClickListener(v -> {
                    FavStore.toggle(this, row.word, row.pts);
                    paintFavStar(fav, row.word);
                });
            }
            line.setOnClickListener(v -> {
                if (historyDialog != null) historyDialog.dismiss();
                openExact(Lexicon.normalize(row.word));
            });
            list.addView(line);
        }
    }

    private void showFavoritesDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_history, null);
        TextView title = view.findViewById(R.id.hist_dialog_title);
        TextView sub = view.findViewById(R.id.hist_dialog_sub);
        View close = view.findViewById(R.id.hist_dialog_close);
        TextView clear = view.findViewById(R.id.hist_clear);
        LinearLayout list = view.findViewById(R.id.hist_list);
        if (title != null) title.setText(R.string.fav_title);
        if (sub != null) sub.setVisibility(View.GONE);
        if (clear != null) clear.setVisibility(View.GONE);
        favoritesDialog = new Dialog(this);
        fillFavoritesList(list);
        favoritesDialog.setContentView(view);
        if (favoritesDialog.getWindow() != null) {
            favoritesDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f);
            int height = Math.round(getResources().getDisplayMetrics().heightPixels * 0.76f);
            favoritesDialog.getWindow().setLayout(width, height);
        }
        if (close != null) close.setOnClickListener(v -> favoritesDialog.dismiss());
        favoritesDialog.show();
    }

    private void fillFavoritesList(LinearLayout list) {
        if (list == null) return;
        list.removeAllViews();
        List<FavStore.Row> rows = FavStore.load(this);
        if (rows.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.fav_empty);
            empty.setTextColor(getColor(R.color.muted));
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setPadding(dp(16), dp(32), dp(16), dp(24));
            empty.setTextSize(15);
            list.addView(empty);
            return;
        }
        for (FavStore.Row row : rows) {
            View line = getLayoutInflater().inflate(R.layout.hist_row, list, false);
            TextView word = line.findViewById(R.id.hist_row_word);
            TextView pts = line.findViewById(R.id.hist_row_pts);
            TextView meta = line.findViewById(R.id.hist_row_meta);
            TextView fav = line.findViewById(R.id.hist_row_fav);
            if (word != null) word.setText(row.word);
            if (pts != null) pts.setText(String.valueOf(row.pts));
            if (meta != null) meta.setVisibility(View.GONE);
            if (fav != null) {
                paintFavStar(fav, row.word);
                // Toggle in place — the row survives so an accidental tap can
                // be undone without reopening the dialog.
                fav.setOnClickListener(v -> {
                    FavStore.toggle(this, row.word, row.pts);
                    paintFavStar(fav, row.word);
                });
            }
            line.setOnClickListener(v -> {
                if (favoritesDialog != null) favoritesDialog.dismiss();
                openExact(Lexicon.normalize(row.word));
            });
            list.addView(line);
        }
    }

    private String historyDayLabel(long at) {
        if (at <= 0) return "";
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(at);
        Calendar now = Calendar.getInstance();
        if (sameDay(then, now)) return getString(R.string.hist_today);
        now.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(then, now)) return getString(R.string.hist_yesterday);
        return DateFormat.getMediumDateFormat(this).format(new Date(at));
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.hist_clear_confirm)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    final int request = ++historyGeneration;
                    final String token = Session.token(this);
                    if (competitiveMode.loggedIn()) {
                        RemoteApi.clearHistory(new RemoteApi.HistoryCb() {
                            @Override
                            public void ok(org.json.JSONArray history, org.json.JSONObject stats) {
                                if (isFinishing() || isDestroyed() || request != historyGeneration
                                        || !token.equals(Session.token(MainActivity.this))) return;
                                HistoryStore.clear(MainActivity.this);
                                paintHistory();
                            }

                            @Override
                            public void error(String message) {
                                if (isFinishing() || isDestroyed() || request != historyGeneration
                                        || !token.equals(Session.token(MainActivity.this))) return;
                                Toast.makeText(MainActivity.this, R.string.history_clear_failed, Toast.LENGTH_LONG).show();
                                paintHistory();
                            }
                        });
                    } else HistoryStore.clear(this);
                    paintHistory();
                })
                .show();
    }

    private void bindGame() {
        gameActionContent = getLayoutInflater().inflate(R.layout.game_actions, null, false);
        gameOptions = findViewById(R.id.game_options);
        gameOptions.setOnClickListener(v -> toggleGameActions());
        gameRack = findViewById(R.id.game_rack);
        findViewById(R.id.game_loading).setOnClickListener(v -> {
            if (lex == null) reloadLexicon();
            else requestDeal();
        });
        jokerNote = findViewById(R.id.joker_note);
        gameForm = findViewById(R.id.game_form);
        gameQ = findViewById(R.id.game_q);
        rackInput = new RackInput(this, gameRack, gameQ);
        findViewById(R.id.game_shuffle).setOnClickListener(v -> {
            if (deal == null || closed) return;
            rackInput.shuffle(rackAlpha, rnd);
            paintAlphaBtn();
            paintRack();
        });
        findViewById(R.id.game_undo).setOnClickListener(v -> {
            if (deal != null && !closed) rackInput.undo();
        });
        gameLive = findViewById(R.id.game_live);
        gameCat = findViewById(R.id.game_cat);
        gameAvg = findViewById(R.id.game_avg);
        gameResult = findViewById(R.id.game_result);
        gameScroll = findViewById(R.id.game_scroll);
        gameAgain = findViewById(R.id.game_again);
        gamePct = findViewById(R.id.game_pct);
        gameBreak = findViewById(R.id.game_break);
        gameVs = findViewById(R.id.game_vs);
        gameReviewSaved = findViewById(R.id.game_review_saved);
        if (gameReviewSaved != null) gameReviewSaved.setOnClickListener(v -> pickGame("review"));
        gameTop = findViewById(R.id.game_top);
        gamePos = findViewById(R.id.game_pos);
        gameDef = findViewById(R.id.game_def);
        gameLemma = findViewById(R.id.game_lemma);
        gameWa = gameActionContent.findViewById(R.id.game_wa);
        gameChart = findViewById(R.id.game_chart);
        gameChartAvg = findViewById(R.id.game_chart_avg);
        gameChartAvgUnit = findViewById(R.id.game_chart_avg_unit);
        gameLast = findViewById(R.id.game_last);
        gameLastUnit = findViewById(R.id.game_last_unit);
        gameLiveRow = findViewById(R.id.game_live_row);
        gameSpacer = findViewById(R.id.game_spacer);
        gameDock = findViewById(R.id.game_dock);
        gameGoal = findViewById(R.id.game_goal);
        rackMeter = findViewById(R.id.rack_meter);
        rackCount = findViewById(R.id.rack_count);
        gameClear = findViewById(R.id.game_clear);
        gameSkip = findViewById(R.id.game_skip);
        gameFav = findViewById(R.id.game_fav);
        gameAlpha = findViewById(R.id.game_alpha);
        gameRackTools = findViewById(R.id.game_rack_tools);
        rackAlpha = getSharedPreferences("verimots-prefs", MODE_PRIVATE).getBoolean("rack-alpha", false);
        View.OnClickListener clearPlay = v -> {
            gameQ.setText("");
            gameQ.requestFocus();
        };
        if (gameClear != null) gameClear.setOnClickListener(clearPlay);
        if (gameSkip != null) gameSkip.setOnClickListener(v -> skipPlay());
        if (gameFav != null) gameFav.setOnClickListener(v -> {
            if (gameDefWord.isEmpty() || lex == null) return;
            FavStore.toggle(this, gameDefWord, lex.tableScore(gameDefWord));
            paintFavStar(gameFav, gameDefWord);
        });
        if (gameAlpha != null) {
            paintAlphaBtn();
            gameAlpha.setOnClickListener(v -> setRackAlpha(!rackInput.sorted(rackAlpha)));
        }
        findViewById(R.id.game_go).setOnClickListener(v -> submitPlay());
        View rulesInfo = gameActionContent.findViewById(R.id.game_rules_info);
        if (rulesInfo != null) rulesInfo.setOnClickListener(v -> { dismissGameActions(); showGameRules(); });
        findViewById(R.id.game_again).setOnClickListener(v -> {
            if (lex == null) return;
            // A completed round is always advanceable. Its score was already
            // sent once; retrying here could record it twice after a lost reply.
            if (closed) nextDraw();
        });
        gameQ.setOnEditorActionListener((v, a, e) -> {
            if (a == EditorInfo.IME_ACTION_DONE ||
                    (e != null && e.getAction() == KeyEvent.ACTION_DOWN && e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                submitPlay();
                return true;
            }
            return false;
        });
        gameQ.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { previewPlay(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        // Every live-line update decides whether the row shows at all.
        gameLive.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { syncLiveRow(); }
        });
        gameWa.setOnClickListener(v -> {
            dismissGameActions();
            if (waText != null) share(waText);
        });
    }

    private void dismissGameActions() {
        if (gameActionPopup != null) {
            PopupWindow popup = gameActionPopup;
            gameActionPopup = null;
            popup.dismiss();
        }
        if (gameOptions != null) gameOptions.setSelected(false);
    }

    private void toggleGameActions() {
        if (gameActionPopup != null && gameActionPopup.isShowing()) {
            dismissGameActions();
            return;
        }
        if (gameActionContent == null || gameOptions == null || !gameOptions.isShown()) return;
        setDictPopOpen(false);
        android.graphics.Rect frame = new android.graphics.Rect();
        getWindow().getDecorView().getWindowVisibleDisplayFrame(frame);
        int[] anchor = new int[2];
        gameOptions.getLocationOnScreen(anchor);
        int width = Math.min(dp(280), Math.max(dp(200), frame.width() - dp(32)));
        int y = anchor[1] + gameOptions.getHeight() + dp(4);
        int maxHeight = Math.max(dp(48), frame.bottom - y - dp(8));
        gameActionContent.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(maxHeight, View.MeasureSpec.AT_MOST));
        int height = Math.min(maxHeight, gameActionContent.getMeasuredHeight());
        PopupWindow popup = new PopupWindow(gameActionContent, width, height, true);
        popup.setBackgroundDrawable(getDrawable(R.drawable.bg_card));
        popup.setElevation(dp(12));
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setOnDismissListener(() -> {
            if (gameActionPopup == popup) gameActionPopup = null;
            gameOptions.setSelected(false);
        });
        gameActionPopup = popup;
        gameOptions.setSelected(true);
        int x = Math.max(frame.left + dp(16), Math.min(anchor[0] + gameOptions.getWidth() - width, frame.right - width - dp(16)));
        popup.showAtLocation(getWindow().getDecorView(), Gravity.TOP | Gravity.START, x, y);
    }

    private void startDeal(Lexicon.Deal next) {
        dismissGameActions();
        findViewById(R.id.game_loading).setVisibility(View.GONE);
        findViewById(R.id.game_stage).setVisibility(View.VISIBLE);
        if (gameScroll != null) gameScroll.post(() -> gameScroll.scrollTo(0, 0));
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        deal = next;
        activityRoundId = java.util.UUID.randomUUID().toString();
        closed = false;
        rackInput.resetOrder();
        showGameView("play");
        lastPlayedWord = "";
        lastPlayedPts = 0;
        lastPlayedDef = "";
        trainingFound.clear();
        trainingNeeded.clear();
        if (isTrainingMode && next.catalog != null) {
            for (Lexicon.Play play : next.catalog) trainingNeeded.add(play.word);
        }
        trainingRecorded = false;
        trainingRevealed.clear();
        hideTrainingDef();
        if (gameDefPanel != null) gameDefPanel.setVisibility(View.GONE);
        clearTrainingChips();
        gameQ.setText("");
        gameQ.setEnabled(true);
        gameForm.setVisibility(View.VISIBLE);
        gameLive.setVisibility(View.VISIBLE);
        gameGoal.setText(roundGoal());
        gameScroll.setVerticalScrollBarEnabled(false);
        gameLive.setText(R.string.rack_tap);
        gameLive.setTextColor(getColor(R.color.muted));
        gameResult.setVisibility(View.GONE);
        if (gameReviewSaved != null) gameReviewSaved.setVisibility(View.GONE);
        if (gameAgain != null) gameAgain.setVisibility(View.GONE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.VISIBLE);
        gameCat.setText(kickerLabel(next.category));
        syncLiveRow();
        paintRack();
        paintAlphaBtn();
        paintClearAll();
        paintShare(null);
        paintChart();
        if (isTrainingMode) {
            paintTrainingProgress();
        }
    }

    private String roundGoal() {
        if (isTrainingMode) {
            if (trainingRoundSmall()) return getString(R.string.training_goal_small);
            return getString(trainingRoundExactLen() ? R.string.training_goal_exact
                    : R.string.training_goal_all, trainingRoundMin());
        }
        if (isCompetitiveMode && deal.rack.length() >= 7) return getString(R.string.bingo_goal);
        return getString(isKidsMode ? R.string.goal_kids : R.string.find_goal);
    }

    private void paintMeter(int used) {
        int size = deal.rack.length();
        if (rackMeter.getChildCount() != size) {
            rackMeter.removeAllViews();
            for (int i = 0; i < size; i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(10), dp(5));
                lp.setMarginStart(dp(3));
                rackMeter.addView(new View(this), lp);
            }
        }
        for (int i = 0; i < size; i++) {
            View part = rackMeter.getChildAt(i);
            part.setBackgroundResource(i < used ? R.drawable.bg_progress_fill : R.drawable.bg_progress_track);
        }
        rackCount.setText(getString(R.string.rack_fraction, used, size));
        rackCount.setContentDescription(getResources().getQuantityString(R.plurals.rack_count, used, used, size));
    }

    private void paintRack() {
        syncTableSections();
        paintRoundExits();
        paintRack(Lexicon.normalize(gameQ.getText().toString()));
    }

    private void paintRack(String typed) {
        if (deal == null) return;
        rackInput.paint(lex, deal.rack, typed, closed, deal.bonusIndex, rackAlpha);
        if (!closed) paintMeter(rackInput.usedCount());
    }

    private void setRackAlpha(boolean next) {
        rackInput.resetOrder();
        rackAlpha = next;
        getSharedPreferences("verimots-prefs", MODE_PRIVATE)
                .edit().putBoolean("rack-alpha", rackAlpha).apply();
        if (alphaToggle != null) {
            syncingAlphaToggle = true;
            alphaToggle.setChecked(rackAlpha);
            syncingAlphaToggle = false;
        }
        paintAlphaBtn();
        if (deal != null) paintRack();
        if (reviews != null) reviews.syncAlpha();
    }

    private void syncAlphaFromPrefs() {
        rackInput.resetOrder();
        rackAlpha = getSharedPreferences("verimots-prefs", MODE_PRIVATE).getBoolean("rack-alpha", false);
        if (alphaToggle != null) {
            syncingAlphaToggle = true;
            alphaToggle.setChecked(rackAlpha);
            syncingAlphaToggle = false;
        }
        paintAlphaBtn();
        if (deal != null) paintRack();
    }

    /** The A–Z pill above the rack: always available while a rack is open;
     *  lit gold while the tiles are sorted alphabetically. */
    private void paintAlphaBtn() {
        if (gameAlpha == null) return;
        gameAlpha.setVisibility(View.VISIBLE);
        boolean sorted = rackInput.sorted(rackAlpha);
        gameAlpha.setSelected(sorted);
        gameAlpha.setTextColor(getColor(sorted ? R.color.gold : R.color.muted));
    }

    private boolean bingoOn() {
        return isCompetitiveMode && !isTrainingMode && !isKidsMode;
    }

    private boolean findModeOn() {
        return !isCompetitiveMode && !isTrainingMode && !isKidsMode;
    }

    /** The ways out of a round sit under the letters, one per game (two for Combinaisons). */
    private void paintRoundExits() {
        if (roundExits == null || gameSkip == null) return;
        boolean open = deal != null && !closed;
        boolean bingo = bingoOn();
        roundExits.setVisibility(open ? View.VISIBLE : View.GONE);
        gameSkip.setVisibility(isKidsMode && !isTrainingMode ? View.VISIBLE : View.GONE);
        findGiveupBtn.setVisibility(bingo || findModeOn() ? View.VISIBLE : View.GONE);
        findGiveupBtn.removeCallbacks(disarmPass);
        passArmed = false;
        findGiveupBtn.setText(bingo ? R.string.bingo_pass : R.string.find_giveup);
        findGiveupBtn.setTextColor(getColor(R.color.muted));
        findGiveupBtn.setBackgroundResource(R.drawable.bg_pill_quiet);
        trainingRevealWordBtn.setVisibility(isTrainingMode ? View.VISIBLE : View.GONE);
        trainingReveal.setVisibility(isTrainingMode ? View.VISIBLE : View.GONE);
        setPillEnabled(trainingRevealWordBtn, trainingFound.size() < trainingNeeded.size());
    }

    /** Passing a Bingo costs the round: a second tap within six seconds confirms it. */
    private void armPass() {
        passArmed = true;
        findGiveupBtn.setText(R.string.bingo_pass_sure);
        findGiveupBtn.setTextColor(getColor(R.color.hint_orange));
        findGiveupBtn.setBackgroundResource(R.drawable.bg_pill_warn);
        findGiveupBtn.removeCallbacks(disarmPass);
        findGiveupBtn.postDelayed(disarmPass, 6000);
    }

    /** Bingo "Passer": the round ends with 0 % — recorded locally and on the
     *  ranked board (pass:true), so passing is never free. */
    private void passRound() {
        if (closed || deal == null || lex == null || !bingoOn()) return;
        hideKeyboard();
        closed = true;
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        gameQ.setEnabled(false);
        gameForm.setVisibility(View.GONE);
        closeLiveRow();
        paintRack();
        Lexicon.Play best = deal.catalog.isEmpty() ? null : deal.catalog.get(0);
        gamePct.setScore(0);
        gameBreak.setText(getString(R.string.passed));
        gameVs.setText(best != null ? getString(R.string.top_word, Lexicon.display(best.word), best.pts()) : "");
        gameResult.setVisibility(View.VISIBLE);
        gameScroll.setVerticalScrollBarEnabled(true);
        if (gameAgain != null) gameAgain.setVisibility(View.VISIBLE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.GONE);
        if (best != null) {
            List<Lexicon.Play> tops = Lexicon.topWords(deal.catalog, best, 5);
            paintTops(tops, 0, "");
            showDef(tops.get(0).word);
        }
        saveMiss("bingo", bestTies(), null);
        paintChart(ScoreStore.add(this, 0, false));
        paintShare(0);
        if (competitiveMode.ranked() && officialDeal) {
            final int generation = rankedSubmitGeneration;
            competitiveMode.submitScore(0, "", false, deal.rack, true, accepted -> {
                if (generation != rankedSubmitGeneration) return;
                if (accepted) officialDeal = false;
                refreshBoards();
            });
        } else {
            refreshBoards();
        }
    }

    // ---- Combinaisons helpers: hint (definition, word masked) and reveal ----

    private void hideTrainingDef() {
        trainingDefSeq++;
        if (!trainingDefWord.isEmpty() && trainingFoundRow != null) {
            View chip = trainingFoundRow.findViewWithTag(trainingDefWord);
            if (chip != null) chip.setSelected(false);
        }
        trainingDefWord = "";
        if (trainingDefBox != null) trainingDefBox.setVisibility(View.GONE);
    }

    /** Tapping an open chip a second time closes its definition. */
    private void showTrainingDef(View chip, String word) {
        boolean same = word.equals(trainingDefWord);
        hideTrainingDef();
        if (same) return;
        trainingDefWord = word;
        chip.setSelected(true);
        if (trainingDefBox == null) return;
        final int seq = ++trainingDefSeq;
        trainingDefBox.setVisibility(View.VISIBLE);
        revealDefinition(trainingDefBox);
        if (trainingDefPos != null) trainingDefPos.setText(defHeader(word, ""));
        paintFavStar(trainingDefFav, word);
        if (trainingDefBody != null) {
            trainingDefBody.setMovementMethod(null);
            trainingDefBody.setText(R.string.def_pending);
        }
        if (trainingDefLemma != null) trainingDefLemma.setVisibility(View.GONE);
        if (trainingDefWiki != null) showPage(trainingDefWiki, null);
        RemoteApi.define(word, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != trainingDefSeq) return;
                if (trainingDefPos != null) trainingDefPos.setText(defHeader(word, pos));
                paintDef(trainingDefBody, trainingDefLemma, text, lemma, word);
                if (trainingDefWiki != null) showPage(trainingDefWiki, url);
            }

            @Override
            public void empty(String message) {
                if (seq != trainingDefSeq) return;
                if (trainingDefBody != null) trainingDefBody.setText(defMessage(message));
            }
        }, Lang.get(this));
    }

    private List<Lexicon.Play> trainingRemaining() {
        ArrayList<Lexicon.Play> left = new ArrayList<>();
        if (deal == null) return left;
        for (Lexicon.Play p : deal.catalog) if (!trainingFound.contains(p.word)) left.add(p);
        return left;
    }

    private int trainingChipColor(String word) {
        return getColor(trainingRevealed.contains(word) ? R.color.no : R.color.ok);
    }

    /** Hands over one remaining word: it counts as found so the round can end,
     *  but stays red in every list so the player knows it wasn't theirs. */
    private void revealTrainingWord() {
        if (!isTrainingMode || deal == null || closed) return;
        List<Lexicon.Play> left = trainingRemaining();
        if (left.isEmpty()) return;
        Lexicon.Play pick = left.get(rnd.nextInt(left.size()));
        trainingRevealed.add(pick.word);
        trainingFound.add(pick.word);
        addTrainingChip(pick);
        gameQ.setText("");
        gameLive.setText(getString(R.string.training_assist, trainingRevealed.size()));
        gameLive.setTextColor(getColor(R.color.gold));
        paintTrainingProgress();
        if (trainingRoundSolved()) finishTraining(false);
    }

    /** "Mes statistiques" (web paintUserSheet): header card with avatar +
     *  name, "Cette semaine" from the live weekly board, "Depuis le début"
     *  from the account stats. Max 420dp wide. */
    private void showUserStatsDialog() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_card);
        root.setPadding(dp(16), dp(16), dp(16), dp(18));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(R.string.user_stats_title);
        title.setTextColor(getColor(R.color.ink));
        title.setTextSize(20);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = new TextView(this);
        close.setText("×");
        close.setGravity(android.view.Gravity.CENTER);
        close.setTextColor(getColor(R.color.ink));
        close.setTextSize(24);
        close.setIncludeFontPadding(false);
        close.setBackgroundResource(R.drawable.bg_count);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(40), dp(40));
        clp.setMarginStart(dp(8));
        head.addView(close, clp);
        root.addView(head);

        statsBody = new LinearLayout(this);
        statsBody.setOrientation(LinearLayout.VERTICAL);
        root.addView(statsBody, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        paintUserStats();

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.addView(root);

        Dialog dlg = new Dialog(this);
        dlg.setContentView(scroll);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            int width = Math.min(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), dp(420));
            dlg.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
        }
        close.setOnClickListener(v -> dlg.dismiss());
        dlg.setOnDismissListener(d -> {
            if (statsDialog == dlg) {
                statsDialog = null;
                statsBody = null;
            }
        });
        statsDialog = dlg;
        dlg.show();
        // Fresh standing + account stats behind the sheet.
        competitiveMode.refreshWeekly(isKidsMode, this::paintUserStats);
        if (competitiveMode.loggedIn()) syncHistory();
    }

    private void paintUserStats() {
        if (statsBody == null) return;
        statsBody.removeAllViews();
        String name = displayName();

        // Header card: avatar (44dp, gold ring) · name · "Compte Google"
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(android.view.Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_panel14);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        FrameLayout avatar = new FrameLayout(this);
        TextView fallback = new TextView(this);
        fallback.setBackgroundResource(R.drawable.bg_avatar_fallback);
        fallback.setGravity(android.view.Gravity.CENTER);
        fallback.setTextColor(getColor(R.color.tile_ink));
        fallback.setTextSize(20);
        fallback.setIncludeFontPadding(false);
        fallback.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        avatar.addView(fallback, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        ImageView pic = new ImageView(this);
        pic.setBackgroundResource(R.drawable.bg_avatar_ring);
        pic.setPadding(dp(2), dp(2), dp(2), dp(2));
        pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.addView(pic, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        card.addView(avatar, new LinearLayout.LayoutParams(dp(44), dp(44)));
        paintAvatar(pic, fallback, name, competitiveMode.userPicture());
        LinearLayout who = new LinearLayout(this);
        who.setOrientation(LinearLayout.VERTICAL);
        TextView strong = new TextView(this);
        strong.setText(name);
        strong.setTextColor(getColor(R.color.ink));
        strong.setTextSize(15);
        strong.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        strong.setMaxLines(1);
        strong.setEllipsize(android.text.TextUtils.TruncateAt.END);
        who.addView(strong);
        TextView small = new TextView(this);
        small.setText(R.string.stat_account);
        small.setTextColor(getColor(R.color.dim));
        small.setTextSize(11);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(2);
        who.addView(small, slp);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        wlp.setMarginStart(dp(12));
        card.addView(who, wlp);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(14);
        statsBody.addView(card, hlp);

        org.json.JSONObject me = competitiveMode.weeklyMe(isKidsMode);
        if (statStreak <= 0 && statBest <= 0 && statWords <= 0 && me == null) {
            TextView empty = new TextView(this);
            empty.setText(R.string.stat_empty);
            empty.setTextColor(getColor(R.color.muted));
            empty.setTextSize(14);
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setPadding(0, dp(14), 0, dp(4));
            statsBody.addView(empty);
            return;
        }
        java.util.Locale locale = new java.util.Locale(Lang.get(this));
        java.text.NumberFormat nf = java.text.NumberFormat.getIntegerInstance(locale);

        if (me != null) {
            statsBody.addView(sectionTitle(getString(R.string.stat_week_title)));
            LinearLayout grid = new LinearLayout(this);
            grid.setOrientation(LinearLayout.HORIZONTAL);
            grid.setBaselineAligned(false);
            int rank = me.optInt("rank", 0);
            grid.addView(statTile(getString(R.string.stat_rank),
                    unitValue("#", rank > 0 ? String.valueOf(rank) : "—", true), 0));
            grid.addView(statTile(getString(R.string.stat_points),
                    unitValue(nf.format(CompetitiveMode.entryPoints(me)), " " + getString(R.string.pts_unit), false), dp(8)));
            grid.addView(statTile(getString(R.string.stat_avg),
                    unitValue(fmtPct(me.optDouble("percent", 0), locale), "%", false), dp(8)));
            grid.addView(statTile(getString(R.string.stat_plays),
                    nf.format(Math.max(1, me.optInt("plays", 1))), dp(8)));
            statsBody.addView(grid, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            String word = me.isNull("word") ? "" : me.optString("word", "");
            if (!word.isEmpty()) {
                int pts = me.optInt("pts", 0);
                String lead = getString(R.string.stat_last_word) + " ";
                String tail = pts > 0 ? "  " + getString(R.string.pts_n, pts) : "";
                String text = lead + word + tail;
                SpannableString sp = new SpannableString(text);
                sp.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.ink)),
                        lead.length(), lead.length() + word.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new StyleSpan(Typeface.BOLD),
                        lead.length(), lead.length() + word.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (!tail.isEmpty()) {
                    sp.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.dim)),
                            text.length() - tail.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sp.setSpan(new android.text.style.RelativeSizeSpan(0.92f),
                            text.length() - tail.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                TextView line = new TextView(this);
                line.setText(sp);
                line.setTextColor(getColor(R.color.muted));
                line.setTextSize(13);
                line.setMaxLines(1);
                line.setEllipsize(android.text.TextUtils.TruncateAt.END);
                line.setLetterSpacing(0.02f);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                llp.topMargin = dp(8);
                llp.setMarginStart(dp(2));
                statsBody.addView(line, llp);
            }
        }

        statsBody.addView(sectionTitle(getString(R.string.stat_alltime_title)));
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        grid.setBaselineAligned(false);
        String unit = " " + getString(statStreak == 1 ? R.string.stat_day : R.string.stat_days);
        grid.addView(statTile(getString(R.string.stat_streak), unitValue(String.valueOf(statStreak), unit, false), 0));
        grid.addView(statTile(getString(R.string.stat_best), unitValue(String.valueOf(statBest), "%", false), dp(8)));
        grid.addView(statTile(getString(R.string.stat_words), nf.format(statWords), dp(8)));
        statsBody.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    /** Like the web toLocaleString(maximumFractionDigits: 1). */
    private static String fmtPct(double v, java.util.Locale locale) {
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(locale);
        nf.setMaximumFractionDigits(1);
        nf.setMinimumFractionDigits(0);
        return nf.format(v);
    }

    /** Value with a smaller unit (web .user-stat-value small): "12 jours", "87%", "#3". */
    private static CharSequence unitValue(String a, String b, boolean unitFirst) {
        String text = a + b;
        SpannableString sp = new SpannableString(text);
        int from = unitFirst ? 0 : a.length();
        int to = unitFirst ? a.length() : text.length();
        sp.setSpan(new android.text.style.RelativeSizeSpan(0.6f), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sp;
    }

    /** Small gold uppercase title with a fading gold hairline to the right
     *  (web .user-sheet-section / .settings-card h3). */
    private View sectionTitle(String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        t.setText(text);
        t.setAllCaps(true);
        t.setTextColor(getColor(R.color.gold));
        t.setTextSize(11);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        t.setLetterSpacing(0.12f);
        t.setMaxLines(1);
        t.setIncludeFontPadding(false);
        row.addView(t);
        View line = new View(this);
        line.setBackgroundResource(R.drawable.bg_hairline_gold);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, dp(1), 1f);
        llp.setMarginStart(dp(10));
        row.addView(line, llp);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(14);
        rlp.bottomMargin = dp(8);
        row.setLayoutParams(rlp);
        return row;
    }

    /** Web .user-stat: label (10.5sp dim uppercase, one line) over a 22sp
     *  gold bold value, in a dark-green 14dp tile. */
    private View statTile(String label, CharSequence value, int marginStart) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        tile.setBackgroundResource(R.drawable.bg_stat_tile);
        tile.setPadding(dp(8), dp(14), dp(8), dp(12));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(getColor(R.color.dim));
        l.setAllCaps(true);
        l.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        l.setLetterSpacing(0.08f);
        l.setGravity(android.view.Gravity.CENTER);
        l.setMaxLines(1);
        l.setIncludeFontPadding(false);
        // "PALABRAS JUGADAS" must stay on one line in a ~95dp tile.
        l.setAutoSizeTextTypeUniformWithConfiguration(8, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        tile.addView(l, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(getColor(R.color.gold));
        v.setTextSize(22);
        v.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        v.setGravity(android.view.Gravity.CENTER);
        v.setMaxLines(1);
        v.setIncludeFontPadding(false);
        v.setAutoSizeTextTypeUniformWithConfiguration(14, 22, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(6);
        tile.addView(v, vlp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        lp.setMarginStart(marginStart);
        tile.setLayoutParams(lp);
        return tile;
    }

    private void paintClearAll() {
        boolean hide = closed || gameQ == null || gameQ.getText().toString().isEmpty();
        if (gameClear != null) gameClear.setVisibility(hide ? View.GONE : View.VISIBLE);
        setPillEnabled(findViewById(R.id.game_undo), !hide);
    }

    private void paintFavStar(View star, String word) {
        if (star == null) return;
        boolean on = word != null && !word.isEmpty() && FavStore.has(this, word);
        star.setSelected(on);
        if (star instanceof ImageView) ((ImageView) star).setImageResource(on ? R.drawable.ic_star_filled : R.drawable.ic_star);
        else if (star instanceof TextView) ((TextView) star).setText(on ? "★" : "☆");
        star.setContentDescription(getString(on ? R.string.fav_remove : R.string.fav_add));
    }

    private void previewPlay() {
        paintClearAll();
        if (closed || deal == null) return;
        String word = Lexicon.normalize(gameQ.getText().toString());
        paintRack(word);
        if (word.isEmpty()) {
            gameLive.setTextColor(getColor(R.color.muted));
            gameLive.setText(R.string.rack_tap);
            return;
        }
        Lexicon.Play hit = lex.findPlay(deal.catalog, word);
        // Combinaisons: only catalog words count, so no dictionary fallback —
        // POISE must not glow green on a 6+ round.
        if (hit == null && !isTrainingMode) hit = lex.probeEncoded(word, deal.rack);
        // Only positive feedback while typing — the red "not in the list"
        // banner was noise; errors still show on an explicit submit.
        if (hit != null) {
            if (isTrainingMode && trainingFound.contains(word)) {
                gameLive.setText(R.string.already_found);
                gameLive.setTextColor(getColor(R.color.gold));
                return;
            }
            Lexicon.Play best = deal.catalog.isEmpty() ? null : deal.catalog.get(0);
            boolean canDoBetter = "find".equals(gameKind) && !isTrainingMode
                    && best != null && hit.pts() < best.pts();
            gameLive.setText(canDoBetter
                    ? getString(R.string.find_better, hit.pts())
                    : getString(R.string.pts_n, hit.pts()));
            // "on peut faire mieux" is a nudge, not a success — amber, not green.
            gameLive.setTextColor(getColor(canDoBetter ? R.color.gold : R.color.ok));
        } else {
            gameLive.setText("");
        }
    }

    // ---- Révisions: a round that ended without the words that mattered ------

    /** Every word tied with the best score (at most three). */
    private List<Lexicon.Play> bestTies() {
        ArrayList<Lexicon.Play> out = new ArrayList<>();
        if (deal == null || deal.catalog.isEmpty()) return out;
        int top = deal.catalog.get(0).pts();
        for (Lexicon.Play p : deal.catalog) {
            if (p.pts() != top || out.size() >= 3) break;
            out.add(p);
        }
        return out;
    }

    private void saveMiss(String game, List<Lexicon.Play> targets, Lexicon.Play played) {
        if (reviews == null || deal == null || isKidsMode) return;
        boolean saved;
        if ("combi".equals(game)) {
            int min = 15;
            int max = 2;
            for (Lexicon.Play p : deal.catalog) {
                min = Math.min(min, p.word.length());
                max = Math.max(max, p.word.length());
            }
            saved = reviews.record(game, deal.rack, targets, null, trainingPreset, min, max, deal.bonusIndex);
        } else {
            saved = reviews.record(game, deal.rack, targets, played, "", 0, 0, -1);
        }
        if (gameReviewSaved != null) gameReviewSaved.setVisibility(saved ? View.VISIBLE : View.GONE);
    }

    private void submitPlay() {
        if (closed || deal == null || lex == null) return;
        String word = Lexicon.normalize(gameQ.getText().toString());
        Lexicon.Play hit = lex.findPlay(deal.catalog, word);
        if (isTrainingMode) {
            // Combinaisons only accepts catalog words: the dictionary-probe
            // fallback let POISE (5 letters) through a 6+ round.
            submitTrainingWord(word, hit);
            return;
        }
        boolean synthetic = false;
        if (hit == null) {
            // Curated catalogs (beginner lists) miss valid words — ATOM on a
            // TOMATO rack must be playable. Probe rack + dictionary first.
            Lexicon.Play probed = lex.probeEncoded(word, deal.rack);
            if (probed != null) {
                hit = probed;
                synthetic = true;
            }
        }
        if (hit == null) {
            final CharSequence message;
            if (word.length() < 2) {
                message = getString(isKidsMode ? R.string.kids_need : R.string.need_best);
            } else if (!lex.has(word)) {
                message = getString(R.string.not_in_dict, Dict.label(this));
            } else {
                message = getString(R.string.not_on_rack);
            }
            gameLive.setText(message);
            gameLive.setTextColor(getColor(R.color.no));
            return;
        }
        if ("find".equals(gameKind) && !isKidsMode) {
            recordActivity("find", hit.word, deal.rack, activityRoundId);
        }
        hideKeyboard();
        closed = true;
        gameQ.setEnabled(false);
        gameForm.setVisibility(View.GONE);
        closeLiveRow();
        paintRack();
        Lexicon.Play best = deal.catalog.isEmpty() ? hit : deal.catalog.get(0);
        int percent = Math.min(100, Math.round(100f * hit.pts() / Math.max(1, best.pts())));
        boolean same = best.word.equals(hit.word);
        String vs = same ? getString(R.string.best_word) : percent >= 100
                ? getString(R.string.tied, Lexicon.display(best.word), best.pts())
                : getString(R.string.top_word, Lexicon.display(best.word), best.pts());
        gamePct.setScore(percent);
        gameBreak.setText(breakLabel(hit.word, hit.pts()));
        gameVs.setText(vs);
        gameResult.setVisibility(View.VISIBLE);
        gameScroll.setVerticalScrollBarEnabled(true);
        if (gameAgain != null) gameAgain.setVisibility(View.VISIBLE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.GONE);
        List<Lexicon.Play> tops = Lexicon.topWords(deal.catalog, hit, 5);
        int start = 0;
        for (int i = 0; i < tops.size(); i++) if (tops.get(i).word.equals(hit.word)) start = i;
        paintTops(tops, start, hit.word);
        showDef(tops.get(start).word);
        if (!isKidsMode && percent < 100) saveMiss(isCompetitiveMode ? "bingo" : "find", bestTies(), hit);
        List<Integer> scores = ScoreStore.add(this, percent, isKidsMode);
        paintChart(scores);
        if (isKidsMode) {
            lastPlayedWord = hit.word;
            lastPlayedPts = hit.pts();
            lastPlayedDef = "";
            paintShare(percent);
        } else if (!isCompetitiveMode) {
            paintShare(percent);
            RemoteApi.postScore(percent);
        }
        HistoryStore.remember(this, hit.word, hit.pts(), "defi");
        if (competitiveMode.loggedIn()) RemoteApi.saveHistory(hit.word, hit.pts(), "defi");
        paintHistory();
        // Off-catalog words can't be scored by the ranked server trail — keep them local.
        if (!synthetic && (isKidsMode || isCompetitiveMode) && competitiveMode.ranked() && officialDeal) {
            submitOfficialScore(percent, hit.word);
        } else if (isCompetitiveMode || isKidsMode) {
            refreshBoards();
        }
    }

    /** Word + points on one line, points echoing the gold tile values. */
    private CharSequence breakLabel(String word, int pts) {
        String points = getString(R.string.pts_n, pts);
        String label = Lexicon.display(word) + "  " + points;
        SpannableString span = new SpannableString(label);
        int at = label.length() - points.length();
        span.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.gold)),
                at, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new StyleSpan(Typeface.BOLD),
                at, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }

    /** Give up on the current rack: reveal the best words, record nothing. */
    private void skipPlay() {
        if (closed || deal == null || lex == null || isTrainingMode) return;
        hideKeyboard();
        closed = true;
        rankedSubmitGeneration++;
        rankedSubmitInFlight = false;
        gameQ.setEnabled(false);
        gameForm.setVisibility(View.GONE);
        closeLiveRow();
        paintRack();
        Lexicon.Play best = deal.catalog.isEmpty() ? null : deal.catalog.get(0);
        gamePct.setScore(-1);
        saveMiss("find", bestTies(), null);
        gameBreak.setText(getString(R.string.skip_done));
        gameVs.setText(best != null
                ? getString(R.string.top_word, Lexicon.display(best.word), best.pts())
                : "");
        gameResult.setVisibility(View.VISIBLE);
        gameScroll.setVerticalScrollBarEnabled(true);
        if (gameAgain != null) gameAgain.setVisibility(View.VISIBLE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.GONE);
        if (best != null) {
            List<Lexicon.Play> tops = Lexicon.topWords(deal.catalog, best, 5);
            paintTops(tops, 0, "");
            showDef(tops.get(0).word);
        }
    }

    /** Exact length demanded by the current Combinaisons round. */
    private int trainingRoundMin() {
        String cat = deal == null ? "" : deal.category;
        if (cat.endsWith("-eight") || cat.endsWith("-plusOne")) return 8;
        if (cat.endsWith("-small")) return 2;
        if (cat.endsWith("-all")) return Math.max(2, Math.min(7, trainingMinLen));
        return 7;
    }

    private boolean trainingRoundSmall() {
        String cat = deal == null ? "" : deal.category;
        return cat.endsWith("-small");
    }

    private boolean trainingRoundExactLen() {
        String cat = deal == null ? "" : deal.category;
        return !cat.endsWith("-all") && !cat.endsWith("-small");
    }

    private void submitTrainingWord(String word, Lexicon.Play hit) {
        if (hit == null) {
            CharSequence message;
            if (word.length() < 2) {
                message = getString(R.string.need_best);
            } else if (!lex.canSpellEncoded(word, deal.rack)) {
                message = getString(R.string.not_on_rack);
            } else if (!lex.has(word)) {
                message = getString(R.string.not_in_dict, Dict.label(this));
            } else if (trainingRoundSmall() && word.length() > 3) {
                message = getString(R.string.training_too_long, 3);
            } else if (trainingRoundExactLen() && word.length() != trainingRoundMin()) {
                message = getString(R.string.training_need_len, trainingRoundMin());
            } else if (word.length() < trainingRoundMin()) {
                message = getString(R.string.training_too_short, trainingRoundMin());
            } else {
                message = getString(R.string.not_playable);
            }
            gameLive.setText(message);
            gameLive.setTextColor(getColor(R.color.no));
            return;
        }
        boolean fresh = trainingFound.add(hit.word);
        // Clear the input FIRST: its text watcher repaints the live line, so
        // the "MUNIS · 7 points" feedback used to be wiped instantly.
        gameQ.setText("");
        // No redundant "XU · 9 pts" pill: the chip and the counter already say
        // it. Only the "same rack — N left" nudge (or nothing).
        int left = Math.max(0, trainingNeeded.size() - trainingFound.size());
        if (!fresh) {
            gameLive.setText(getString(R.string.already_found));
            gameLive.setTextColor(getColor(R.color.no));
        } else {
            gameLive.setText(left == 0 ? "" : left == 1 ? getString(R.string.training_same_rack_one)
                    : getString(R.string.training_same_rack_n, left));
            gameLive.setTextColor(getColor(R.color.ok));
        }
        if (fresh) {
            addTrainingChip(hit);
            recordActivity("training", hit.word, deal.rack, activityRoundId);
        }
        paintTrainingProgress();
        if (trainingRoundSolved()) finishTraining(true);
    }

    private void clearTrainingChips() {
        if (trainingFoundRow == null) return;
        trainingFoundRow.setVisibility(View.GONE);
        trainingFoundRow.removeAllViews();
    }

    /** Add the new chip without discarding every previous view or listener. */
    private void addTrainingChip(Lexicon.Play play) {
        TextView chip = Tiles.resultChip(this, play.word, play.pts(), play.jokers,
                trainingChipColor(play.word));
        chip.setOnClickListener(v -> showTrainingDef(v, play.word));
        trainingFoundRow.addView(chip, 0);
        trainingFoundRow.setVisibility(View.VISIBLE);
    }

    private boolean trainingRoundSolved() {
        return !trainingNeeded.isEmpty() && trainingFound.size() == trainingNeeded.size();
    }

    private void finishTraining(boolean solved) {
        if (!isTrainingMode || deal == null || closed) return;
        hideKeyboard();
        closed = true;
        gameQ.setEnabled(false);
        gameForm.setVisibility(View.GONE);
        closeLiveRow();
        clearTrainingChips();
        paintRack();
        int total = trainingNeeded.isEmpty() ? deal.catalog.size() : trainingNeeded.size();
        int found = trainingFound.size();
        int percent = Math.round(100f * found / Math.max(1, total));
        gamePct.setScore(percent);
        gameBreak.setText(getString(R.string.training_score, found, total));
        gameVs.setText(trainingRevealed.isEmpty()
                ? getString(solved ? R.string.training_complete : R.string.training_revealed)
                : getString(R.string.training_assist, trainingRevealed.size()));
        gameResult.setVisibility(View.VISIBLE);
        gameScroll.setVerticalScrollBarEnabled(true);
        if (gameAgain != null) gameAgain.setVisibility(View.VISIBLE);
        if (gameSpacer != null) gameSpacer.setVisibility(View.GONE);
        hideTrainingDef();
        // Like the web: no definition until an answer is tapped (the panel
        // otherwise still held the previous round's word).
        paintTops(deal.catalog, -1, "");
        // Every word the player did not find alone (handed over in red included).
        ArrayList<Lexicon.Play> missed = new ArrayList<>();
        for (Lexicon.Play p : deal.catalog) {
            if (!trainingFound.contains(p.word) || trainingRevealed.contains(p.word)) missed.add(p);
        }
        if (!missed.isEmpty()) saveMiss("combi", missed, null);
        recordTraining(solved);
        paintTrainingProgress();
    }

    private void submitOfficialScore(int percent, String word) {
        if (!officialDeal || rankedSubmitInFlight || word == null || word.isEmpty()) return;
        officialDeal = false;
        rankedSubmitInFlight = true;
        final int generation = rankedSubmitGeneration;
        String rack = deal != null ? deal.rack : null;
        competitiveMode.submitScore(percent, word, isKidsMode, rack, accepted -> {
            if (generation != rankedSubmitGeneration) return;
            rankedSubmitInFlight = false;
            refreshBoards();
        });
    }

    /** After a ranked play (or sign-in/out): the weekly and all-time boards
     *  moved — refetch whatever is on screen, drop the all-time cache. */
    private void refreshBoards() {
        competitiveMode.invalidateAll();
        syncPlayBoard();
        if (boardDialog != null && boardDialog.isShowing()) boardDialog.refresh();
        if (statsDialog != null && statsDialog.isShowing()) {
            competitiveMode.refreshWeekly(isKidsMode, this::paintUserStats);
        }
    }

    // Ranking has a single home in the persistent navigation.
    private void syncPlayBoard() {
        syncGameDock();
    }

    private void showBoardDialog() {
        dismissGameActions();
        setDictPopOpen(false);
        hideKeyboard();
        if (boardDialog != null && boardDialog.isShowing()) return;
        boardDialog = new LeaderboardDialog(this, category -> {
            if (isFinishing() || isDestroyed()) return;
            if ("checks".equals(category)) { showTab(0); return; }
            showTab(1);
            if ("bingo".equals(category)) pickGame("competitive");
            else if ("training".equals(category)) pickGame("training");
            else if ("kids".equals(category)) { setLevel("beginner"); pickGame("find"); }
            else if ("find".equals(category)) pickGame("find");
            else showGameView("menu");
        });
        boardDialog.show();
        styleTab(tabBoard, true);
        styleTab(tabCheck, false);
        styleTab(tabGame, false);
        styleTab(tabAbout, false);
        boardDialog.setOnDismissListener(dialog -> {
            if (isFinishing() || isDestroyed()) return;
            styleTab(tabBoard, false);
            styleTab(tabCheck, tab == 0);
            styleTab(tabGame, tab == 1);
            styleTab(tabAbout, tab == 2);
        });
    }

    private void paintTops(List<Lexicon.Play> tops, int selected, String mine) {
        selectedAnswer = null;
        gameTop.removeAllViews();
        if (tops.isEmpty()) return;
        TextView intro = new TextView(this);
        intro.setText(getString(isTrainingMode ? R.string.training_answers : R.string.result_intro)
                + " · " + tops.size());
        intro.setTextColor(getColor(R.color.muted));
        intro.setTextSize(13);
        intro.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.bottomMargin = dp(6);
        gameTop.addView(intro, ilp);
        appendAnswers(tops, 0, selected, mine);
        // During training the panel is moved below the selected answer pair.
        if (gameDefPanel.getParent() != null) ((ViewGroup) gameDefPanel.getParent()).removeView(gameDefPanel);
        gameTop.addView(gameDefPanel);
        gameDefPanel.setVisibility(isTrainingMode ? View.GONE : View.VISIBLE);
    }

    /** Some training racks have hundreds of words. Inflate one page at a time. */
    private void appendAnswers(List<Lexicon.Play> tops, int start, int selected, String mine) {
        int end = Math.min(tops.size(), start + ANSWER_PAGE_SIZE);
        int cols = Math.min(2, tops.size());
        LinearLayout row = null;
        for (int i = start; i < end; i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                gameTop.addView(row, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            Lexicon.Play p = tops.get(i);
            boolean found = isTrainingMode && trainingFound.contains(p.word);
            int ink = found ? trainingChipColor(p.word) : 0;
            View word = Tiles.wordRow(this, p, i == selected, p.word.equals(mine), ink);
            if (i == selected) selectedAnswer = word;
            word.setOnClickListener(v -> selectAnswer(v, p.word));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % cols > 0) lp.setMarginStart(dp(12));
            row.addView(word, lp);
        }
        if (end % cols != 0 && row != null) {
            LinearLayout.LayoutParams empty = new LinearLayout.LayoutParams(0, 1, 1f);
            empty.setMarginStart(dp(12));
            row.addView(new View(this), empty);
        }
        if (end < tops.size()) {
            TextView more = new TextView(this);
            more.setText(getResources().getQuantityString(R.plurals.more_answers, tops.size() - end, tops.size() - end));
            more.setBackgroundResource(R.drawable.bg_pill_quiet);
            more.setTextColor(getColor(R.color.gold));
            more.setGravity(Gravity.CENTER);
            more.setFocusable(true);
            more.setMinHeight(dp(48));
            more.setOnClickListener(v -> {
                gameTop.removeView(v);
                appendAnswers(tops, end, selected, mine);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(10);
            gameTop.addView(more, lp);
        }
    }

    private void selectAnswer(View answer, String word) {
        if (selectedAnswer != null) selectedAnswer.setSelected(false);
        if (isTrainingMode) {
            if (selectedAnswer == answer) {
                selectedAnswer = null;
                defSeq++;
                gameDefPanel.setVisibility(View.GONE);
                return;
            }
            gameTop.removeView(gameDefPanel);
            int index = gameTop.indexOfChild((View) answer.getParent());
            gameTop.addView(gameDefPanel, index + 1);
            gameDefPanel.setVisibility(View.VISIBLE);
        }
        selectedAnswer = answer;
        answer.setSelected(true);
        showDef(word);
        revealDefinition(gameDefPanel);
    }

    /** Keep the beginning of a definition visible even on short displays. */
    private void revealDefinition(View panel) {
        panel.post(() -> {
            if (!panel.isShown()) return;
            panel.requestRectangleOnScreen(new android.graphics.Rect(0, -dp(48),
                    panel.getWidth(), dp(126)), false);
        });
    }

    private int defSeq = 0;

    /** "RAPEZ · NOM" — the defined word always leads, so a gloss that actually
     *  belongs to an inflection or root is never ambiguous. */
    private CharSequence defHeader(String word, String pos) {
        String shown = word == null ? "" : Lexicon.display(word).toUpperCase(java.util.Locale.ROOT);
        String detail = pos == null ? "" : pos.trim();
        String text = shown + (detail.isEmpty() ? "" : " · " + detail);
        SpannableString label = new SpannableString(text);
        if (!shown.isEmpty()) {
            label.setSpan(new StyleSpan(Typeface.BOLD), 0, shown.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new RelativeSizeSpan(1.25f), 0, shown.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (text.length() > shown.length()) {
            label.setSpan(new ForegroundColorSpan(getColor(R.color.muted)), shown.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            label.setSpan(new RelativeSizeSpan(0.88f), shown.length(), text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return label;
    }

    private void setGameDefWord(String word) {
        gameDefWord = word == null ? "" : Lexicon.normalize(word);
        paintFavStar(gameFav, gameDefWord);
    }

    private void showDef(String word) {
        // A later chip tap supersedes any in-flight lookup: without this guard
        // the slower response repainted the panel with the wrong word's entry.
        final int seq = ++defSeq;
        gamePos.setText(defHeader(word, ""));
        setGameDefWord(word);
        gameDef.setText(R.string.def_pending);
        if (gameLemma != null) gameLemma.setVisibility(View.GONE);
        RemoteApi.define(word, new RemoteApi.DefCb() {
            @Override
            public void ok(String pos, String text, String url, String lemma) {
                if (seq != defSeq) return;
                gamePos.setText(defHeader(word, pos));
                paintGameDef(text, lemma, word, word);
                if (isKidsMode && word.equals(lastPlayedWord)) {
                    lastPlayedDef = text == null ? "" : text;
                    paintShare(null);
                }
            }

            @Override
            public void empty(String message) {
                if (seq != defSeq) return;
                gamePos.setText(defHeader(word, ""));
                gameDef.setText(defMessage(message));
                if (gameLemma != null) gameLemma.setVisibility(View.GONE);
            }
        }, Lang.get(this));
    }

    private void paintShare(Integer percent) {
        if (deal == null || isTrainingMode || !closed) {
            waText = null;
            gameWa.setVisibility(View.GONE);
            return;
        }
        if (isKidsMode) {
            if (closed && lastPlayedWord != null && !lastPlayedWord.isEmpty()) {
                String def = lastPlayedDef == null || lastPlayedDef.isEmpty() ? "" : lastPlayedDef;
                waText = getString(R.string.share_study_word_body, Lexicon.display(lastPlayedWord), lastPlayedWord.length(), lastPlayedPts, def, wordLink(lastPlayedWord, roundEdition()));
                gameWa.setVisibility(View.VISIBLE);
            } else {
                gameWa.setVisibility(View.GONE);
            }
            return;
        }
        StringBuilder tiles = new StringBuilder();
        for (int i = 0; i < deal.rack.length(); i++) {
            if (i > 0) tiles.append(' ');
            tiles.append(Lexicon.tileGlyph(deal.rack.charAt(i)));
        }
        String score = percent != null ? getString(R.string.share_game_score, percent) : "\n";
        waText = getString(R.string.share_game, tiles.toString(), score,
                RemoteApi.HOST + "/?vue=jeu&d=" + Uri.encode(lex.displayRack(deal.rack)) + "&c=" + Uri.encode(deal.category) + listOf(roundEdition()));
        gameWa.setVisibility(View.VISIBLE);
    }

    private void paintChart() {
        boolean kids = isKidsMode;
        paintChart(ScoreStore.load(this, kids));
    }

    /** CompetitiveMode repainted a weekly board: the dock's standing may have moved. */
    void onStandingChanged() {
        if (gameChartAvg != null) paintChart();
    }

    private void paintChart(List<Integer> scores) {
        // Combinaisons has no percent score: never show the find-a-word history there.
        if (isTrainingMode) scores = java.util.Collections.emptyList();
        boolean spark = scores != null && scores.size() >= 2;
        // A lone last score only repeats the result card above it; it earns
        // its place in the dock once there is a trend to read it against.
        String last = spark ? String.valueOf(scores.get(scores.size() - 1)) : "";
        String avg = "";
        if (spark) {
            int sum = 0;
            for (int score : scores) sum += score;
            avg = String.format(new java.util.Locale(Lang.get(this)), "%.1f",
                    Math.round(10.0 * sum / scores.size()) / 10.0);
        }
        if (gameChart != null) {
            gameChart.setContentDescription(getString(R.string.progress_recent));
            // One bar is not a trend: an empty pair of rails read as a broken chart.
            gameChart.setScores(spark ? scores : java.util.Collections.emptyList());
            gameChart.setVisibility(spark ? View.VISIBLE : View.INVISIBLE);
        }
        // Ranked players see the board's own numbers (points, rank) in the
        // dock rather than a device-local average that never matched them.
        org.json.JSONObject standing = competitiveMode != null && competitiveMode.ranked() && !isTrainingMode
                ? competitiveMode.weeklyMe(isKidsMode) : null;
        if (standing != null) {
            java.util.Locale locale = new java.util.Locale(Lang.get(this));
            int rank = standing.optInt("rank", 0);
            avg = java.text.NumberFormat.getIntegerInstance(locale).format(CompetitiveMode.entryPoints(standing));
            if (gameChartAvgUnit != null) {
                gameChartAvgUnit.setText(getString(R.string.pts_unit) + (rank > 0 ? " · #" + rank : ""));
            }
        } else if (gameChartAvgUnit != null) {
            gameChartAvgUnit.setText(R.string.chart_avg);
        }
        if (gameChartAvg != null) gameChartAvg.setText(avg);
        if (gameChartAvgUnit != null) gameChartAvgUnit.setVisibility(spark || standing != null ? View.VISIBLE : View.GONE);
        if (gameLast != null) gameLast.setText(last);
        if (gameLastUnit != null) gameLastUnit.setVisibility(spark ? View.VISIBLE : View.GONE);
        syncGameDock();
    }

    private void share(String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, getString(R.string.share)));
    }

    @Override
    protected void onDestroy() {
        cancelDraw();
        dictionaryIo.shutdownNow();
        historyGeneration++;
        if (competitiveMode != null) competitiveMode.dispose();
        if (rackInput != null) rackInput.dismissPicker();
        if (reviews != null) reviews.dispose();
        dismissGameActions();
        checkHandler.removeCallbacksAndMessages(null);
        activityHandler.removeCallbacksAndMessages(null);
        checkSeq++;
        studyDefSeq++;
        trainingDefSeq++;
        defSeq++;
        for (Dialog dialog : new Dialog[]{boardDialog, historyDialog, favoritesDialog, statsDialog, nameDialog}) {
            if (dialog != null && dialog.isShowing()) dialog.dismiss();
        }
        nameDialog = null;
        boardDialog = null;
        historyDialog = null;
        favoritesDialog = null;
        statsDialog = null;
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        navigateBack();
    }

    private void navigateBack() {
        if (gameActionPopup != null && gameActionPopup.isShowing()) {
            dismissGameActions();
        } else if (dictPop != null) {
            setDictPopOpen(false);
        } else if (tab == 1 && reviews != null && reviews.visible()) {
            if (!reviews.back()) showGameView("menu");
        } else if (tab == 1 && ((gamePlay != null && gamePlay.getVisibility() == View.VISIBLE)
                || (gameStudy != null && gameStudy.getVisibility() == View.VISIBLE))) {
            showGameView("menu");
        } else if (tab != 0) showTab(0);
        else if (!popTrail()) super.onBackPressed();
    }
}
