package digital.quebracho.lapacho.ime

import digital.quebracho.lapacho.app.MainActivity
import digital.quebracho.lapacho.app.R
import android.animation.ValueAnimator
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.app.LocaleManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import kotlin.math.hypot
import digital.quebracho.lapacho.EXTRA_IS_SENSITIVE
import digital.quebracho.lapacho.Emoji
import digital.quebracho.lapacho.EmojiGroup
import digital.quebracho.lapacho.loadEmoji
import digital.quebracho.lapacho.parseFavorites
import digital.quebracho.lapacho.toggleFavorite
import digital.quebracho.lapacho.searchEmoji
import digital.quebracho.lapacho.classify
import digital.quebracho.lapacho.currentWord
import digital.quebracho.lapacho.dictionarySignature
import digital.quebracho.lapacho.loadSkin
import digital.quebracho.lapacho.skinSignature
import digital.quebracho.lapacho.installedDictionaries
import digital.quebracho.lapacho.InstalledDict
import digital.quebracho.lapacho.keyAlternates
import digital.quebracho.lapacho.builtInRows
import digital.quebracho.lapacho.layouts
import digital.quebracho.lapacho.isMasked
import digital.quebracho.lapacho.ClipboardItem
import digital.quebracho.lapacho.HISTORY_MAX
import digital.quebracho.lapacho.FeedbackPrefs
import digital.quebracho.lapacho.History
import digital.quebracho.lapacho.KeyFeedback
import digital.quebracho.lapacho.PhoneOutput
import digital.quebracho.lapacho.TapLearning
import digital.quebracho.lapacho.TapStore
import digital.quebracho.lapacho.Sensitivity
import digital.quebracho.lapacho.isSecret
import digital.quebracho.lapacho.loadLetters
import digital.quebracho.lapacho.loadPhrases
import digital.quebracho.lapacho.loadPredictor
import uniffi.lapacho_mobile_bridge.PhraseBook
import uniffi.lapacho_mobile_bridge.WordPredictor
import digital.quebracho.lapacho.matchesQuery

/**
 * P0 spike IME. Deliberately NOT a full Gboard replacement — per the
 * "paste keyboard" positioning decided in docs/DEBATE_ARQUITECTURA_MOBILE.md
 * (§"El riesgo que este debate no menciona: nadie cambia de teclado"): the
 * primary feature is the **paste strip** (tap a history item, it commits),
 * modeled on KeePassDX's Magikeyboard. The row of letter keys below exists
 * only to satisfy the P0 spike's literal requirement ("empty IME that types
 * characters"), plus a numbers/symbols layer and shift/caps lock — no
 * autocorrect. Full typing (or dropping the
 * key rows entirely) is a P2+ decision once adoption data exists.
 *
 * Thin Kotlin shell: no classification, no encryption logic here — both
 * live in `lapacho-core`, behind uniffi (classify, [History]).
 */
class LapachoIme : InputMethodService() {

    private lateinit var repo: History
    private lateinit var pasteStrip: LinearLayout
    private lateinit var keyRows: LinearLayout
    // The skin's colours (see [onCreateInputView]); these defaults when it sets none.
    private var bgColor = KEYBOARD_BG
    private var keyColor = KEY_COLOR
    private var textColor = Color.WHITE
    private var accentColor = SHIFT_LOCKED_COLOR
    private var swipeColor = SWIPE_COLOR
    private var skinSig = 0L
    private var layer = Layer.LETTERS
    private lateinit var layerToggle: TextView
    private var shift = Shift.OFF
    private var lastShiftTapMs = 0L
    private var privateField = false
    // A password or a PIN: a tap between two keys types nothing; see [betweenKeys].
    private var passwordField = false
    // Until when the keyboard shows that a tap was refused.
    private var rejectedUntil = 0L
    // The keys it was between, lit meanwhile. Only on screen: never logged or kept.
    private var inDoubt = emptyList<View>()
    private var secretOnClipboard = false
    // Search mode: non-null while searching. The keys edit [query] instead of
    // the field, and the strip shows what in this pool matches it.
    private var searchPool: List<ClipboardItem>? = null
    // Emoji search: the keys edit [query] and the strip shows matching emoji.
    private var emojiSearch = false
    private val searching get() = searchPool != null || emojiSearch
    // Read on the first open of the emoji layer, not on the cold start path.
    private var loadedEmoji: List<EmojiGroup>? = null
    private val emoji: List<EmojiGroup>
        get() = loadedEmoji ?: loadEmoji(this).also { loadedEmoji = it }
    // The strip's clips, read when the keyboard opens and not per keystroke
    // (docs §4.4): with suggestions, the strip redraws on every key.
    private var clips: List<ClipboardItem> = emptyList()
    // ~600 KB of dictionary parsed on the first word typed, not on the cold
    // start path — the keyboard has to be on screen before that matters.
    // One per layout, built the first time it is on screen: a layout
    // suggests from its own languages only. Dropped when a word is learned,
    // so the next lookup picks it up.
    private val predictors = HashMap<Int, WordPredictor>()
    // The default phrases of a layout's languages, built like [predictors]
    // but never touched by learning: they are the same for everyone.
    private val phraseBooks = HashMap<Int, PhraseBook>()
    // The letter frequencies of a layout's languages; holds null for a layout without any.
    private val letterPriors = HashMap<Int, LetterPrior?>()
    // What ↵ does in the field on screen, null for a line break; see [enterAction].
    private var enterAction: Int? = null
    // What holding it offers; see [enterChoices].
    private var enterChoices: List<Int?> = emptyList()
    private lateinit var enterKey: TextView
    // Whether the field on screen holds prose; see [LetterPrior.fits].
    private var prose = false
    private var lexicon: List<String> = emptyList()
    // Which imported dictionaries the layouts, predictors and [longPress]
    // were built from; null until the first show, so that one always builds them.
    private var dictSig: String? = null
    // The active dictionaries grouped by their letter rows; see [layouts].
    // Only the keyboard's own QWERTY until the first show reads them.
    private var keyLayouts: List<Pair<List<String>?, List<InstalledDict>>> = listOf(null to emptyList())
    // Which of [keyLayouts] is on screen. Kept from one field to the next:
    // whoever switched to French is still writing French in the next app.
    private var layoutIndex = 0
    // One of [KEY_HEIGHTS], chosen from the ⋯ panel; read on every build of the view.
    private var keyHeightDp = KEY_HEIGHTS[1]
    // One of [KEY_GAPS], the same way.
    private var keyGapDp = KEY_GAPS[1]
    // Where on its key the last press landed, as fractions of its width and
    // height; see [meantKey].
    private var tapAt = 0.5f to 0.5f
    // Pixels between the paste strip and the top row's keys; see [STRIP_GAP_DP].
    private var stripGap = 0
    // The last tap read as another key; see [TapGuess].
    private var guess: TapGuess? = null
    // The learning mode, see [TapStore]: what it knows, read on every show,
    // and what this keyboard has added since, not written yet. The word being
    // typed is only ever in [tapWord].
    private lateinit var tapStore: TapStore
    private lateinit var feedback: KeyFeedback
    private var taps = TapLearning()
    private var learned = TapZones()
    private val tapWord = TapWord()
    // The keyboard's shape when the word in [tapWord] was typed; see [profile].
    private var tapProfile = ""
    private lateinit var learningBar: TextView
    private lateinit var spaceKey: TextView
    // Over the whole keyboard; see [showTouch].
    private lateinit var trail: TouchTrail
    // Long-press alternates: [BASE_LONG_PRESS] plus what the dictionaries
    // of the layout on screen add (ñ comes from Spanish's).
    private var longPress: Map<String, String> = BASE_LONG_PRESS
    // Set when a word is learned, shown once, gone on the next keystroke.
    private var justLearned: String? = null
    // After a swipe: the word it typed and the runners-up, offered once in the
    // strip in case the first guess was wrong. Gone on the next keystroke.
    private var swiped: Pair<String, List<String>>? = null
    // True while the space before the cursor is one a suggestion put there,
    // so a closing mark typed next can take its place: "hola ," -> "hola, ".
    private var autoSpace = false
    private val predictor: WordPredictor
        get() = predictors.getOrPut(layoutIndex) {
            val t0 = System.nanoTime()
            loadPredictor(this, lexicon, keyLayouts[layoutIndex].second).also {
                Log.i(TAG, "dictionary: ${it.size()} words in ${(System.nanoTime() - t0) / 1_000_000}ms")
            }
        }
    private val phrases: PhraseBook
        get() = phraseBooks.getOrPut(layoutIndex) { loadPhrases(this, keyLayouts[layoutIndex].second) }
    private var query = ""
    // The key under a finger that has not lifted yet; see [pressable].
    private var pendingTap: (() -> Unit)? = null
    // When the last key went down, on the MotionEvent clock; see [swipeRows].
    private var lastKeyDownAt = 0L
    // Redraws each key of the current layer for the current shift and dead
    // key, in place; see [relabel].
    private val relabels = mutableListOf<() -> Unit>()
    // The letters, digits and symbols in the rows: not ⇧, not ⌫.
    private val characterKeys = HashSet<View>()
    private var createdAtNanos: Long = 0
    private var lastCapturedId: String? = null
    private lateinit var strings: Resources

    override fun onCreate() {
        super.onCreate()
        createdAtNanos = System.nanoTime()
        // Same DB the companion writes to (app-private storage, shared by
        // both processes under this app's UID) — no IPC needed to read it.
        repo = History(applicationContext)
        tapStore = TapStore(filesDir)
        feedback = KeyFeedback(PhoneOutput(this))
    }

    /**
     * The keyboard's texts in the language picked for Lapacho in Android 13+'s
     * per-app setting. Android applies that choice to the app's activities but
     * not to this service, which kept following the phone's language.
     * ponytail: read when the keys are built, so a change shows the next time
     * Android recreates the keyboard's view, not mid-session.
     */
    private fun appResources(): Resources {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return resources
        val locales = getSystemService(LocaleManager::class.java).applicationLocales
        if (locales.isEmpty) return resources
        val config = Configuration(resources.configuration).apply { setLocales(locales) }
        return createConfigurationContext(config).resources
    }

    override fun onCreateInputView(): View {
        strings = appResources()
        skinSig = skinSignature(this)
        val skin = loadSkin(this)
        bgColor = skin?.background?.toInt() ?: KEYBOARD_BG
        keyColor = skin?.key?.toInt() ?: KEY_COLOR
        textColor = skin?.text?.toInt() ?: Color.WHITE
        accentColor = skin?.accent?.toInt() ?: SHIFT_LOCKED_COLOR
        swipeColor = skin?.accent?.let { (it.toInt() and 0xFFFFFF) or (SWIPE_COLOR and 0xFF000000.toInt()) } ?: SWIPE_COLOR
        keyHeightDp = repo.getPreference(KEY_HEIGHT_KEY)?.toFloatOrNull() ?: KEY_HEIGHTS[1]
        keyGapDp = repo.getPreference(KEY_GAP_KEY)?.toFloatOrNull() ?: KEY_GAPS[1]
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        // Not one of the skin's blocks: no skin can hide that the mode is on.
        learningBar = TextView(this).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, LEARNING_TEXT_DP)
            setOnClickListener {
                startActivity(
                    Intent(this@LapachoIme, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(MainActivity.EXTRA_TAPS, true),
                )
            }
        }
        trail = TouchTrail(root, swipeColor, dp(TouchTrail.RADIUS_DP))
        root.addView(learningBar)
        showLearning()
        pasteStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        keyRows = swipeRows()
        // Every block is built, so the code that updates one never checks;
        // the skin decides which are shown, top to bottom.
        val blocks = mapOf(
            "strip" to HorizontalScrollView(this).apply { addView(pasteStrip) },
            "keys" to keyRows,
            "actions" to buildActionRow(),
        )
        val order = skin?.keyboard ?: listOf("strip", "keys", "actions")
        for (name in order) root.addView(blocks.getValue(name))
        val stripOverKeys = "strip" in order && order.indexOf("keys") == order.indexOf("strip") + 1
        stripGap = if (stripOverKeys) dp(STRIP_GAP_DP).toInt() else 0
        applyLayout()
        // Targeting API 35 draws edge-to-edge: without this the navigation
        // bar's buttons land on top of the bottom key row.
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            v.setPadding(0, 0, 0, insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
            insets
        }
        // Android sends them once, to the first view: one built later, by ↕ or
        // a new skin, has to ask.
        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = ViewCompat.requestApplyInsets(v)
            override fun onViewDetachedFromWindow(v: View) {}
        })

        val coldStartMs = (System.nanoTime() - createdAtNanos) / 1_000_000
        Log.i(TAG, "cold start to input view: ${coldStartMs}ms")
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A skin imported or removed in the companion since the view was built.
        if (skinSignature(this) != skinSig) setInputView(onCreateInputView())
        autoSpace = false
        feedback.prefs = FeedbackPrefs.read(repo::getPreference)
        // Re-read top-N every time the keyboard becomes visible (docs §4.4:
        // "load from storage when the IME/app becomes active", not on every
        // keystroke). This is also the read half of the P0 exit criterion:
        // after a Force Stop of either process, this must still show the
        // last items the companion saved.
        // Asked only of a field that was private: it is a call to the app.
        val sameField = info != null && privateField &&
            staysPrivate(privateField, restarting, sameView = info.fieldId > 0, hasText = hasText(info))
        privateField = info != null && (sameField || isPrivateField(info.inputType, info.imeOptions))
        enterAction = info?.let { enterAction(it.inputType, it.imeOptions) }
        enterChoices = info?.let { enterChoices(it.inputType, it.imeOptions) }.orEmpty()
        showEnter()
        prose = info != null && LetterPrior.fits(info.inputType)
        passwordField = info != null && (sameField && passwordField || isPasswordField(info.inputType))
        loadTaps()
        // A dictionary imported or removed in the companion since the last
        // show: new words, and possibly new keys to hold. Before the layer
        // is drawn below, so the hints are the new ones.
        val sig = dictionarySignature(this)
        if (sig != dictSig) {
            dictSig = sig
            predictors.clear()
            phraseBooks.clear()
            letterPriors.clear()
            keyLayouts = layouts(installedDictionaries(this)) { it.header }
            // The same rows may have moved, or gone: start from the first.
            layoutIndex = 0
            applyLayout()
        }
        // Every session starts on the layer the field asks for — numbers for
        // an amount, a PIN, a phone or a date; letters for everything else —
        // with no shift pending. Where the last app left the keyboard is not
        // a preference: opening on the symbols layer in a chat is just wrong,
        // and so is a caps lock the user set somewhere else an hour ago.
        //
        // Only a new session, though. Some apps restart the input on every
        // change to the field (a field that reformats what is typed, a
        // search box that re-queries), and Android reports that as
        // `restarting` on the same field: resetting there threw the user
        // back to the letters after every digit typed on the numbers layer.
        if (!restarting || privateField) {
            // Also when the same field turns private: nothing about the
            // text from before stays around in a password.
            guess = null
            tapWord.clear()
        }
        if (!restarting) {
            shift = Shift.OFF
            if (::layerToggle.isInitialized) setLayer(initialLayer(info?.inputType ?: 0))
        }
        val clip = readClip()
        val secret = clip != null && clip.sensitivity.isSecret()
        if (clip != null && !secret && !privateField) capture(clip.text)
        secretOnClipboard = clip != null && (secret || privateField)
        searchPool = null
        emojiSearch = false
        // The companion can forget a word while the keyboard is not on
        // screen, and the dictionary in memory would not know. Reading a
        // handful of rows is cheaper than rebuilding it blindly.
        val stored = repo.lexicon()
        if (stored != lexicon) {
            lexicon = stored
            predictors.clear()
        }
        val t0 = System.nanoTime()
        clips = repo.recent(TOP_N)
        Log.i(TAG, "recent($TOP_N) took ${(System.nanoTime() - t0) / 1_000_000}ms, ${clips.size} items")
        refreshStrip()
    }

    /** Whether the field has text on either side of the cursor; an app that does not answer counts as yes. */
    private fun hasText(info: EditorInfo): Boolean {
        if (info.initialSelStart > 0 || info.initialSelEnd > 0) return true
        val ic = currentInputConnection ?: return true
        return ic.getTextBeforeCursor(1, 0)?.isEmpty() != true || ic.getTextAfterCursor(1, 0)?.isEmpty() != true
    }

    override fun onDestroy() {
        feedback.prefs = FeedbackPrefs(vibrate = false, sound = false) // lets go of the sound
        super.onDestroy()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        // Don't keep decrypted items around once the keyboard is gone.
        searchPool = null
        emojiSearch = false
        clips = emptyList()
        saveTaps()
        super.onFinishInputView(finishingInput)
    }

    /** The learning mode as the app left it: turned on, paused, deleted, or over. */
    private fun loadTaps() {
        // Learning is a help: a full disk must not take the keyboard down.
        val now = runCatching { tapStore.load() }.getOrElse { e ->
            Log.w(TAG, "could not read the tap zones", e)
            TapLearning()
        }
        // Another week, or none: what was learned in the last one is not its.
        if (now.until != taps.until) learned = TapZones()
        taps = now
        showLearning()
    }

    /**
     * Written when the keyboard goes away, and only [SAVE_TAPS] taps at a
     * time: two copies of the file a word apart would spell its letters.
     */
    private fun saveTaps() {
        leaveWord()
        if (learned.count() < SAVE_TAPS) return
        runCatching { tapStore.merge(taps.until, learned) }.onFailure { e ->
            Log.w(TAG, "could not save the tap zones", e)
        }
        learned = TapZones()
    }

    private fun learning() = taps.learnsIn(privateField, System.currentTimeMillis())

    /** The bar over the keyboard while the mode runs; it says so too when a private field or the user pauses it. */
    private fun showLearning() {
        val running = taps.isRunning(System.currentTimeMillis())
        learningBar.visibility = if (running) View.VISIBLE else View.GONE
        val on = learning()
        learningBar.text = strings.getString(if (on) R.string.taps_bar_on else R.string.taps_bar_paused)
        learningBar.setBackgroundColor(if (on) LEARNING_COLOR else KEY_COLOR)
    }

    /** The word before the cursor just ended: its taps count if it is a word the keyboard knows. */
    private fun learnWord(next: Char) {
        if (!learning()) return tapWord.clear()
        tapProfile = profile()
        tapWord.finished(currentInputConnection?.getTextBeforeCursor(WORD_LOOKBEHIND, 0)?.toString().orEmpty(), next, predictor::knows)
    }

    /** No going back into the last word: what it teaches counts, and the rest is forgotten. */
    private fun leaveWord() {
        guess = null
        learned.add(tapProfile, tapWord.settle())
        tapWord.clear()
    }

    /** The keyboard's shape: how the phone is held, and its letter rows. */
    private fun profile(): String {
        val side = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return (if (side) "L:" else "P:") + letterRows().joinToString("/") { it.joinToString("") }
    }

    private class Clip(val text: String, val sensitivity: Sensitivity)

    private fun readClip(): Clip? {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip?.takeIf { it.itemCount > 0 } ?: return null
        val text = clip.getItemAt(0).coerceToText(this)?.toString().orEmpty()
        if (text.isBlank()) return null
        // ClipDescription.EXTRA_IS_SENSITIVE is API 33; the key is a plain
        // string, so reading it needs no version gate (older apps never set it).
        // Password managers set it; a password copied from anywhere else is
        // caught by lapacho-core's classifier instead.
        val flagged = clip.description.extras?.getBoolean(EXTRA_IS_SENSITIVE) == true
        return Clip(text, if (flagged) Sensitivity.SECRET else classify(text))
    }

    /**
     * Stores what is on the system clipboard, if it is new.
     *
     * This is the only place Android allows it: since Android 10 the clipboard
     * is off limits to background apps, and the active IME is the one
     * sanctioned reader while it holds focus — the same reason KeePassDX's
     * Magikeyboard captures from here. So on mobile, capture is tied to
     * showing the keyboard; there is no always-on monitor like the desktop's.
     *
     * Credentials and secrets are never stored — whether the source app
     * flagged the clip (password managers do, Android 13+) or lapacho-core's
     * classifier recognized it — and a copied password must not outlive the
     * clipboard in our history. Neither is anything read while a private field
     * has focus. Both can still be pasted from the clipboard itself, see
     * [refreshPasteStrip].
     *
     * ponytail: what is stored goes in as `All` with no TTL (see [History]);
     * the phone has no persistence levels yet.
     */
    private fun capture(raw: String) {
        val id = repo.contentId(raw)
        // Seeing the same clip again on every keyboard show is not a re-copy:
        // skipping it keeps the item's timestamp at when it was really copied.
        if (id == lastCapturedId) return
        lastCapturedId = id

        repo.save(raw)
        Log.i(TAG, "captured clipboard item ${id.take(8)}… (${raw.length} chars)")
    }

    /**
     * [secretOnClipboard]: the clipboard holds something we won't store or
     * show (a sensitive clip, or anything while a private field has focus).
     * It gets a masked chip that pastes the clipboard as it is at tap time, so
     * a copied password can still go into a password field without ever
     * entering the history.
     */
    private val stripRefresh = Runnable { refreshStrip() }

    /**
     * The strip after a keystroke: a moment later, and once per burst. The
     * letter is committed straight away; the strip asks the app for the text
     * before the cursor and looks it up, and doing that between two fast
     * keys is what made the next one feel late.
     */
    private fun refreshStripSoon() {
        pasteStrip.removeCallbacks(stripRefresh)
        pasteStrip.postDelayed(stripRefresh, STRIP_DEBOUNCE_MS)
    }

    /**
     * A refused tap has to be seen: vibration can be off, and a letter
     * missing behind the dots cannot. The keys it was between light up, and
     * the strip says why, for [REJECTED_MS] or until the next key is typed.
     */
    private fun showRejected(): Boolean {
        val left = rejectedUntil - SystemClock.uptimeMillis()
        val show = passwordField && left > 0
        if (show) {
            pasteStrip.addView(pasteButton(strings.getString(R.string.tap_rejected)) {})
            pasteStrip.postDelayed(stripRefresh, left)
        } else if (inDoubt.isNotEmpty()) {
            inDoubt.forEach { paint(it, keyColor) }
            inDoubt = emptyList()
            // ⇧ has colours of its own.
            relabel()
        }
        return show
    }

    /** The tap at [x], [y] of [key] was refused: light every key it was between. */
    private fun reject(key: View, x: Float, y: Float) {
        feedback.rejected()
        rejectedUntil = 0
        showRejected() // the ones of a refusal just before go out
        val root = learningBar.parent as ViewGroup
        val at = Rect()
        val views = (0 until keyRows.childCount).map { keyRows.getChildAt(it) to gapOver(it) } + (enterKey.parent as View to 0)
        val keys = views.flatMap { (row, gap) ->
            (row as? ViewGroup)?.children?.filter { it.isShown }?.map { k ->
                at.set(0, 0, k.width, k.height)
                root.offsetDescendantRectToMyCoords(k, at)
                k to KeyBox(' ', at.left.toFloat(), at.top.toFloat() + gap, at.width().toFloat(), at.height().toFloat() - gap, gap.toFloat())
            }?.toList().orEmpty()
        }
        val landed = keys.first { it.first === key }.second
        inDoubt = inDoubt(landed.left + x, landed.top - landed.above + y, landed, keys.map { it.second }).map { keys[it].first }
        inDoubt.forEach { paint(it, LEARNING_COLOR, dp(2f).toInt()) }
        rejectedUntil = SystemClock.uptimeMillis() + REJECTED_MS
        refreshStrip()
    }

    /** [border]: in the colour of the letters, which every skin keeps apart from its keys. */
    private fun paint(key: View, color: Int, border: Int = 0) {
        (((key.background as RippleDrawable).getDrawable(0) as InsetDrawable).drawable as GradientDrawable).apply {
            setColor(color)
            setStroke(border, textColor)
        }
    }

    private fun refreshStrip() {
        pasteStrip.removeCallbacks(stripRefresh)
        pasteStrip.removeAllViews()
        if (showRejected()) return
        // Learning is otherwise invisible: the word stays where it was and the
        // strip goes back to the clips, so the only way to tell it worked was
        // to type the word's first letters again — and the word itself is
        // never suggested back, because there is nothing left to complete.
        justLearned?.let { word ->
            justLearned = null
            pasteStrip.addView(pasteButton(strings.getString(R.string.learned_chip, word)) {})
            return
        }
        swiped?.let { (typed, others) ->
            swiped = null
            for (other in others) pasteStrip.addView(pasteButton(other) { replaceSwiped(typed, other) })
            return
        }
        searchPool?.let { showSearch(it); return }
        if (emojiSearch) { showEmojiSearch(); return }
        // While a word is being typed the strip belongs to the suggestions;
        // finish the word and the clips come back. One row, three jobs — the
        // alternative is a keyboard one row taller for everyone.
        if (!privateField && showSuggestions()) return
        if (!privateField) showPhrases()
        showClips()
    }

    /**
     * What usually follows the words just typed ("buen " → día), ahead of the
     * clips in the same row: the 🔍 and the clips are a swipe away. Nothing
     * while a word is being typed (the suggestions have the strip then), after
     * a full stop, or in a private field.
     */
    private fun showPhrases() {
        val before = currentInputConnection?.getTextBeforeCursor(PHRASE_LOOKBEHIND, 0) ?: return
        for (phrase in phrases.next(before.toString(), SUGGESTIONS.toUInt())) {
            pasteStrip.addView(pasteButton(phrase) { commitPhrase(phrase) })
        }
    }

    /** Types [phrase] and a space, and offers what comes after it in turn. */
    private fun commitPhrase(phrase: String) {
        leaveWord()
        commitText("$phrase ")
        autoSpace = true
        refreshStrip()
    }

    /**
     * The strip while a word is being typed: corrections if it looks
     * misspelled, what the dictionary can complete, and an offer to learn the
     * word if the dictionary has nothing to say about it. Returns whether it
     * took the strip over.
     *
     * A correction is only ever offered, never applied: it goes first in the
     * strip and the user taps it or types on. An autocorrect that rewrites
     * the word on space is the keyboard deciding for the user.
     *
     * Corrections are looked for only when nothing completes the word. While
     * completions exist the word may simply be unfinished — `gra` is in the
     * corpus and one edit from far commoner words, and offering those would
     * push aside `gracias`. The corpus's own typos (`qeu`) complete to
     * nothing, so they still get here, and the engine corrects a known word
     * only towards a far more common one. It also keeps the scan off most
     * keystrokes.
     *
     * Nothing is looked up until [MIN_PREFIX] letters: a single letter matches
     * most of the dictionary, and hiding the clips on the first keystroke of
     * every word costs more than the suggestion is worth.
     */
    private fun showSuggestions(): Boolean {
        val word = currentWord(currentInputConnection?.getTextBeforeCursor(WORD_LOOKBEHIND, 0))
        if (word.length < MIN_PREFIX) return false
        val hits = predictor.suggest(word, SUGGESTIONS.toUInt())
        val fixes = if (hits.isEmpty()) predictor.correct(word, SUGGESTIONS.toUInt()) else emptyList()
        for (hit in (fixes + hits).distinct().take(SUGGESTIONS)) {
            pasteStrip.addView(pasteButton(hit) { commitSuggestion(hit) })
        }
        if (hits.isEmpty() && isLearnable(word)) {
            pasteStrip.addView(learnableChip(word))
            return true
        }
        return hits.isNotEmpty() || fixes.isNotEmpty()
    }

    /**
     * Whether to offer to learn [word]. Only when the dictionary leads
     * nowhere — while a normal word is being typed there are always
     * completions, so the offer stays out of the way — and never for
     * something the classifier reads as a secret: a learned word comes back
     * as a suggestion, and a password must not.
     */
    private fun isLearnable(word: String): Boolean =
        word.length >= MIN_LEARN && !predictor.knows(word) && !classify(word).isSecret()

    /**
     * The word as typed, with a mark saying there is something under a long
     * press. Tapping it just finishes the word; holding it offers to learn it.
     *
     * The system's 500 ms here, not the keys' 280: adding a word to a
     * permanent list should take a press nobody makes by accident.
     */
    private fun learnableChip(word: String): Button =
        pasteButton(word) {}.apply {
            text = labelWithHint(word, LEARN_HINT)
            holdToOpen(
                this,
                LEARN_PRESS_MS,
                onHold = { offerToLearn(this, word) },
                onTap = { commitSuggestion(word) },
            )
        }

    /** The confirmation: one more deliberate tap, and only then is it stored. */
    private fun offerToLearn(anchor: View, word: String) {
        // Below the chip, over the top key row — inside the keyboard's own
        // window. Above it would hang over the app, which is a place some
        // devices refuse to draw an IME's popup.
        popupNear(anchor, 0) { row, popup ->
            row.addView(
                pasteButton(strings.getString(R.string.learn_chip, word)) {
                    repo.learn(word)
                    // Rebuilt on the next lookup, with the new word in it.
                    lexicon = lexicon + word
                    predictors.clear()
                    justLearned = word
                    popup.dismiss()
                    refreshStrip()
                },
            )
        }
    }

    /** Replaces the word being typed with [word], plus the space after it. */
    private fun commitSuggestion(word: String) {
        val before = currentInputConnection?.getTextBeforeCursor(WORD_LOOKBEHIND, 0)?.toString().orEmpty()
        val typed = currentWord(before)
        guess = null
        if (learning()) {
            tapProfile = profile()
            tapWord.replaced(before, word, predictor::knows)
        }
        currentInputConnection?.deleteSurroundingText(typed.length, 0)
        commitText("$word ")
        autoSpace = true
        refreshStrip()
    }

    private fun showClips() {
        if (secretOnClipboard) {
            pasteStrip.addView(pasteButton("🔑 ••••••") { readClip()?.let { commitText(it.text) } })
        }
        // In a password field or an incognito session the history stays
        // hidden: nothing we show there should be visible over a secret.
        if (privateField) {
            pasteStrip.addView(pasteButton(strings.getString(R.string.private_field)) {})
            return
        }
        if (clips.isEmpty()) {
            if (secretOnClipboard) return
            pasteStrip.addView(pasteButton(strings.getString(R.string.no_clips)) {})
            return
        }
        pasteStrip.addView(pasteButton("🔍") { startSearch() })
        for (item in clips) {
            pasteStrip.addView(clipChip(item))
        }
    }

    // Masked items are left out of the pool: matching against them would let
    // typing part of an old password reveal that it is stored.
    /**
     * A clip in the strip: a tap pastes it, holding it opens it in the app on
     * its plugins — the form there needs keys, and this keyboard is the keys.
     * Not for a masked clip: see the app's long press.
     */
    private fun clipChip(item: ClipboardItem): Button {
        if (item.isMasked()) return pasteButton(previewLabel(item)) { commitRaw(item) }
        return pasteButton(previewLabel(item)) {}.apply {
            holdToOpen(this, LEARN_PRESS_MS, onHold = { openPlugins(item) }, onTap = { commitRaw(item) })
        }
    }

    /**
     * Lapacho Voice, a separate app: Android lets only the app on screen use
     * the microphone, and this keyboard has no permission for it. Voice opens
     * its window over this app, puts the text on the clipboard, and closes;
     * when the keyboard shows again it offers the text like any copied clip.
     */
    private fun voiceIntent() = Intent(VOICE_ACTION)

    private fun dictate() {
        startActivity(voiceIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openPlugins(item: ClipboardItem) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_PLUGIN_ITEM, item.id),
        )
    }

    private fun startSearch() {
        searchPool = repo.recent(HISTORY_MAX).filterNot { it.isMasked() }
        query = ""
        refreshStrip()
    }

    private fun stopSearch() {
        searchPool = null
        query = ""
        refreshStrip()
    }

    private fun searchHits(pool: List<ClipboardItem>): List<ClipboardItem> =
        pool.filter { matchesQuery(it.displayContent, query) }.take(TOP_N)

    private fun showSearch(pool: List<ClipboardItem>) {
        pasteStrip.addView(pasteButton("✕") { stopSearch() })
        pasteStrip.addView(pasteButton("🔍 $query▏") {})
        val hits = searchHits(pool)
        if (hits.isEmpty()) pasteStrip.addView(pasteButton(strings.getString(R.string.no_results)) {})
        for (item in hits) {
            pasteStrip.addView(pasteButton(previewLabel(item)) { commitRaw(item); stopSearch() })
        }
    }

    /**
     * Emoji search types into [query] with the letter keys; the strip shows
     * what matches, by name or keyword in Spanish or English. A tapped emoji
     * goes into the field and the search stays open, for a second one.
     */
    private fun startEmojiSearch() {
        emojiSearch = true
        query = ""
        setLayer(Layer.LETTERS)
        refreshStrip()
    }

    private fun stopEmojiSearch() {
        emojiSearch = false
        query = ""
        refreshStrip()
    }

    private fun showEmojiSearch() {
        pasteStrip.addView(pasteButton("✕") { stopEmojiSearch() })
        pasteStrip.addView(pasteButton("🔍 $query▏") {})
        if (query.isBlank()) return
        val hits = searchEmoji(emoji, query, EMOJI_HITS)
        if (hits.isEmpty()) pasteStrip.addView(pasteButton(strings.getString(R.string.no_results)) {})
        for (e in hits) pasteStrip.addView(pasteButton(e.glyph) { commitText(e.glyph) })
    }

    /** Where every key's text goes: the search query while searching, else the field. */
    private fun output(text: String) {
        if (!searching) {
            // Anything but a letter ends the word.
            if (text.singleOrNull()?.isLetter() != true) {
                // An emoji is more than one: any symbol will do for it.
                learnWord(text.singleOrNull() ?: '#')
            }
            val swap = autoSpace && text in CLOSING_MARKS &&
                currentInputConnection?.getTextBeforeCursor(1, 0) == " "
            if (swap) currentInputConnection?.deleteSurroundingText(1, 0)
            commitText(if (swap) "$text " else text)
            // Kept after a swap, so "?" then "!" still lands as "hola?! ".
            autoSpace = swap
            refreshStripSoon()
            return
        }
        query += text
        refreshStripSoon()
    }

    private fun backspace() {
        if (!searching) {
            autoSpace = false
            if (guess != null || learning()) {
                val before = currentInputConnection?.getTextBeforeCursor(WORD_LOOKBEHIND, 0)?.toString().orEmpty()
                guess?.onDelete(before)
                if (learning()) tapWord.deleted(before.lastOrNull())
            }
            currentInputConnection?.deleteSurroundingText(1, 0)
            refreshStripSoon()
            return
        }
        query = query.dropLast(1)
        refreshStripSoon()
    }

    /** Held backspace: the word before the cursor, and the spaces after it. */
    private fun backspaceWord() {
        if (!searching) {
            autoSpace = false
            val ic = currentInputConnection ?: return
            val before = ic.getTextBeforeCursor(WORD_LOOKBEHIND, 0) ?: ""
            val length = wordDeleteLength(before)
            guess = null
            if (learning()) before.takeLast(length).reversed().forEach { tapWord.deleted(it) }
            ic.deleteSurroundingText(length, 0)
            refreshStrip()
            return
        }
        query = query.dropLast(wordDeleteLength(query))
        refreshStrip()
    }

    /** Enter: what the field asks for (search, send…), else a new line; while searching our own clips, paste the first match. */
    private fun enter() {
        if (emojiSearch) {
            if (query.isNotBlank()) searchEmoji(emoji, query, 1).firstOrNull()?.let { commitText(it.glyph) }
            stopEmojiSearch()
            return
        }
        val pool = searchPool
        if (pool == null) {
            autoSpace = false
            learnWord('\n')
            val action = enterAction
            if (action == null) commitText("\n") else currentInputConnection?.performEditorAction(action)
            refreshStrip()
            return
        }
        searchHits(pool).firstOrNull()?.let { commitRaw(it) }
        stopSearch()
    }

    private fun commitRaw(item: ClipboardItem) {
        // Paste = commit the RAW content, intact — same rule as desktop's
        // copy_item: masking is a display-only concern, never applied to
        // what actually gets typed.
        leaveWord()
        repo.raw(item)?.let(::commitText)
    }

    private fun commitText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun previewLabel(item: ClipboardItem): String {
        if (item.isMasked()) return "🔑 ••••••"
        val oneLine = item.displayContent.replace('\n', ' ').trim()
        return if (oneLine.length > LABEL_MAX) oneLine.take(LABEL_MAX - 1) + "…" else oneLine.ifEmpty { strings.getString(R.string.empty_clip) }
    }

    private fun pasteButton(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            // The sound is ours to play, or not: see [KeyFeedback].
            isSoundEffectsEnabled = false
            setOnClickListener { flushPendingTap(); feedback.press(); onClick() }
        }

    /**
     * A key that stays readable under any display zoom or font scale. Not a
     * [Button]: each vendor styles those differently (min width, padding,
     * insets, `ellipsize=end`) and on a phone with display zoom the glyph was
     * squeezed out and drawn as "…". A plain TextView has none of that; the
     * label is sized in dp, not sp, so the system font scale doesn't grow it
     * past the key — the same choice Gboard makes.
     */
    private fun keyButton(
        label: String,
        weight: Float,
        alternates: String? = null,
        color: Int = keyColor,
        gap: Int = 0,
        between: Float = keyGapDp,
        onClick: () -> Unit,
    ): TextView =
        TextView(this).apply {
            text = if (alternates == null) label else labelWithHint(label, alternates)
            gravity = Gravity.CENTER
            maxLines = 1
            setTextColor(textColor)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, KEY_TEXT_DP)
            drawKey(this, color, gap, between)
            isClickable = true
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp).toInt() + 2 * dp(KEY_GAPS[0] / 2).toInt() + gap, weight)
            if (alternates == null) {
                pressable(this, onClick)
                return@apply
            }
            holdToOpen(this, LONG_PRESS_MS, onHold = { showAlternates(this, alternates) }, onTap = onClick)
        }

    /**
     * The gap between keys is drawn, not a margin: a margin is a strip
     * no key owns, and a fast tap that landed there typed nothing.
     * [gap], the same way, is over the key and part of it. A wider
     * gap [between] keys makes the drawn key smaller, never its cell.
     */
    private fun drawKey(key: View, color: Int, gap: Int, between: Float) {
        val m = dp(between / 2).toInt()
        key.background = RippleDrawable(
            ColorStateList.valueOf(Color.GRAY),
            InsetDrawable(GradientDrawable().apply { setColor(color); cornerRadius = dp(KEY_RADIUS_DP) }, m, m + gap, m, m),
            null,
        )
        // Centres the letter on the key as drawn.
        key.setPadding(0, gap, 0, 0)
    }

    /**
     * Types [onTap] when the finger lifts — or as soon as another key goes
     * down, whichever comes first. Fast typing rolls: the next finger lands
     * before the last one lifts, so "down, up, down, up" is really "down,
     * down, up, up", one gesture for a whole word. The key a new finger
     * lands on is never a hold of the previous one, and typing the previous
     * one there keeps the letters in the order they were pressed.
     *
     * Not `setOnClickListener`: a click needs the finger to lift inside the
     * key and knows nothing of the other keys, which is how a rolled key got
     * dropped. The click listener stays for TalkBack and switch access,
     * which never touch.
     */
    private fun pressable(key: View, onTap: () -> Unit, onDown: () -> Unit = {}, onUp: () -> Unit = {}) {
        // Where this key was pressed, on the keyboard; see [showTouch].
        var pressedAt: PointF? = null
        key.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                // A second finger on the same key ("ll" with both thumbs) is a
                // pointer-down, not a down.
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                    flushPendingTap()
                    if (passwordField && fallsBetween(v, event.getX(event.actionIndex), event.getY(event.actionIndex))) {
                        reject(v, event.getX(event.actionIndex), event.getY(event.actionIndex))
                        return@setOnTouchListener true
                    }
                    if (rejectedUntil > 0) {
                        // Not at once: a key typed in the same burst must not hide it.
                        rejectedUntil = minOf(rejectedUntil, SystemClock.uptimeMillis() + REJECTED_MIN_MS)
                        refreshStripSoon()
                    }
                    // After the flush: a rolled key before this one reads its own.
                    tapAt = event.getX(event.actionIndex) / v.width to event.getY(event.actionIndex) / v.height
                    pressedAt = onKeyboard(v, event.getX(event.actionIndex), event.getY(event.actionIndex))
                    v.drawableHotspotChanged(event.x, event.y)
                    v.isPressed = true
                    feedback.press()
                    pendingTap = onTap
                    lastKeyDownAt = event.eventTime
                    onDown()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    onUp()
                    if (pendingTap === onTap) {
                        if (event.actionMasked == MotionEvent.ACTION_UP) flushPendingTap() else pendingTap = null
                    }
                    // After the letter, never before it.
                    if (event.actionMasked == MotionEvent.ACTION_UP) pressedAt?.let(::showTouch)
                    pressedAt = null
                }
            }
            true
        }
        key.setOnClickListener { onTap() }
    }

    /** The point [x], [y] of [key] on the whole keyboard, or null if it is not one of its keys: a chip, a popup. */
    private fun onKeyboard(key: View, x: Float, y: Float): PointF? {
        if (key.parent !== enterKey.parent && key.parent?.parent !== keyRows) return null
        val at = Rect()
        (learningBar.parent as ViewGroup).offsetDescendantRectToMyCoords(key, at)
        return PointF(at.left + x, at.top + y)
    }

    /**
     * The drop goes where the finger came down, not where it left: that is
     * the point [typeMeant] reads, and a fast thumb slides as it lifts.
     */
    private fun showTouch(at: PointF) {
        if (TouchTrail.shows(feedback.prefs.trail, privateField, ValueAnimator.areAnimatorsEnabled())) trail.show(at.x, at.y)
    }

    /**
     * The tap on [landed] typed [meant]: that is the key to light. The one
     * under the finger had to light on the way down, before the letter was
     * decided; left to fade, it shows a mistake nobody made.
     */
    private fun lightInstead(landed: Char, meant: Char) {
        fun keyOf(c: Char) = characterKeys.firstOrNull { it.tag == c }
        keyOf(landed)?.apply {
            isPressed = false
            // A new one: nothing else stops a ripple halfway since Android 12.
            drawKey(this, keyColor, gap = paddingTop, between = keyGapDp)
        }
        val typed = (if (meant == ' ') spaceKey else keyOf(meant)) ?: return
        typed.isPressed = true
        typed.postDelayed({ typed.isPressed = false }, LIGHT_MS)
    }

    /** Whether a touch on [key], a letter, digit or symbol of the rows, is too close to the next key to tell. */
    private fun fallsBetween(key: View, x: Float, y: Float): Boolean {
        val row = key.parent as? ViewGroup ?: return false
        val r = keyRows.indexOfChild(row)
        if (r < 0 || key !in characterKeys) return false
        val k = row.indexOfChild(key)
        val gap = gapOver(r)
        return betweenKeys(x / key.width, (y - gap) / (key.height - gap), left = k > 0, right = k < row.childCount - 1, above = r > 0)
    }

    private fun flushPendingTap() {
        val tap = pendingTap ?: return
        pendingTap = null
        tap()
    }

    /**
     * A press held for [delayMs] runs [onHold]; a shorter one runs [onTap].
     *
     * Deliberately not `setOnLongClickListener`. That one waits for the
     * system's touch-and-hold delay, which is 500 ms by default but is a
     * per-device accessibility setting the user can raise — a keyboard whose
     * ñ needs a press as long as the phone was told to wait is a keyboard
     * that does not work on that phone. It also loses the gesture to any
     * scrolling parent the moment a finger drifts, which is what the paste
     * strip is.
     *
     * It vibrates when it fires, so the hold is felt before anything is seen.
     * While [holds] says no, a long press is only a slow tap.
     */
    private fun holdToOpen(key: TextView, delayMs: Long, onHold: () -> Unit, onTap: () -> Unit, holds: () -> Boolean = { true }) {
        val open = Runnable {
            // The hold is the press: the release types nothing.
            pendingTap = null
            feedback.buzz()
            onHold()
        }
        pressable(
            key,
            // Also what another key going down runs: a rolled key is a tap.
            onTap = { key.removeCallbacks(open); onTap() },
            onDown = {
                // The strip scrolls; a hold on one of its chips is not a
                // swipe and the scroll view must keep its hands off it.
                key.parent?.requestDisallowInterceptTouchEvent(true)
                if (holds()) key.postDelayed(open, delayMs)
            },
            onUp = { key.removeCallbacks(open) },
        )
    }

    /**
     * A tap runs [onTap]; a hold runs [onRepeat] after a pause and then every
     * [REPEAT_EVERY_MS] until the finger lifts — a backspace that deletes one
     * character per tap and nothing on a long press is the thing people notice
     * first about a keyboard that is not finished.
     *
     * Each repeat vibrates, so the steps are felt and the finger can lift
     * between two of them.
     */
    private fun holdToRepeat(key: TextView, onTap: () -> Unit, onRepeat: () -> Unit) {
        lateinit var again: Runnable
        again = Runnable {
            // Repeating is the press: the release deletes nothing more.
            pendingTap = null
            feedback.buzz()
            onRepeat()
            key.postDelayed(again, REPEAT_EVERY_MS)
        }
        pressable(
            key,
            onTap = { key.removeCallbacks(again); onTap() },
            onDown = { key.postDelayed(again, REPEAT_AFTER_MS) },
            onUp = { key.removeCallbacks(again) },
        )
    }

    /**
     * The alternates of a long-pressed key, as a row floating above it —
     * what a phone keyboard does for the characters that don't fit on it.
     * Always a row to choose from, even for a single alternate: a long press
     * that types straight into the field gives no chance to see what it is
     * about to type, or to back out.
     *
     * It closes when one is picked, when a touch lands outside it, or on its
     * own after [ALTERNATES_TIMEOUT_MS] — a popup left open over the keys
     * would swallow the next keystroke.
     *
     * ponytail: one flat row, no repositioning near the screen edge; the keys
     * with alternates today sit mid-row.
     */
    private fun showAlternates(anchor: View, alternates: String) =
        popupKeys(anchor, alternates.map { c -> (if (shift != Shift.OFF) c.uppercase() else c.toString()).let { k -> k to { type(k) } } })

    /**
     * The keys that left the bottom row to make the space bar wider, opened
     * by holding ⋯ (whose tap is a comma). 🌐 only with two layouts or more;
     * 🎤 only with Lapacho Voice installed, and never where a password goes:
     * dictating one would put it on the clipboard. Both decided on every
     * open, so they are never stale.
     */
    private fun showMore(anchor: View) = popupKeys(
        anchor,
        buildList {
            add("↶" to ::undo)
            add("☺" to { toggleLayer(Layer.EMOJI) })
            if (keyLayouts.size > 1) add("🌐" to ::nextLayout)
            if (!privateField && voiceIntent().resolveActivity(packageManager) != null) add("🎤" to ::dictate)
            add("↕" to ::nextKeyHeight)
            add("↔" to ::nextKeyGap)
        },
    )

    /**
     * Everything ↵ can do in this field, by holding it. Lifting the finger
     * does nothing: a long press never sends a message by itself.
     */
    private fun showEnterChoices() = popupKeys(
        enterKey,
        enterChoices.map { action ->
            enterLabel(action) to {
                autoSpace = false
                learnWord('\n')
                if (action == null) commitText("\n") else perform(action)
                refreshStrip()
            }
        },
    )

    /** The field's own action, or Tab to move through a web page, which never says it can be asked to. */
    private fun perform(action: Int) {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val back = action == EditorInfo.IME_ACTION_PREVIOUS
        val declared = info.imeOptions and EditorInfo.IME_MASK_ACTION == action
        if (declared || !isWeb(info.inputType) || !back && action != EditorInfo.IME_ACTION_NEXT) {
            ic.performEditorAction(action)
            return
        }
        val meta = if (back) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        val t = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB, 0, meta))
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB, 0, meta))
    }

    /**
     * ↶: Ctrl+Z to the app, the undo its own field keeps — a TextView or a
     * browser undoes what was typed, pasted or deleted, ours included. A
     * field without an undo ignores it.
     *
     * ponytail: no undo stack of our own; one would only know our keys.
     */
    private fun undo() {
        val ic = currentInputConnection ?: return
        val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        val t = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_Z, 0, meta))
        ic.sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, meta))
        refreshStripSoon()
    }

    /** ↕: the next key height, round, kept for every app and redrawn now. */
    private fun nextKeyHeight() {
        repo.setPreference(KEY_HEIGHT_KEY, nextStep(KEY_HEIGHTS, keyHeightDp).toString())
        redrawKeys()
    }

    /** ↔: the next gap between the drawn keys, the same way. */
    private fun nextKeyGap() {
        repo.setPreference(KEY_GAP_KEY, nextStep(KEY_GAPS, keyGapDp).toString())
        redrawKeys()
    }

    private fun redrawKeys() {
        setInputView(onCreateInputView())
        // The new toggle says "?123" whatever layer is on screen, and the new strip is empty.
        setLayer(layer)
        refreshStrip()
    }

    /** A row of [keys] floating above [anchor]; a pick runs and closes it. */
    private fun popupKeys(anchor: View, keys: List<Pair<String, () -> Unit>>) {
        // Over the key as drawn: the top row's views reach higher than that.
        popupNear(anchor, -dp(2 * keyHeightDp + 12f).toInt()) { row, popup ->
            for ((label, action) in keys) {
                row.addView(
                    keyButton(label, 1f, between = KEY_GAPS[0]) { popup.dismiss(); action() }.apply {
                        // Weighted widths collapse to 0 inside a WRAP_CONTENT parent.
                        layoutParams = LinearLayout.LayoutParams(dp(44f).toInt(), dp(keyHeightDp).toInt())
                    },
                )
            }
        }
    }

    /**
     * A row floating [yOffset] from the bottom of [anchor], filled by [fill],
     * which gets the row and the window so whatever it puts in there can
     * close it.
     */
    private fun popupNear(anchor: View, yOffset: Int, fill: (LinearLayout, PopupWindow) -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(bgColor)
        }
        val popup = PopupWindow(row, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false).apply {
            // Not focusable: a focused popup takes the window focus from the
            // app's field, and some fields hide the keyboard when they lose it.
            isOutsideTouchable = true
        }
        fill(row, popup)
        popup.showAsDropDown(anchor, 0, yOffset)
        // Dismissing an already dismissed popup does nothing, so the picked
        // and the outside-touch cases need no cancelling.
        row.postDelayed({ popup.dismiss() }, ALTERNATES_TIMEOUT_MS)
    }

    /**
     * The key's label with its first alternate beside it, small and dim: a
     * long press nobody can see is a long press nobody uses. One character,
     * not all four of the period's — the hint says "hold me", the row that
     * opens says what is in there.
     */
    private fun labelWithHint(label: String, alternates: String): CharSequence {
        val hint = alternates.first().toString()
        val text = SpannableString("$label$hint")
        val from = label.length
        val to = text.length
        text.setSpan(RelativeSizeSpan(0.5f), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(SuperscriptSpan(), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        text.setSpan(ForegroundColorSpan(HINT_COLOR), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return text
    }

    private fun dp(v: Float): Float = v * resources.displayMetrics.density

    /**
     * The keys of a row. What shift and the dead key change is redrawn in
     * place by [relabel], never by rebuilding the row: a key rebuilt under a
     * finger that has not lifted yet takes that keystroke with it, and with
     * rolled typing there is nearly always one — the letter after a capital
     * was the one lost.
     */
    private fun buildKeyRow(keys: List<String>, withShift: Boolean = false, withBackspace: Boolean = false, gap: Int = 0): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            if (withShift) {
                // Click and hold are both wired below, so the key itself takes none.
                addView(
                    keyButton("", 1.5f, gap = gap) {}.also { key ->
                        holdToOpen(
                            key,
                            LONG_PRESS_MS,
                            // Holding locks it outright: a double tap is a
                            // rhythm the keyboard grades, and it fails the
                            // people who type slowly.
                            onHold = { shift = Shift.LOCKED; relabel() },
                            onTap = { onShift() },
                        )
                        relabels += {
                            key.text = when (shift) { Shift.LOCKED -> "⇪"; Shift.ONCE -> "⬆"; Shift.OFF -> "⇧" }
                            // The glyphs differ by a stroke, and not every font draws ⇪ at
                            // all: the colour is what says, at a glance, that the next
                            // letter is capital or every letter is.
                            val tint = when (shift) {
                                Shift.LOCKED -> accentColor
                                Shift.ONCE -> SHIFT_ONCE_COLOR
                                Shift.OFF -> keyColor
                            }
                            paint(key, tint)
                        }
                    },
                )
            }
            for ((i, c) in keys.withIndex()) {
                val alternates = longPress[c]
                // Shift is read when the key is typed, not when it was drawn.
                addView(
                    keyButton(c, 1f, alternates, gap = gap) { typeMeant(c, withShift) }.also { key ->
                        characterKeys += key
                        // What a swipe reads the key as; see [swipeRows].
                        if (c.length == 1 && c[0].isLetter()) key.tag = c[0]
                        // Shifted too, so the hint on the key says what the row will
                        // actually give: Ñ over N, not ñ.
                        relabels += {
                            key.text = if (alternates == null) shifted(c) else labelWithHint(shifted(c), shifted(alternates))
                        }
                    },
                )
            }
            // Above ↵, where every other keyboard has it.
            if (withBackspace) addView(backspaceKey(1.5f, gap))
        }

    private fun backspaceKey(weight: Float, gap: Int): TextView =
        keyButton("⌫", weight, gap = gap) { backspace() }.also { holdToRepeat(it, onTap = { backspace() }, onRepeat = { backspaceWord() }) }

    /**
     * The letter rows, which also read a swipe across them. A touch goes to
     * the key under it as always; once the finger has moved [SWIPE_START]
     * key widths away, the rows take the gesture over — the key gets a
     * cancel and types nothing — draw the line, and decode it when the
     * finger lifts. A second finger before that is rolled typing, not a
     * swipe, and the rows let go of it.
     *
     * Only on the letters, outside a search and outside a private field: the
     * emoji grid scrolls, and a password is not a dictionary word.
     */
    private fun swipeRows(): LinearLayout = object : LinearLayout(this) {
        private val points = ArrayList<Float>()
        private var swiping = false
        private val trail = Path()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = swipeColor
            strokeWidth = dp(4f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        init {
            orientation = LinearLayout.VERTICAL
        }

        private fun enabled() = layer == Layer.LETTERS && !searching && !privateField

        // A key with alternates asks its ancestors to keep their hands off
        // it (that is for the strip, which scrolls); these rows must still
        // see the finger leave the key.
        override fun requestDisallowInterceptTouchEvent(disallow: Boolean) {}

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = track(ev)

        // A touch that landed between two keys comes here straight away.
        override fun onTouchEvent(ev: MotionEvent): Boolean {
            if (!enabled() && !swiping) return super.onTouchEvent(ev)
            track(ev)
            return true
        }

        override fun dispatchDraw(canvas: Canvas) {
            super.dispatchDraw(canvas)
            if (swiping) canvas.drawPath(trail, paint)
        }

        /** Follows the finger; true once it is a swipe. */
        private fun track(ev: MotionEvent): Boolean {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    points.clear()
                    // Mid-word, a finger that slides as it lifts is a fast tap.
                    val typing = ev.eventTime - lastKeyDownAt < FAST_TYPING_MS
                    if (enabled() && !typing && !onControlKey(ev.x, ev.y)) { points += ev.x; points += ev.y }
                }
                MotionEvent.ACTION_POINTER_DOWN -> if (!swiping) points.clear()
                MotionEvent.ACTION_MOVE -> if (points.isNotEmpty()) {
                    for (h in 0 until ev.historySize) { points += ev.getHistoricalX(h); points += ev.getHistoricalY(h) }
                    points += ev.x
                    points += ev.y
                    if (!swiping && ev.eventTime - ev.downTime >= SWIPE_MIN_MS &&
                        hypot(ev.x - points[0], ev.y - points[1]) > keyWidth() * SWIPE_START
                    ) {
                        swiping = true
                        trail.reset()
                        trail.moveTo(points[0], points[1])
                        for (i in 2 until points.size step 2) trail.lineTo(points[i], points[i + 1])
                    } else if (swiping) {
                        trail.lineTo(ev.x, ev.y)
                    }
                    if (swiping) invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (swiping && ev.actionMasked == MotionEvent.ACTION_UP) decode()
                    swiping = false
                    points.clear()
                    invalidate()
                }
            }
            return swiping
        }

        /**
         * Whether the finger came down on ⇧ or ⌫: a word starts on a
         * letter, and a held ⌫ whose finger drifts must keep deleting, not
         * turn into a swipe.
         */
        private fun onControlKey(x: Float, y: Float): Boolean {
            for (r in 0 until childCount) {
                val row = getChildAt(r) as? ViewGroup ?: continue
                for (k in 0 until row.childCount) {
                    val key = row.getChildAt(k)
                    val left = row.left + key.left
                    val top = row.top + key.top
                    if (x >= left && x < left + key.width && y >= top && y < top + key.height) return key.tag !is Char
                }
            }
            return false
        }

        /** Every letter key and its centre, in these rows' coordinates. */
        private fun keys(): Pair<String, List<Float>> {
            val letters = StringBuilder()
            val centres = ArrayList<Float>()
            for (r in 0 until childCount) {
                val row = getChildAt(r) as? ViewGroup ?: continue
                for (k in 0 until row.childCount) {
                    val key = row.getChildAt(k)
                    val c = key.tag as? Char ?: continue
                    letters.append(c)
                    centres += row.left + key.left + key.width / 2f
                    centres += row.top + key.top + (key.height + gapOver(r)) / 2f
                }
            }
            return letters.toString() to centres
        }

        /**
         * From one key's centre to the next: the unit the decoder measures
         * in. ponytail: the top row's 10 equal keys, so the width over 10.
         */
        private fun keyWidth(): Float = width / letterRows()[0].size.toFloat()

        private fun decode() {
            val (letters, centres) = keys()
            val words = predictor.swipe(points.toList(), letters, centres, keyWidth(), SUGGESTIONS.toUInt())
            commitSwiped(words.map(::swipeCase))
        }
    }

    /** A swiped word in the case shift asks for: capitalized once, or all caps. */
    private fun swipeCase(word: String): String = when (shift) {
        Shift.OFF -> word
        Shift.ONCE -> word.replaceFirstChar { it.uppercase() }
        Shift.LOCKED -> word.uppercase()
    }

    /**
     * Types the best of a swipe's [words] as a word of its own — a space
     * before it if it would otherwise stick to the one before, and one after
     * it, which a closing mark typed next can take the place of — and offers
     * the rest in the strip.
     */
    private fun commitSwiped(words: List<String>) {
        val word = words.firstOrNull() ?: return
        val before = currentInputConnection?.getTextBeforeCursor(1, 0)
        val gap = if (before.isNullOrEmpty() || before.last().isWhitespace()) "" else " "
        leaveWord()
        commitText("$gap$word ")
        autoSpace = true
        if (shift == Shift.ONCE) {
            shift = Shift.OFF
            relabel()
        }
        swiped = if (words.size > 1) word to words.drop(1) else null
        refreshStrip()
    }

    /** Swaps the word a swipe just typed for [other], if it is still there. */
    private fun replaceSwiped(typed: String, other: String) {
        val ic = currentInputConnection ?: return
        if (ic.getTextBeforeCursor(typed.length + 1, 0)?.toString() == "$typed ") {
            leaveWord()
            ic.deleteSurroundingText(typed.length + 1, 0)
            commitText("$other ")
            autoSpace = true
        }
        refreshStrip()
    }

    private fun shifted(s: String): String = if (shift != Shift.OFF) s.uppercase() else s

    private fun relabel() = relabels.forEach { it() }

    private fun onShift() {
        val now = System.currentTimeMillis()
        shift = nextShift(shift, now - lastShiftTapMs)
        lastShiftTapMs = now
        relabel()
    }

    /**
     * A letter key, read as the key the finger meant when it landed near an
     * edge and the word it continues says so; see [meantKey] and, for the
     * borders the learning mode moved, [TapZones.read]. Only the
     * letter rows' bottom one sits over the space bar. In a private field a
     * key is always itself: a password is not a dictionary word, and a letter
     * swapped behind the dots is one nobody can see.
     */
    private fun typeMeant(key: String, overSpace: Boolean) {
        if (searching || privateField || layer != Layer.LETTERS || key.length != 1) return type(shifted(key))
        val word = currentWord(currentInputConnection?.getTextBeforeCursor(WORD_LOOKBEHIND, 0))
        val boxes = letterBoxes()
        val landed = boxes.firstOrNull { it.key == key[0] } ?: return type(shifted(key))
        val (x, y) = landed.at(tapAt.first, tapAt.second)
        val meant = if (guess?.refuses(word, key[0]) == true) key[0] else taps.zones.read(
            profile(), word, landed, x, y, boxes, overSpace, isPrefix = ::isPrefix, knows = predictor::knows,
            prior = if (prose) letterPrior() else null,
            spaceOver = { w, c -> if (prose) predictor.spaceOver(w, c.toString()) else 0f },
        )
        if (meant != key[0]) {
            guess = TapGuess(word, key[0], shifted(meant.toString()))
            lightInstead(key[0], meant)
        }
        if (meant == ' ') {
            output(" ")
            // From the space bar's centre, a row below.
            if (learning()) tapWord.space(tapAt.second - 1.5f)
            return
        }
        if (learning()) {
            if (word.isEmpty()) learned.add(tapProfile, tapWord.startWord())
            tapWord.typed(meant, x, y, boxes)
        }
        type(shifted(meant.toString()))
    }

    private fun letterPrior(): LetterPrior? {
        if (layoutIndex !in letterPriors) {
            letterPriors[layoutIndex] = LetterPrior.of(loadLetters(this, keyLayouts[layoutIndex].second))
        }
        return letterPriors[layoutIndex]
    }

    /** The gap inside the views of row [r]: only the top one is next to the strip. */
    private fun gapOver(r: Int) = if (r == 0) stripGap else 0

    /** Every letter key on screen, as drawn; see [TapZones]. */
    private fun letterBoxes(): List<KeyBox> = buildList {
        for (r in 0 until keyRows.childCount) {
            val row = keyRows.getChildAt(r) as? ViewGroup ?: continue
            val gap = gapOver(r).toFloat()
            for (k in 0 until row.childCount) {
                val key = row.getChildAt(k)
                val c = key.tag as? Char ?: continue
                add(KeyBox(c, (row.left + key.left).toFloat(), row.top + gap, key.width.toFloat(), key.height - gap, gap))
            }
        }
    }

    private fun isPrefix(s: String): Boolean = predictor.let { it.knows(s) || it.suggest(s, 1u).isNotEmpty() }

    private fun type(key: String) {
        output(key)
        if (shift == Shift.ONCE) {
            shift = Shift.OFF
            relabel()
        }
    }

    enum class Shift { OFF, ONCE, LOCKED }

    enum class Layer { LETTERS, SYMBOLS, EMOJI }

    /** Switches to [to], or back to the letters if it is already showing. */
    private fun toggleLayer(to: Layer) = setLayer(if (layer == to) Layer.LETTERS else to)

    private fun setLayer(to: Layer) {
        // Back to the emoji grid from its search: the keys type into the field again.
        if (to == Layer.EMOJI && emojiSearch) stopEmojiSearch()
        layer = to
        layerToggle.text = if (layer == Layer.LETTERS) "?123" else "abc"
        showLayer()
    }

    private fun showLayer() {
        keyRows.removeAllViews()
        relabels.clear()
        characterKeys.clear()
        val rows = when (layer) {
            Layer.LETTERS -> letterRows()
            Layer.SYMBOLS -> SYMBOL_ROWS
            Layer.EMOJI -> { keyRows.addView(buildEmojiPanel()); return }
        }
        val withShift = layer == Layer.LETTERS
        rows.forEachIndexed { i, row -> keyRows.addView(buildKeyRow(row, withShift && i == rows.lastIndex, i == rows.lastIndex, gapOver(i))) }
        relabel()
    }

    /**
     * Every emoji, in a scrolling grid, under a row of tabs: search, the
     * favourites, and one per Unicode group. A tab jumps the grid to where
     * its group starts. A [GridView] draws only the cells on screen; two
     * thousand views built on every switch to this layer would not be.
     *
     * The ⭐ tab is the user's favourites, newest first, then the common ones.
     * Holding an emoji offers to add it there — or to remove it, if it
     * already is one: a deliberate press and a confirming tap, like learning
     * a word. The system's long press here, not [holdToOpen]: that one keeps
     * the finger from its parent, and this parent has to scroll.
     */
    private fun buildEmojiPanel(): View {
        val favorites = parseFavorites(repo.getPreference(FAVORITES_KEY))
        val star = EmojiGroup("⭐", (favorites + COMMON_EMOJI).distinct().map { Emoji(it, "") })
        val groups = listOf(star) + emoji
        // Each group starts a row of its own, padded with blank cells, so a
        // tab brings its group to the top and not the tail of the one before.
        val all = mutableListOf<Emoji>()
        val starts = groups.map { g ->
            all.size.also {
                all += g.emojis
                repeat((EMOJI_COLUMNS - g.emojis.size % EMOJI_COLUMNS) % EMOJI_COLUMNS) { all += BLANK }
            }
        }
        val grid = GridView(this).apply {
            numColumns = EMOJI_COLUMNS
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(EMOJI_GRID_DP).toInt())
            adapter = object : BaseAdapter() {
                override fun getCount() = all.size
                override fun getItem(i: Int) = all[i]
                override fun getItemId(i: Int) = i.toLong()
                override fun getView(i: Int, recycled: View?, parent: ViewGroup): View =
                    ((recycled as? TextView) ?: TextView(this@LapachoIme).apply {
                        gravity = Gravity.CENTER
                        height = dp(keyHeightDp).toInt()
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, EMOJI_TEXT_DP)
                    }).apply { text = all[i].glyph }
            }
            setOnItemClickListener { _, v, i, _ ->
                if (all[i] === BLANK) return@setOnItemClickListener
                feedback.buzz()
                output(all[i].glyph)
            }
            setOnItemLongClickListener { _, v, i, _ ->
                if (all[i] === BLANK) return@setOnItemLongClickListener true
                val glyph = all[i].glyph
                val label = if (glyph in favorites) R.string.fav_remove else R.string.fav_add
                feedback.buzz()
                popupNear(v, 0) { row, popup ->
                    row.addView(
                        pasteButton(strings.getString(label, glyph)) {
                            // ponytail: stored in plain settings, unlike the lexicon — a
                            // favourite emoji says far less than a learned word.
                            repo.setPreference(FAVORITES_KEY, toggleFavorite(favorites, glyph).joinToString(" "))
                            popup.dismiss()
                            showLayer()
                        },
                    )
                }
                true
            }
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(keyButton("🔍", 1f, gap = stripGap) { startEmojiSearch() })
            groups.forEachIndexed { i, g -> addView(keyButton(g.icon, 1f, gap = stripGap) { grid.setSelection(starts[i]) }) }
            addView(backspaceKey(1.5f, stripGap))
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(tabs)
            addView(grid)
        }
    }

    /** The letter rows of the layout on screen. */
    private fun letterRows(): List<List<String>> =
        (keyLayouts[layoutIndex].first ?: builtInRows(keyLayouts[layoutIndex].second.map { it.header })).map(::row)

    /**
     * Puts the long-press alternates in line with [layoutIndex], and
     * redraws the keys.
     */
    private fun applyLayout() {
        longPress = keyAlternates(keyLayouts[layoutIndex].second.map { it.header }, BASE_LONG_PRESS)
        if (!::keyRows.isInitialized) return
        showLayer()
    }

    /** 🌐: the next layout, round. Straight to the letters, which is what changed. */
    private fun nextLayout() {
        layoutIndex = (layoutIndex + 1) % keyLayouts.size
        swiped = null
        applyLayout()
        if (layer != Layer.LETTERS) setLayer(Layer.LETTERS)
        refreshStrip()
    }

    private fun buildActionRow(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layerToggle = keyButton("?123", 1.4f) { setLayer(layerToggleTarget(layer)) }
            addView(layerToggle)
            addView(
                keyButton(",", 1f) {}.apply {
                    text = labelWithHint(",", "⋯")
                    holdToOpen(this, LONG_PRESS_MS, onHold = { showMore(this) }, onTap = { type(",") })
                },
            )
            spaceKey = keyButton(strings.getString(R.string.key_space), 4.7f) { output(" "); if (learning()) tapWord.space(tapAt.second - 0.5f) }
            addView(spaceKey)
            addView(keyButton(".", 1f, PUNCT_ALTERNATES) { type(".") })
            enterKey = keyButton("↵", 1.2f) {}
            holdToOpen(enterKey, LONG_PRESS_MS, onHold = ::showEnterChoices, onTap = ::enter, holds = { enterChoices.isNotEmpty() && !searching })
            addView(enterKey)
            showEnter()
        }

    private fun showEnter() {
        val label = enterLabel(enterAction)
        enterKey.text = (enterChoices - enterAction).firstOrNull()?.let { labelWithHint(label, enterLabel(it)) } ?: label
    }

    companion object {
        const val VOICE_ACTION = "digital.quebracho.lapacho.action.DICTATE"

        /**
         * How many characters a held backspace takes in one step: the spaces
         * right before the cursor, then the word before them — "hola mundo  "
         * loses "mundo  ". A word here is anything between spaces, so "¿qué"
         * and "mundo." go whole, as they were typed.
         */
        fun wordDeleteLength(before: CharSequence): Int {
            var i = before.length
            while (i > 0 && before[i - 1].isWhitespace()) i--
            while (i > 0 && !before[i - 1].isWhitespace()) i--
            return before.length - i
        }

        /**
         * Which key a tap on [key] meant. The key itself whenever [word] plus
         * it can still become a word — a name or a word the dictionary lacks
         * is never touched. Otherwise, if the tap landed near an edge, the
         * key across that edge when it fits better: the space bar below the
         * bottom row once [word] is complete ("hola" + a low b is "hola "),
         * or the neighbour beside it ("c" + p on its left edge is "co").
         *
         * Nearly every short word can go on ("no" + b is "noble"), so there
         * the space also wins if [word] is used so much more than the words
         * the letter leads to, see [spaceOver], that it makes up for how far
         * above the space bar the tap was.
         *
         * ponytail: fixed edge bands and a yes/no prefix test; where the
         * keys' borders are for this user is [TapZones]'s to say.
         */
        fun meantKey(
            word: String,
            key: Char,
            fx: Float,
            fy: Float,
            left: Char?,
            right: Char?,
            overSpace: Boolean,
            isPrefix: (String) -> Boolean,
            knows: (String) -> Boolean,
            spaceOver: (String, Char) -> Float = { _, _ -> 0f },
        ): Char {
            val lower = word.lowercase()
            if (word.isEmpty()) return key
            if (overSpace && word.length <= SPACE_WORD && fy > EDGE_LOW &&
                spaceOver(lower, key) > SPACE_SLOPE * (1 - fy) + SPACE_MARGIN) return ' '
            if (isPrefix(lower + key)) return key
            if (overSpace && fy > EDGE_LOW && knows(lower)) return ' '
            if (left != null && fx < EDGE_SIDE && isPrefix(lower + left)) return left
            if (right != null && fx > 1 - EDGE_SIDE && isPrefix(lower + right)) return right
            return key
        }

        /** Below this fraction of a key's height, a tap is near the row under it. */
        private const val EDGE_LOW = 0.6f
        /** The longest word, in letters, that weighs a space against a letter that fits: "blockchain" keeps its c. */
        private const val SPACE_WORD = 3
        /** What a tap a whole key higher says for the letter, with taps scattered by 0.2 of a key: 1 / 0.2². */
        private const val SPACE_SLOPE = 25f
        /** The space bar is wide, so a tap at one place on it is less likely; and a letter lost is worse than a space. */
        private const val SPACE_MARGIN = 2f
        /** Within this fraction of a key's width from a side, near the key beside it. */
        private const val EDGE_SIDE = 0.3f

        /** Tap: shift for one letter. Double tap: caps lock. Tap again: off. */
        fun nextShift(current: Shift, msSinceLastTap: Long): Shift = when (current) {
            Shift.OFF -> Shift.ONCE
            Shift.ONCE -> if (msSinceLastTap < DOUBLE_TAP_MS) Shift.LOCKED else Shift.OFF
            Shift.LOCKED -> Shift.OFF
        }

        /**
         * A field whose content must not mix with the history: passwords and
         * PINs, or an app that asked for no learning (incognito tabs, some
         * banking apps).
         */
        fun isPrivateField(inputType: Int, imeOptions: Int): Boolean {
            return imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0 || isPasswordField(inputType)
        }

        /** A password or a numeric PIN: what is typed may not be seen. */
        fun isPasswordField(inputType: Int): Boolean {
            val variation = inputType and InputType.TYPE_MASK_VARIATION
            return when (inputType and InputType.TYPE_MASK_CLASS) {
                InputType.TYPE_CLASS_TEXT -> variation in setOf(
                    InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                )
                InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
                else -> false
            }
        }

        /**
         * Whether a tap at [fx], [fy] of a key, 0 to 1, is on the line it
         * shares with another: behind the dots a guess cannot be seen, so
         * none is made. There is always a key below. An edge without a
         * neighbour is the key's to the end.
         */
        fun betweenKeys(fx: Float, fy: Float, left: Boolean, right: Boolean, above: Boolean): Boolean =
            left && fx < DOUBT || right && fx > 1 - DOUBT || above && fy < DOUBT || fy > 1 - DOUBT

        private const val REJECTED_MS = 1200L
        private const val REJECTED_MIN_MS = 400L
        /**
         * Which of [keys] a refused tap at [x], [y] was between: [landed] and
         * every one less than [DOUBT] of it away. Rows need not line up, so
         * at a corner they are three, or four where the rows do.
         */
        fun inDoubt(x: Float, y: Float, landed: KeyBox, keys: List<KeyBox>): List<Int> {
            val dx = DOUBT * landed.width
            val dy = DOUBT * landed.height
            return keys.indices.filter { i ->
                val k = keys[i]
                x > k.left - dx && x < k.left + k.width + dx && y > k.top - k.above - dy && y < k.top + k.height + dy
            }
        }

        /**
         * The corners of a drawn key: about half a letter's width, so its ends
         * are round. Only the drawing: a tap in a corner is still that key's.
         */
        const val KEY_RADIUS_DP = 18f

        /** Each key's side of the strip where a tap in a password is refused, in keys. */
        const val DOUBT = 0.03f

        /**
         * What ↵ does in a field, or null for a line break: only when the
         * field names an action, does not ask ↵ to leave it alone, and is one
         * line. A long text keeps its line breaks whatever else it asks.
         */
        fun enterAction(inputType: Int, imeOptions: Int): Int? {
            if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return null
            val multiLine = InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE
            if (inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT && inputType and multiLine != 0) return null
            val action = imeOptions and EditorInfo.IME_MASK_ACTION
            return action.takeIf { it in ENTER_ACTIONS }
        }

        /**
         * What holding ↵ offers, null being a line break: what the tap does,
         * the field's action if the tap is a line break, and the previous and
         * next fields when it says there are any. A web page never says it,
         * but Tab moves through one. Nothing if a line break is all there is.
         */
        fun enterChoices(inputType: Int, imeOptions: Int): List<Int?> {
            val action = imeOptions and EditorInfo.IME_MASK_ACTION
            fun moves(flag: Int) = imeOptions and flag != 0 || isWeb(inputType)
            return buildList {
                add(enterAction(inputType, imeOptions))
                if (action in ENTER_ACTIONS) add(action)
                if (moves(EditorInfo.IME_FLAG_NAVIGATE_PREVIOUS)) add(EditorInfo.IME_ACTION_PREVIOUS)
                if (moves(EditorInfo.IME_FLAG_NAVIGATE_NEXT)) add(EditorInfo.IME_ACTION_NEXT)
            }.distinct().takeIf { it != listOf(null) }.orEmpty()
        }

        /** A field of a web page, by the kinds of text a browser declares. */
        private fun isWeb(inputType: Int): Boolean =
            inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT && inputType and InputType.TYPE_MASK_VARIATION in setOf(
                InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            )

        private val ENTER_ACTIONS = setOf(
            EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_DONE,
        )

        /** Plain glyphs: an emoji would ignore the skin's text colour. */
        fun enterLabel(action: Int?): String = when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "⌕"
            EditorInfo.IME_ACTION_GO -> "→"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_NEXT -> "⇥"
            EditorInfo.IME_ACTION_PREVIOUS -> "⇤"
            EditorInfo.IME_ACTION_DONE -> "✓"
            else -> "↵"
        }

        /**
         * Whether a field that no longer says it is private still is: "show
         * password" can turn a password field into plain text with the
         * password in it. Android calls that [restarting], and if the view
         * has an id it is the [sameView]. A web page is one view, often with
         * no id, and moving to its next input looks the same: there the field
         * stays private only if it [hasText]. When it errs, the next input
         * goes without suggestions until the keyboard closes.
         */
        fun staysPrivate(wasPrivate: Boolean, restarting: Boolean, sameView: Boolean, hasText: Boolean): Boolean =
            wasPrivate && restarting && (sameView || hasText)

        /**
         * Where the ?123 / abc key goes: to the numbers from the letters, and
         * back to the letters from anywhere else — it reads "abc" on the
         * emoji layer too, and once sent that layer to the numbers.
         */
        fun layerToggleTarget(current: Layer): Layer =
            if (current == Layer.LETTERS) Layer.SYMBOLS else Layer.LETTERS

        /**
         * The layer a field opens on. A field that declares itself numeric —
         * a transfer amount, a PIN, a phone number, a date — opens on the
         * numbers: making the user hunt for ?123 before every amount is the
         * keyboard ignoring what the app already told it.
         */
        fun initialLayer(inputType: Int): Layer = when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE, InputType.TYPE_CLASS_DATETIME -> Layer.SYMBOLS
            else -> Layer.LETTERS
        }

        private const val DOUBLE_TAP_MS = 400
        /** Under the system's 500 ms: holding ñ is a daily gesture here. */
        private const val LONG_PRESS_MS = 280L
        /** Longer than a key's: this one writes to a list that outlives the session. */
        private const val LEARN_PRESS_MS = 500L
        private const val REPEAT_AFTER_MS = 400L
        /** How long a key lit by [lightInstead] stays so: about a quick tap. */
        private const val LIGHT_MS = 100L
        /**
         * Between two words deleted by a held backspace. Deleting a word is
         * instant; this is the pause after it, long enough to lift the
         * finger once the right word is gone (a reaction is ~250 ms), short
         * enough that a sentence still goes quickly.
         */
        private const val REPEAT_EVERY_MS = 400L
        private const val ALTERNATES_TIMEOUT_MS = 5_000L
        /** Shorter than a pause between words, longer than between fast keys. */
        private const val STRIP_DEBOUNCE_MS = 80L
        /** Taps the learning mode gathers before it writes them; see [saveTaps]. */
        private const val SAVE_TAPS = 50
        private const val LEARNING_TEXT_DP = 12f
        private const val LEARNING_COLOR = 0xFFB71C1C.toInt()
        private const val TAG = "LapachoIme"
        private const val TOP_N = 20
        private const val SUGGESTIONS = 3
        private const val MIN_PREFIX = 2
        /** Shorter than this is a fragment of a word, not a word to learn. */
        private const val MIN_LEARN = 4
        private const val LEARN_HINT = "+"

        /** Enough to hold the longest word anyone types before the cursor. */
        private const val WORD_LOOKBEHIND = 48
        /** Two words of context and the space after them. */
        private const val PHRASE_LOOKBEHIND = 64
        private const val LABEL_MAX = 24
        const val KEY_TEXT_DP = 20f
        /**
         * Between the paste strip and the keys under it. A tap that lands high
         * types the key below, where it used to paste a whole clip: a wrong
         * letter is one ⌫, a wrong page is not.
         */
        const val STRIP_GAP_DP = 10f
        /** Compact, normal, large: what ↕ in the ⋯ panel steps through. */
        val KEY_HEIGHTS = listOf(46f, 50f, 54f)
        private const val KEY_HEIGHT_KEY = "key_height_dp"
        /**
         * Small, medium, large: what ↔ steps through. Drawn only: the touch
         * area is the whole cell with any of them.
         */
        val KEY_GAPS = listOf(4f, 8f, 12f)
        private const val KEY_GAP_KEY = "key_gap_dp"
        /** The one after [now], round. */
        fun nextStep(steps: List<Float>, now: Float): Float = steps[(steps.indexOf(now) + 1) % steps.size]
        private const val KEY_COLOR = 0xFF3C3C3C.toInt()
        private const val SHIFT_ONCE_COLOR = 0xFF5A5A5A.toInt()
        private const val SHIFT_LOCKED_COLOR = 0xFF2E7D32.toInt()
        private const val HINT_COLOR = 0xFF9E9E9E.toInt()
        private const val SWIPE_COLOR = 0xCC81C784.toInt()
        /**
         * Key widths a finger moves before a press becomes a swipe. A tap
         * drifts a fraction of a key; less than one key, so a two-letter
         * word between neighbours still swipes.
         */
        private const val SWIPE_START = 0.7f
        /**
         * A press shorter than this is a tap however far it drifted: a fast
         * thumb slides most of a key as it lifts, and the swipe took it.
         * Only delays the trail of a real swipe, which lasts several times this.
         */
        private const val SWIPE_MIN_MS = 100L
        /**
         * A press this soon after the last key is typing, not a swipe —
         * AOSP's LatinIME does the same, with about the same window.
         */
        private const val FAST_TYPING_MS = 350L
        private const val KEYBOARD_BG = 0xFF1E1E1E.toInt()
        private fun row(keys: String) = keys.map(Char::toString)
        private val SYMBOL_ROWS = listOf(row("1234567890"), row("@#\$%&-+()/"), row("<>[]{}=_|\\"), row("*\"':;!¡?¿"))
        /**
         * The emoji layer's first tab, after the user's own favourites: the
         * ones actually used in a chat.
         * ponytail: no recents and no skin tones; recents would store what is
         * typed, and this keyboard only stores what it is asked to.
         */
        private val COMMON_EMOJI = listOf(
            "😀", "😂", "🥹", "😍", "😎", "🤔", "😅", "😭", "😡", "🙃",
            "👍", "👎", "🙏", "👏", "💪", "🤝", "✌️", "🫶", "👀", "🤷",
            "❤️", "🔥", "✨", "🎉", "✅", "❌", "⚠️", "💡", "📌", "🧉",
        )
        private const val EMOJI_COLUMNS = 8
        private const val EMOJI_TEXT_DP = 26f
        /** Three rows; with the tabs, the symbols layer's four rows of height. */
        private const val EMOJI_GRID_DP = 150f
        private const val EMOJI_HITS = 30
        private const val FAVORITES_KEY = "favorite_emoji"
        /** The padding cell at the end of a group's last row. */
        private val BLANK = Emoji("", "")
        /**
         * Long-press alternates the keyboard offers in any language; the
         * ones a language needs (ñ, ç, ß…) come from its dictionary header.
         * @ on the a: an address is typed in every language, and going to
         * the symbols layer for it breaks the word in two.
         */
        private val BASE_LONG_PRESS = mapOf("a" to "@")
        /** Long press on the period: Spanish needs the opening marks too. */
        private const val PUNCT_ALTERNATES = "¿?¡!"
        /** Marks that close a word: they sit on it, the space goes after. */
        private val CLOSING_MARKS = setOf(",", ".", "?", "!", ":", ";")
    }
}
