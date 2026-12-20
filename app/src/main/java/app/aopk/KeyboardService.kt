package app.aopk

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import java.text.Normalizer

/**
 * Gboard-style keyboard built from plain Views so every keypress is instant.
 * - Tap types on touch-down. Hold the path across 3+ letters to swipe a word (built-in word list).
 * - Globe key cycles language layouts (QWERTY, AZERTY, QWERTZ, Spanish).
 * Real background blur needs Android 12+; Android 11 gets a translucent glass gradient.
 */
class KeyboardService : InputMethodService() {

    private enum class Page { LETTERS, SYMBOLS }
    private enum class Shift { OFF, ONCE, LOCK }

    private sealed class K {
        class Ch(val s: String) : K()
        class Fn(val run: () -> Unit, val repeat: Boolean = false) : K()
    }

    private class Style(val fill: Int, val text: Int)

    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("aopk", Context.MODE_PRIVATE) }
    private var page = Page.LETTERS
    private var shift = Shift.OFF
    private var lastShiftTap = 0L
    private var layoutIndex = 0
    private var repeater: Runnable? = null
    private lateinit var root: LinearLayout
    private val keys = mutableListOf<TextView>()

    // gesture state
    private var downKey: TextView? = null
    private val path = StringBuilder()
    private var swiping = false
    private var swipeCaps = false

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val currentLang get() = LANGS[layoutIndex]

    // Gboard dark palette.
    private val letterStyle = Style(argb(0xFF3C4043L), argb(0xFFE8EAEDL))
    private val funcStyle = Style(argb(0xFF2A2D31L), argb(0xFFE8EAEDL))
    private val enterStyle = Style(argb(0xFF8AB4F8L), argb(0xFF1A1C1FL))

    override fun onCreateInputView(): View {
        layoutIndex = try {
            prefs.getInt("layout", 0).coerceIn(0, LANGS.size - 1)
        } catch (_: Exception) {
            0
        }
        val r = dp(18).toFloat()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(10), dp(4), dp(8))
            // Translucent so the window blur (Android 12+) shows through the keyboard.
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(argb(0xE61F2124L), argb(0xF01A1C1FL)),
            ).apply { cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
            setOnTouchListener { _, e ->
                onTouch(e)
                true
            }
        }
        // Never let a layout problem crash the keyboard: show an empty panel and log instead.
        try {
            applyWindowBlur()
            rebuild()
        } catch (ex: Exception) {
            android.util.Log.e("AOPK", "Keyboard layout failed", ex)
        }
        return root
    }

    private fun applyWindowBlur() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val w = window?.window ?: return
        w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        w.setBackgroundBlurRadius(dp(24))
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        page = Page.LETTERS
        // Start a sentence capitalised when the field is empty.
        val empty = currentInputConnection?.getTextBeforeCursor(1, 0)?.isEmpty() ?: true
        shift = if (empty) Shift.ONCE else Shift.OFF
        if (::root.isInitialized) rebuild()
    }

    // ------------------------------------------------------------- layout

    private fun rebuild() {
        keys.clear()
        root.removeAllViews()
        val rows = if (page == Page.LETTERS) letterRows() else symbolRows()
        rows.forEach { root.addView(it) }
    }

    private fun letterRows(): List<View> {
        val up = shift != Shift.OFF
        val r = currentLang.rows
        fun ch(s: String): TextView {
            val shown = if (up) s.uppercase() else s
            return letter(shown)
        }
        // Centre the second row when it has fewer keys than the first.
        val pad = if (r[1].length < r[0].length) listOf(spacer(0.5f)) else emptyList()
        return listOf(
            row(r[0].map { ch(it.toString()) }),
            row(pad + r[1].map { ch(it.toString()) } + pad),
            row(
                listOf(shiftKey(1.5f)) +
                    r[2].map { ch(it.toString()) } +
                    listOf(fn("⌫", 1.5f, funcStyle, 22f, repeat = true, run = ::backspace))
            ),
            bottomRow(toggle = "?123") { page = Page.SYMBOLS; rebuild() },
        )
    }

    private fun symbolRows(): List<View> = listOf(
        row("1234567890".map { letter(it.toString()) }),
        row("@#\$_&-+()/".map { letter(it.toString()) }),
        row(
            listOf(fn("=\\<", 1.5f, funcStyle, 18f) { type("=") }) +
                "*\"':;!?".map { letter(it.toString()) } +
                listOf(fn("⌫", 1.5f, funcStyle, 22f, repeat = true, run = ::backspace))
        ),
        bottomRow(toggle = "ABC") { page = Page.LETTERS; shift = Shift.OFF; rebuild() },
    )

    private fun bottomRow(toggle: String, onToggle: () -> Unit): View = row(
        listOf(
            fn(toggle, 1.5f, funcStyle, 17f, run = onToggle),
            fn("🌐", 1f, funcStyle, 18f, run = ::nextLanguage),
            fn(currentLang.name, 3.5f, letterStyle, 15f, run = ::space),
            key(",", 1f, letterStyle, 20f, K.Ch(",")),
            key(".", 1f, letterStyle, 20f, K.Ch(".")),
            fn(enterLabel(), 1.5f, enterStyle, 17f, run = ::enter),
        )
    )

    private fun shiftKey(weight: Float): TextView {
        val label = when (shift) {
            Shift.OFF -> "⇧"
            Shift.ONCE -> "⬆"
            Shift.LOCK -> "⇪"
        }
        return fn(label, weight, funcStyle, 22f, run = ::toggleShift)
    }

    private fun letter(s: String): TextView = key(s, 1f, letterStyle, 22f, K.Ch(s))

    private fun row(views: List<View>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        views.forEach { addView(it) }
    }

    private fun spacer(weight: Float): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, weight)
    }

    private fun key(label: String, weight: Float, style: Style, textSp: Float, tag: K): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = textSp
            setTextColor(style.text)
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(style.fill)
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(50), weight).apply {
                setMargins(dp(3), dp(4), dp(3), dp(4))
            }
            isSoundEffectsEnabled = false
            this.tag = tag
            keys.add(this)
        }

    private fun fn(
        label: String,
        weight: Float,
        style: Style,
        textSp: Float,
        repeat: Boolean = false,
        run: () -> Unit,
    ): TextView = key(label, weight, style, textSp, K.Fn(run, repeat))

    // ------------------------------------------------------------- touch

    /** One touch handler for the whole keyboard: hit-tests keys so swipes can cross them. */
    private fun onTouch(e: MotionEvent) {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val k = keyAt(e.x, e.y) ?: return
                downKey = k
                path.clear()
                swiping = false
                animatePress(k, true)
                k.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                when (val t = k.tag) {
                    is K.Ch -> {
                        swipeCaps = shift != Shift.OFF
                        type(t.s)
                        path.append(t.s.lowercase())
                    }
                    is K.Fn -> {
                        t.run()
                        if (t.repeat) startRepeat(t.run)
                    }
                    else -> {}
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (downKey?.tag !is K.Ch) return
                val target = keyAt(e.x, e.y) ?: return
                val ch = (target.tag as? K.Ch)?.s?.lowercase() ?: return
                if (path.isEmpty() || path[path.length - 1] != ch[0]) {
                    path.append(ch[0])
                    if (path.toSet().size >= 3) swiping = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                stopRepeat()
                downKey?.let { animatePress(it, false) }
                if (swiping) finishSwipe()
                downKey = null
                swiping = false
            }
        }
    }

    private fun keyAt(x: Float, y: Float): TextView? {
        val m = dp(4).toFloat()
        var best: TextView? = null
        var bestD = Float.MAX_VALUE
        for (k in keys) {
            val (kx, ky) = offsetInRoot(k)
            if (x < kx - m || x > kx + k.width + m || y < ky - m || y > ky + k.height + m) continue
            val d = (x - (kx + k.width / 2f)) * (x - (kx + k.width / 2f)) +
                (y - (ky + k.height / 2f)) * (y - (ky + k.height / 2f))
            if (d < bestD) {
                bestD = d
                best = k
            }
        }
        return best
    }

    private fun offsetInRoot(v: View): Pair<Float, Float> {
        var x = v.left.toFloat()
        var y = v.top.toFloat()
        var p = v.parent as? View
        while (p != null && p !== root) {
            x += p.left
            y += p.top
            p = p.parent as? View
        }
        return x to y
    }

    private fun animatePress(v: View, down: Boolean) {
        val s = if (down) 0.9f else 1f
        v.animate().scaleX(s).scaleY(s).setDuration(if (down) 50 else 90).start()
    }

    private fun startRepeat(action: () -> Unit) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                action()
                handler.postDelayed(this, 45)
            }
        }
        repeater = r
        handler.postDelayed(r, 400)
    }

    private fun stopRepeat() {
        repeater?.let { handler.removeCallbacks(it) }
        repeater = null
    }

    // ------------------------------------------------------------- swipe typing

    private fun finishSwipe() {
        val ic = currentInputConnection ?: return
        val word = decodeSwipe(path.toString()) ?: return // no match: keep the letter already typed
        // The first letter was typed on touch-down; replace it with the whole word.
        ic.deleteSurroundingText(1, 0)
        val out = if (swipeCaps) word.replaceFirstChar { it.uppercaseChar() } else word
        ic.commitText("$out ", 1)
    }

    private fun decodeSwipe(seq: String): String? {
        val words = currentLang.words
        if (words.isEmpty() || seq.length < 3) return null
        val first = seq.first()
        val last = seq.last()
        return words.split(' ').firstOrNull { w ->
            val k = stripAccents(w)
            k.length >= 2 &&
                k.first() == first &&
                k.last() == last &&
                k.length * 3 >= seq.length &&
                isSubsequence(k, seq)
        }
    }

    private fun stripAccents(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    private fun isSubsequence(w: String, s: String): Boolean {
        var i = 0
        for (c in s) if (i < w.length && c == w[i]) i++
        return i == w.length
    }

    // ------------------------------------------------------------- actions

    private fun type(s: String) {
        currentInputConnection?.commitText(s, 1)
        if (shift == Shift.ONCE) {
            shift = Shift.OFF
            rebuild()
        }
    }

    private fun space() {
        val ic = currentInputConnection ?: return
        ic.commitText(" ", 1)
        // After ". " / "! " / "? " capitalise the next letter.
        val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
        if (shift == Shift.OFF && before.length == 2 && before[1] == ' ' && before[0] in ".!?") {
            shift = Shift.ONCE
            rebuild()
        }
    }

    private fun backspace() {
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    private fun toggleShift() {
        val now = System.currentTimeMillis()
        shift = when {
            now - lastShiftTap < 400 -> Shift.LOCK
            shift == Shift.OFF -> Shift.ONCE
            else -> Shift.OFF
        }
        lastShiftTap = now
        rebuild()
    }

    private fun nextLanguage() {
        layoutIndex = (layoutIndex + 1) % LANGS.size
        prefs.edit().putInt("layout", layoutIndex).apply()
        rebuild()
    }

    private fun enterLabel(): String {
        val a = (currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        return when (a) {
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_DONE -> "Done"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            else -> "↵"
        }
    }

    private fun enter() {
        val ic = currentInputConnection ?: return
        val opts = currentInputEditorInfo?.imeOptions ?: 0
        val action = opts and EditorInfo.IME_MASK_ACTION
        val noEnter = (opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noEnter && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
    }
}

/** ARGB literal helper: Kotlin hex literals above Int.MAX_VALUE are Long. */
internal fun argb(v: Long): Int = v.toInt()
