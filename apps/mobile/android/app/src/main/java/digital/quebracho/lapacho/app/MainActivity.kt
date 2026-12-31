package digital.quebracho.lapacho.app

import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.os.Bundle
import android.os.PersistableBundle
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.util.Log
import android.util.TypedValue
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import uniffi.lapacho_mobile_bridge.MobileException
import uniffi.lapacho_mobile_bridge.PluginInfo
import uniffi.lapacho_mobile_bridge.PluginParamInfo
import uniffi.lapacho_mobile_bridge.builtinPlugins
import uniffi.lapacho_mobile_bridge.runPlugin
import androidx.core.widget.doAfterTextChanged
import digital.quebracho.lapacho.EXTRA_IS_SENSITIVE
import digital.quebracho.lapacho.hasSkin
import digital.quebracho.lapacho.installSkin
import digital.quebracho.lapacho.removeSkin
import digital.quebracho.lapacho.InstalledDict
import digital.quebracho.lapacho.MAX_LANGUAGES
import digital.quebracho.lapacho.PickedDict
import digital.quebracho.lapacho.FeedbackPrefs
import digital.quebracho.lapacho.KeyFeedback
import digital.quebracho.lapacho.PhoneOutput
import digital.quebracho.lapacho.TapStore
import digital.quebracho.lapacho.UserError
import digital.quebracho.lapacho.installDictionary
import digital.quebracho.lapacho.readDictionary
import digital.quebracho.lapacho.installedDictionaries
import digital.quebracho.lapacho.isMasked
import digital.quebracho.lapacho.classify
import digital.quebracho.lapacho.isSecret
import digital.quebracho.lapacho.ClipboardItem
import digital.quebracho.lapacho.HISTORY_MAX
import digital.quebracho.lapacho.History
import digital.quebracho.lapacho.loadPredictor
import digital.quebracho.lapacho.removeDictionary
import digital.quebracho.lapacho.removedBundled
import digital.quebracho.lapacho.restoreBundled
import digital.quebracho.lapacho.matchesQuery
import digital.quebracho.lapacho.ime.LapachoIme
import java.text.DateFormat
import java.util.Date

private const val TAG = "LapachoApp"

/**
 * The system picker, opened on the phone's own Download folder
 * (`externalstorage`), not on the "Downloads" shortcut. On a Pixel, a file
 * picked through that shortcut comes from the downloads provider, which
 * forwards to MediaStore and is refused a file another app (the browser)
 * saved with a non-media type: `SecurityException: …downloads has no access
 * to content://media/…`. The same file through the storage root is read
 * directly. The emulator's downloads provider does not do this.
 *
 * The initial folder is a hint: the picker may ignore it, and the user can
 * still browse anywhere.
 */
private class OpenInDownloads : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).putExtra(
            DocumentsContract.EXTRA_INITIAL_URI,
            DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Download"),
        )
}

/**
 * Companion app — P0 spike only. Its whole job here is to prove the storage
 * model: write an item, then let [digital.quebracho.lapacho.ime.LapachoIme]
 * read it back from a *different* process, even after this process (or the
 * IME's) has been force-stopped. See docs/ARQUITECTURA_MOBILE_ANDROID.md §9
 * P0 exit criteria.
 *
 * Items are classified by `lapacho-core` (through the uniffi bridge) and
 * credentials/secrets are shown masked, but everything saved here is
 * `All` (see [History]): no persistence levels or TTL settings UI yet.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var repo: History
    // Opened by the keyboard on a held clip: go back to it when done.
    private var fromKeyboard = false
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var search: EditText
    private var all: List<ClipboardItem> = emptyList()
    private var shown: List<ClipboardItem> = emptyList()

    // The system file picker: the browser did the downloading, Android hands
    // us the bytes, and no permission is asked for — not network, not storage.
    private val pickDictionary = registerForActivityResult(OpenInDownloads()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        // Off the main thread: the picker can hand over a file that is not on
        // the phone yet (Drive, a "recent" entry), and reading it can take as
        // long as downloading it — long enough for Android to kill the app.
        val reading = AlertDialog.Builder(this).setMessage(R.string.reading_file).setCancelable(false).show()
        Thread {
            val result = runCatching { readDictionary(this, uri) }
            runOnUiThread {
                reading.dismiss()
                result.onSuccess { if (it.official) install(it) else confirmCustom(it) }
                    .onFailure { tellThenShowLanguages(failureMessage(it)) }
            }
        }.start()
    }

    private val pickSkin = registerForActivityResult(OpenInDownloads()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val message = try {
            installSkin(this, uri)
            getString(R.string.skin_added)
        } catch (e: Exception) {
            failureMessage(e)
        }
        AlertDialog.Builder(this).setMessage(message).setPositiveButton(R.string.got_it, null).show()
    }

    /** No skin yet: straight to the file. One in use: import another, or drop it. */
    private fun chooseSkin() {
        if (!hasSkin(this)) return pickSkin.launch(arrayOf("*/*"))
        AlertDialog.Builder(this)
            .setTitle(R.string.skin)
            .setItems(arrayOf(getString(R.string.skin_import), getString(R.string.skin_remove))) { _, i ->
                if (i == 0) {
                    pickSkin.launch(arrayOf("*/*"))
                } else {
                    removeSkin(this)
                    Toast.makeText(this, R.string.skin_removed, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    /**
     * Our own refusals carry a message for the user. Anything else — a
     * provider that will not open the file, a permission it revoked — is
     * shown by its type too: a phone we cannot attach a debugger to has to
     * be able to say what went wrong.
     */
    private fun failureMessage(e: Throwable): String {
        if (e is UserError) return getString(e.id, *e.args)
        if (e is IllegalArgumentException) return e.message ?: getString(R.string.import_failed)
        Log.e(TAG, "dictionary import failed", e)
        if (e is SecurityException) {
            return getString(R.string.downloads_refused, e.message)
        }
        return getString(R.string.read_failed, e.javaClass.simpleName, e.message)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The history is on screen here: keep it out of screenshots, screen
        // recording and the recents thumbnail.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(R.layout.activity_main)
        // Shows which build is installed: APKs are sideloaded from a URL a CDN may cache.
        findViewById<TextView>(R.id.header).text =
            getString(R.string.header_version, packageManager.getPackageInfo(packageName, 0).versionName)
        // Targeting API 35 draws edge-to-edge: keep the content clear of the
        // status bar, the navigation bar and the keyboard.
        val root = findViewById<View>(R.id.root)
        val pad = root.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom)
            insets
        }

        repo = History(applicationContext)

        val input = findViewById<EditText>(R.id.input)
        val historyList = findViewById<ListView>(R.id.history_list)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        historyList.adapter = adapter
        historyList.setOnItemClickListener { _, _, position, _ -> copy(shown[position]) }
        // Held: its plugins. Not for a masked item — the result would put
        // the secret, or most of it, back in the list in the clear.
        historyList.setOnItemLongClickListener { _, _, position, _ ->
            val item = shown[position]
            if (!item.isMasked()) choosePlugin(item)
            !item.isMasked()
        }

        findViewById<Button>(R.id.clear_button).setOnClickListener { confirmClear() }
        findViewById<Button>(R.id.words_button).setOnClickListener { showLexicon() }
        findViewById<Button>(R.id.languages_button).setOnClickListener { showLanguages() }
        findViewById<Button>(R.id.feedback_button).setOnClickListener { chooseFeedback() }
        findViewById<Button>(R.id.taps_button).setOnClickListener { showTaps() }
        findViewById<Button>(R.id.skin_button).setOnClickListener { chooseSkin() }

        search = findViewById(R.id.search)
        search.doAfterTextChanged { applyFilter() }

        findViewById<Button>(R.id.save_button).setOnClickListener {
            val text = input.text.toString()
            if (text.isNotBlank()) {
                save(text)
                input.text.clear()
                refresh()
            }
        }
    }

    // The keyboard writes to the same DB from its own process, so the list
    // must be re-read every time the app comes back, not only when created.
    override fun onResume() {
        super.onResume()
        refresh()
        showSetup()
        openFromKeyboard()
    }

    // The keyboard picker is a dialog over this window: closing it doesn't
    // resume the activity, only gives the focus back.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) showSetup()
    }

    /**
     * First run: the steps Android won't let an app take for itself, each
     * ticked once done, read from the system every time (never remembered,
     * so turning the keyboard off later brings its step back). Gone once the
     * keyboard is on and the default; dictation is offered too, until Voice
     * is installed or the user says not now.
     */
    private fun showSetup() {
        val box = findViewById<LinearLayout>(R.id.setup)
        val imm = getSystemService(InputMethodManager::class.java)
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val default = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.startsWith("$packageName/") == true
        val voice = packageManager.queryIntentActivities(Intent(LapachoIme.VOICE_ACTION), 0).isNotEmpty()
        val prefs = getSharedPreferences("setup", MODE_PRIVATE)
        val voiceWanted = !voice && !prefs.getBoolean("voice_not_now", false)
        box.removeAllViews()
        box.visibility = if (enabled && default && !voiceWanted) View.GONE else View.VISIBLE
        if (box.visibility == View.GONE) return
        box.addView(TextView(this).apply {
            setText(R.string.setup_title)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        fun step(text: Int, done: Boolean, ready: Boolean = true, action: () -> Unit) = box.addView(CheckBox(this).apply {
            setText(text)
            isChecked = done
            isEnabled = !done && ready
            // A tick the user can't set: tapping runs the step, the system says when it is done.
            setOnClickListener { isChecked = false; action() }
        })
        step(R.string.setup_enable, enabled) { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        step(R.string.setup_default, default, ready = enabled) { imm.showInputMethodPicker() }
        if (voiceWanted || voice) {
            step(R.string.setup_voice, voice) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(VOICE_URL))) }
        }
        if (voiceWanted && enabled && default) {
            box.addView(Button(this).apply {
                setText(R.string.setup_not_now)
                setOnClickListener {
                    prefs.edit().putBoolean("voice_not_now", true).apply()
                    showSetup()
                }
            })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    /**
     * The keyboard sends a held clip here ([EXTRA_PLUGIN_ITEM]): a form needs
     * keys, and the keyboard is the keys. Once the plugin ran or was
     * cancelled, back to the app the user was typing in, where the result
     * heads the strip.
     */
    private fun openFromKeyboard() {
        if (intent.getBooleanExtra(EXTRA_TAPS, false)) {
            intent.removeExtra(EXTRA_TAPS)
            return showTaps()
        }
        val id = intent.getStringExtra(EXTRA_PLUGIN_ITEM) ?: return
        intent.removeExtra(EXTRA_PLUGIN_ITEM)
        val item = all.find { it.id == id }?.takeUnless { it.isMasked() } ?: return
        fromKeyboard = true
        choosePlugin(item)
    }

    private fun backToKeyboard() {
        if (fromKeyboard) {
            fromKeyboard = false
            moveTaskToBack(true)
        }
    }

    /**
     * Plugin apps the user installed: Lapacho has no network, so a plugin that
     * needs one is an app of its own, which answers [PLUGIN_ACTION].
     */
    private fun pluginApps(): List<ResolveInfo> =
        packageManager.queryIntentActivities(Intent(PLUGIN_ACTION), 0)
            .filter { it.activityInfo.packageName != packageName }

    /** What a plugin app hands back: a new clip, or why not. */
    private val runPluginApp = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val out = r.data?.getStringExtra(PLUGIN_EXTRA_TEXT)
        if (r.resultCode == RESULT_OK && !out.isNullOrBlank()) {
            save(out)
            refresh()
            Toast.makeText(this, R.string.plugin_done, Toast.LENGTH_SHORT).show()
        } else {
            val why = r.data?.getStringExtra(PLUGIN_EXTRA_ERROR)
            Toast.makeText(this, why ?: getString(R.string.plugin_app_cancelled), Toast.LENGTH_LONG).show()
        }
        backToKeyboard()
    }

    /** Edit, then the plugins [item] can go through: the built-ins, then the plugin apps. One tap picks one. */
    private fun choosePlugin(item: ClipboardItem) {
        val plugins = builtinPlugins()
        val apps = pluginApps()
        val names = listOf(getString(R.string.edit)) + plugins.map(::pluginName) +
            apps.map { getString(R.string.plugin_app_entry, it.loadLabel(packageManager)) }
        AlertDialog.Builder(this)
            .setTitle(R.string.plugins)
            .setItems(names.toTypedArray()) { _, i ->
                when {
                    i == 0 -> edit(item)
                    i <= plugins.size -> askParams(item, plugins[i - 1])
                    else -> runApp(item, apps[i - 1 - plugins.size])
                }
            }
            .setOnCancelListener { backToKeyboard() }
            .show()
    }

    /**
     * [item]'s text in a box to change. Saved, it replaces the clip, as on
     * desktop: classified again, under the new text's id, name and pin kept.
     * Text that turns into a password is refused, since the phone never
     * stores one; empty text too (delete the clip instead).
     */
    private fun edit(item: ClipboardItem, typed: String? = null) {
        val raw = typed ?: repo.raw(item) ?: return backToKeyboard()
        val pad = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 20f, resources.displayMetrics).toInt()
        val field = EditText(this).apply { setText(raw); minLines = 3; maxLines = 12; gravity = android.view.Gravity.TOP }
        val box = LinearLayout(this).apply { setPadding(pad, pad / 2, pad, 0); addView(field, LinearLayout.LayoutParams(-1, -2)) }
        AlertDialog.Builder(this)
            .setTitle(R.string.edit)
            .setView(box)
            .setPositiveButton(R.string.save) { _, _ ->
                val text = field.text.toString()
                when {
                    text.isBlank() -> {
                        Toast.makeText(this, R.string.edit_empty, Toast.LENGTH_LONG).show()
                        edit(item, text)
                    }
                    classify(text).isSecret() -> {
                        Toast.makeText(this, R.string.edit_secret, Toast.LENGTH_LONG).show()
                        edit(item, text)
                    }
                    else -> {
                        try {
                            repo.edit(item.id, text)
                            Toast.makeText(this, R.string.edit_done, Toast.LENGTH_SHORT).show()
                        } catch (_: MobileException.NotFound) {
                            Toast.makeText(this, R.string.edit_gone, Toast.LENGTH_LONG).show()
                        }
                        refresh()
                        backToKeyboard()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> backToKeyboard() }
            .setOnCancelListener { backToKeyboard() }
            .show()
    }

    /** Hands [item]'s text to a plugin app; it never gets a masked clip (see the callers). */
    private fun runApp(item: ClipboardItem, app: ResolveInfo) {
        val intent = Intent(PLUGIN_ACTION)
            .setClassName(app.activityInfo.packageName, app.activityInfo.name)
            .putExtra(PLUGIN_EXTRA_TEXT, repo.raw(item) ?: return)
        runCatching { runPluginApp.launch(intent) }.onFailure {
            Toast.makeText(this, R.string.plugin_app_cancelled, Toast.LENGTH_LONG).show()
            backToKeyboard()
        }
    }

    /**
     * A field per value the plugin asks for, then the run. The result is a new
     * clip, like on desktop; the original stays, unless "Replace this clip" is
     * ticked. A refusal (a bad regex, nothing matched) says why and opens the
     * form again with what was typed.
     *
     * ponytail: only the built-ins can replace; a plugin app's result comes
     * back through an activity result that doesn't know the clip. Add it there
     * when someone wants it.
     */
    private fun askParams(item: ClipboardItem, plugin: PluginInfo, typed: Map<String, String> = emptyMap(), replaceTyped: Boolean = false) {
        val pad = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 20f, resources.displayMetrics).toInt()
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
        }
        val fields = plugin.params.map { p ->
            val field = if (p.flag) {
                CheckBox(this).apply { text = paramLabel(p); isChecked = typed[p.name] == "1" }
            } else {
                EditText(this).apply { hint = paramLabel(p); isSingleLine = true; setText(typed[p.name].orEmpty()) }
            }
            form.addView(field)
            p to field
        }
        // Not for terms: its result is a request to send, not a new text for the clip.
        val replace = CheckBox(this).apply { text = getString(R.string.plugin_replace_clip); isChecked = replaceTyped }
        if (plugin.id != "terms") form.addView(replace)
        AlertDialog.Builder(this)
            .setTitle(pluginName(plugin))
            .setView(form)
            .setPositiveButton(R.string.plugin_run) { _, _ ->
                val values = fields.associate { (p, field) ->
                    p.name to if (field is CheckBox) (if (field.isChecked) "1" else "0") else (field as EditText).text.toString()
                }
                try {
                    val result = runPlugin(plugin.id, repo.raw(item) ?: return@setPositiveButton, values)
                    if (replace.isChecked && plugin.id != "terms") {
                        if (classify(result).isSecret()) {
                            Toast.makeText(this, R.string.edit_secret, Toast.LENGTH_LONG).show()
                            return@setPositiveButton askParams(item, plugin, values, true)
                        }
                        try {
                            repo.edit(item.id, result)
                            Toast.makeText(this, R.string.plugin_replaced, Toast.LENGTH_SHORT).show()
                        } catch (_: MobileException.NotFound) {
                            Toast.makeText(this, R.string.edit_gone, Toast.LENGTH_LONG).show()
                        }
                        refresh()
                        return@setPositiveButton backToKeyboard()
                    }
                    save(result)
                    refresh()
                    if (plugin.id == "terms") {
                        // The request goes to an assistant the user picks, every
                        // time: Lapacho has no network and analyses nothing itself.
                        // It is also first in the strip, to paste by hand instead.
                        Toast.makeText(this, R.string.plugin_terms_done, Toast.LENGTH_LONG).show()
                        startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, result),
                                getString(R.string.plugin_terms_share),
                            ),
                        )
                    } else {
                        Toast.makeText(this, R.string.plugin_done, Toast.LENGTH_SHORT).show()
                        backToKeyboard()
                    }
                } catch (e: MobileException.Plugin) {
                    Toast.makeText(this, pluginRefusal(e.reason), Toast.LENGTH_LONG).show()
                    askParams(item, plugin, values, replace.isChecked)
                }
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> backToKeyboard() }
            .setOnCancelListener { backToKeyboard() }
            .show()
    }

    // The built-ins' names come from lapacho-core in English; these are the
    // ones this app knows how to say in its own language.
    private fun pluginName(p: PluginInfo): String = when (p.id) {
        "replace" -> getString(R.string.plugin_replace)
        "terms" -> getString(R.string.plugin_terms)
        else -> p.name
    }

    private fun paramLabel(p: PluginParamInfo): String = when (p.name) {
        "search" -> getString(R.string.param_search)
        "replace" -> getString(R.string.param_replace)
        "regex" -> getString(R.string.param_regex)
        else -> p.label
    }

    private fun pluginRefusal(reason: String): String = when (reason) {
        "No matches" -> getString(R.string.plugin_no_matches)
        "Nothing to search for" -> getString(R.string.plugin_nothing_to_search)
        "Nothing to analyse" -> getString(R.string.plugin_nothing_to_analyse)
        else -> reason
    }

    private fun save(text: String) = repo.save(text)

    private fun refresh() {
        all = repo.recent(HISTORY_MAX)
        applyFilter()
    }

    // Masked items stay listed with no query, but never match one: typing
    // part of an old password must not reveal that it is stored.
    private fun applyFilter() {
        val query = search.text.toString()
        shown = if (query.isBlank()) all else all.filter { !it.isMasked() && matchesQuery(it.displayContent, query) }
        adapter.clear()
        adapter.addAll(shown.map(::label))
    }

    /**
     * Wipes the history and empties the clipboard too: otherwise the clip
     * still on it would be captured again the next time the keyboard opens,
     * and the "cleared" history would come back with it.
     */
    private fun confirmClear() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_history)
            .setMessage(R.string.clear_message)
            .setPositiveButton(R.string.clear_confirm) { _, _ ->
                repo.clear()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).clearPrimaryClip()
                }
                refresh()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * Every word the keyboard was taught, in full, with a way to take each one
     * back. This screen is the point of learning words one at a time: a
     * personal lexicon someone can read from end to end is a promise that can
     * be checked, which is not true of a language model.
     */
    private fun showLexicon() {
        val words = repo.lexicon()
        if (words.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle(R.string.learned_words)
                .setMessage(getString(R.string.no_words, dictionaryStatus(words)))
                .setPositiveButton(R.string.got_it, null)
                .show()
            return
        }
        AlertDialog.Builder(this)
            .setCustomTitle(dialogHeader(getString(R.string.learned_words_count, words.size, dictionaryStatus(words))))
            .setItems(words.toTypedArray()) { _, position -> confirmForget(words[position]) }
            .setNeutralButton(R.string.forget_all) { _, _ -> confirmForgetAll(words.size) }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /**
     * The dictionaries the keyboard mixes, with where each came from: the
     * bundled one, or an imported file and its SHA-256 — so a dictionary
     * downloaded from the release page can be checked against the hash
     * published there.
     */
    private fun showLanguages() {
        val dicts = installedDictionaries(this)
        val labels = dicts.map { d ->
            val origin = when {
                d.bundled -> getString(R.string.dict_bundled)
                d.official -> getString(R.string.dict_official, d.sha256?.take(12))
                else -> getString(R.string.dict_custom, d.sha256?.take(12))
            }
            "${d.header.name} (${d.header.lang})\n$origin"
        }
        AlertDialog.Builder(this)
            .setCustomTitle(dialogHeader(getString(R.string.languages_header)))
            .setItems(labels.toTypedArray()) { _, i -> confirmRemove(dicts[i]) }
            .setPositiveButton(R.string.add) { _, _ ->
                if (dicts.size >= MAX_LANGUAGES) {
                    AlertDialog.Builder(this)
                        .setMessage(getString(R.string.too_many_languages, MAX_LANGUAGES))
                        .setPositiveButton(R.string.got_it, null).show()
                } else {
                    addLanguage()
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /**
     * A file whose hash is not one we published: a custom dictionary, an
     * official one newer than this APK, or one somebody altered. The app
     * cannot tell those apart, so it says so and lets the user decide — per
     * file, never as a setting that stays switched off.
     */
    private fun confirmCustom(picked: PickedDict) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.not_official_title, picked.header.name))
            .setMessage(getString(R.string.not_official_message, picked.sha256))
            .setPositiveButton(R.string.import_as_custom) { _, _ -> install(picked) }
            .setNegativeButton(R.string.cancel) { _, _ -> showLanguages() }
            .show()
    }

    private fun install(picked: PickedDict) {
        val message = try {
            installDictionary(this, picked)
            getString(R.string.dict_added, picked.header.name)
        } catch (e: Exception) {
            failureMessage(e)
        }
        tellThenShowLanguages(message)
    }

    private fun tellThenShowLanguages(message: String) {
        AlertDialog.Builder(this).setMessage(message).setPositiveButton(R.string.got_it) { _, _ -> showLanguages() }.show()
    }

    /**
     * A bundled language the user removed comes back from here, no file
     * needed; anything else is imported from a file.
     */
    private fun addLanguage() {
        val back = removedBundled(this)
        if (back.isEmpty()) {
            pickDictionary.launch(arrayOf("*/*"))
            return
        }
        val labels = back.map { "${it.name} (${it.lang})\n${getString(R.string.dict_bundled)}" } + getString(R.string.import_file)
        AlertDialog.Builder(this)
            .setTitle(R.string.add)
            .setItems(labels.toTypedArray()) { _, i ->
                if (i == back.size) {
                    pickDictionary.launch(arrayOf("*/*"))
                } else {
                    val message = try {
                        restoreBundled(this, back[i].lang)
                        getString(R.string.dict_added, back[i].name)
                    } catch (e: Exception) {
                        failureMessage(e)
                    }
                    tellThenShowLanguages(message)
                }
            }
            .setNegativeButton(R.string.cancel) { _, _ -> showLanguages() }
            .show()
    }

    private fun confirmRemove(dict: InstalledDict) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.remove_title, dict.header.name))
            .setMessage(R.string.remove_message)
            .setPositiveButton(R.string.remove) { _, _ ->
                try {
                    removeDictionary(this, dict)
                    showLanguages()
                } catch (e: Exception) {
                    tellThenShowLanguages(failureMessage(e))
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /**
     * The learning mode: whether it is on, and everything there is to do with
     * it. Turning it on always goes through [confirmTaps].
     */
    private fun showTaps() {
        val store = TapStore(filesDir)
        val now = System.currentTimeMillis()
        val taps = store.load()
        val until = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(taps.until))
        val state = when {
            taps.isOn(now) -> getString(R.string.taps_on, until)
            taps.isRunning(now) -> getString(R.string.taps_paused, until)
            else -> getString(R.string.taps_off)
        }
        val actions = buildList {
            when {
                taps.isOn(now) -> add(R.string.taps_pause to { store.pause(true); showTaps() })
                taps.isRunning(now) -> add(R.string.taps_resume to { store.pause(false); showTaps() })
                else -> add(R.string.taps_start to { confirmTaps(store) })
            }
            add(R.string.taps_see to { showLearnedTaps(store) })
            add(R.string.taps_delete to { confirmDeleteTaps(store) })
        }
        AlertDialog.Builder(this)
            .setCustomTitle(dialogHeader(getString(R.string.taps_header, state, taps.zones.count())))
            .setItems(actions.map { getString(it.first) }.toTypedArray()) { _, i -> actions[i].second() }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /** What is stored and what is not, before anything is: the mode's only way in. */
    private fun confirmTaps(store: TapStore) {
        AlertDialog.Builder(this)
            .setTitle(R.string.taps_confirm_title)
            .setMessage(R.string.taps_confirm)
            .setPositiveButton(R.string.taps_confirm_yes) { _, _ -> store.start(System.currentTimeMillis()); showTaps() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** All of it, as numbers. Sharing them asks again, over the exact text that would go out. */
    private fun showLearnedTaps(store: TapStore) {
        val report = store.load().zones.report()
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.taps_see)
            .setMessage(if (report.isEmpty()) getString(R.string.taps_none) else getString(R.string.taps_legend) + "\n\n" + report)
            .setPositiveButton(R.string.close, null)
        if (report.isNotEmpty()) dialog.setNeutralButton(R.string.taps_share) { _, _ -> confirmShareTaps(report) }
        dialog.show()
    }

    private fun confirmShareTaps(report: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.taps_share_title)
            .setMessage(getString(R.string.taps_share_message) + "\n\n" + report)
            .setPositiveButton(R.string.taps_share) { _, _ ->
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report), null))
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteTaps(store: TapStore) {
        AlertDialog.Builder(this)
            .setTitle(R.string.taps_delete)
            .setMessage(R.string.taps_delete_message)
            .setPositiveButton(R.string.taps_delete) { _, _ -> store.deleteAll(); showTaps() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Saved as each box is ticked; the keyboard reads it the next time it opens. */
    private fun chooseFeedback() {
        val now = FeedbackPrefs.read(repo::getPreference)
        val keys = listOf(FeedbackPrefs.VIBRATE_KEY, FeedbackPrefs.SOUND_KEY, FeedbackPrefs.TRAIL_KEY)
        // Android drops every app's key vibrations then; say so, or the box looks broken.
        val phoneSaysNo = Settings.System.getInt(contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0
        val vibrate = if (phoneSaysNo) R.string.feedback_vibrate_off else R.string.feedback_vibrate
        val audio = getSystemService(AudioManager::class.java)
        val system = AudioManager.STREAM_SYSTEM
        val silenced = FeedbackPrefs.silenced(audio.ringerMode, audio.getStreamVolume(system), audio.isStreamMute(system))
        val sound = if (silenced) R.string.feedback_sound_off else R.string.feedback_sound
        val trail = if (ValueAnimator.areAnimatorsEnabled()) R.string.feedback_trail else R.string.feedback_trail_off
        // Ticking a box plays what it does, there and then; the trail shows on the keyboard.
        val feedback = KeyFeedback(PhoneOutput(this))
        AlertDialog.Builder(this)
            .setTitle(R.string.feedback)
            .setMultiChoiceItems(
                arrayOf(getString(vibrate), getString(sound), getString(trail)),
                booleanArrayOf(now.vibrate, now.sound, now.trail),
            ) { _, i, on ->
                repo.setPreference(keys[i], on.toString())
                feedback.sample(FeedbackPrefs(vibrate = on && i == 0, sound = on && i == 1))
            }
            .setPositiveButton(R.string.close, null)
            .setOnDismissListener { feedback.prefs = FeedbackPrefs(vibrate = false, sound = false) }
            .show()
    }

    private fun dialogHeader(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        val pad = (16 * resources.displayMetrics.density).toInt()
        setPadding(pad + pad / 2, pad, pad, pad / 2)
    }

    /**
     * What the keyboard would have to work with, asked here because the
     * keyboard cannot be asked: it runs in another process and has no screen
     * of its own to report on. Loads the dictionary the same way the IME
     * does and completes a real prefix with it, so "learned but never
     * suggested" can be told from "the dictionary never loaded".
     */
    private fun dictionaryStatus(words: List<String>): String = try {
        val predictor = loadPredictor(this, words)
        val inDictionaries = predictor.size().toInt() - words.size
        val probe = words.firstOrNull()
        val test = probe?.let {
            val prefix = it.take(maxOf(2, it.length - 3))
            val hits = predictor.suggest(prefix, 3u)
            getString(R.string.probe, prefix, if (hits.isEmpty()) getString(R.string.probe_nothing) else hits.joinToString(", "))
        }
        val languages = installedDictionaries(this).size
        val summary = getString(
            R.string.dict_summary,
            resources.getQuantityString(R.plurals.word_count, inDictionaries, inDictionaries),
            resources.getQuantityString(R.plurals.language_count, languages, languages),
        )
        listOfNotNull(summary, test).joinToString("\n")
    } catch (e: Exception) {
        getString(R.string.dict_not_loading, e.javaClass.simpleName, e.message)
    }

    private fun confirmForget(word: String) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.forget_title, word))
            .setMessage(R.string.forget_message)
            .setPositiveButton(R.string.forget) { _, _ -> repo.forget(word); showLexicon() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmForgetAll(count: Int) {
        AlertDialog.Builder(this)
            .setTitle(R.string.forget_all)
            .setMessage(resources.getQuantityString(R.plurals.forget_all_message, count, count))
            .setPositiveButton(R.string.forget_all) { _, _ -> repo.forgetAll() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Masked items all look alike, so they carry a short id to tell them
    // apart; for the rest the content itself does that.
    private fun label(item: ClipboardItem): String =
        if (item.isMasked()) "🔑 ••••••  ·  id=${item.id.take(8)}…" else item.displayContent

    /**
     * Puts the item back on the clipboard, raw. A masked one goes out flagged
     * as sensitive, so the keyboard treats it as a secret and Android hides
     * its preview. Single entry point for acting on an item: plugins will hang
     * off here.
     */
    private fun copy(item: ClipboardItem) {
        val clip = ClipData.newPlainText("lapacho", repo.raw(item) ?: return)
        if (item.isMasked()) {
            clip.description.extras = PersistableBundle().apply { putBoolean(EXTRA_IS_SENSITIVE, true) }
        }
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        // Android 13+ shows its own confirmation; a toast there would say it twice.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        /** The id of a clip the keyboard wants run through a plugin. */
        // Where Lapacho Voice is offered: its Obtainium link and the Releases with the APKs.
        const val VOICE_URL = "https://github.com/quebracho-digital/lapacho#android-without-googles-permission"
        const val EXTRA_PLUGIN_ITEM = "digital.quebracho.lapacho.PLUGIN_ITEM"
        /** The keyboard's learning bar was tapped: open [showTaps]. */
        const val EXTRA_TAPS = "digital.quebracho.lapacho.TAPS"
        /** The plugin-app contract (plugin-terms answers it): find by action, text in, text or error out. */
        const val PLUGIN_ACTION = "digital.quebracho.lapacho.action.RUN_PLUGIN"
        const val PLUGIN_EXTRA_TEXT = "digital.quebracho.lapacho.extra.TEXT"
        const val PLUGIN_EXTRA_ERROR = "digital.quebracho.lapacho.extra.ERROR"
    }
}
