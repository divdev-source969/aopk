package app.aopk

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

/**
 * Gboard-style keyboard. Pure Views (no Compose) so it shows up instantly on every keypress.
 * Real background blur needs Android 12+ (window blur); Android 11 gets a translucent glass gradient.
 */
class KeyboardService : InputMethodService() {

    private enum class Page { LETTERS, SYMBOLS }
    private enum class Shift { OFF, ONCE, LOCK }

    private class Style(val fill: Int, val text: Int)

    private val handler = Handler(Looper.getMainLooper())
    private var page = Page.LETTERS
    private var shift = Shift.OFF
    private var lastShiftTap = 0L
    private var repeater: Runnable? = null
    private lateinit var root: LinearLayout

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * density).toInt()

    private val letterStyle = Style(argb(0x40FFFFFFL), argb(0xFFFFFFFFL))
    private val funcStyle = Style(argb(0x2E7FE3D8L), argb(0xFF9CF0E4L))
    private val enterStyle = Style(argb(0xFF6C7BFFL), argb(0xFFFFFFFFL))

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.window?.let {
                it.setBackgroundDrawableResource(android.R.color.transparent)
                it.setBackgroundBlurRadius(dp(24))
            }
        }
    }

    override fun onCreateInputView(): View {
        val r = dp(18).toFloat()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(10), dp(4), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(argb(0xB3121A36L), argb(0xE6080B18L)),
            ).apply { cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) }
        }
        rebuild()
        return root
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
        root.removeAllViews()
        val rows = if (page == Page.LETTERS) letterRows() else symbolRows()
        rows.forEach { root.addView(it) }
    }

    private fun letterRows(): List<View> {
        val up = shift != Shift.OFF
        fun k(s: String) = if (up) s.uppercase() else s
        return listOf(
            row("qwertyuiop".map { letter(k(it.toString())) }),
            row(listOf(spacer(0.5f)) + "asdfghjkl".map { letter(k(it.toString())) } + listOf(spacer(0.5f))),
            row(
                listOf(shiftKey(1.5f)) +
                    "zxcvbnm".map { letter(k(it.toString())) } +
                    listOf(key("⌫", 1.5f, funcStyle, 22f, ::backspace, repeat = true))
            ),
            bottomRow(toggle = "?123") { page = Page.SYMBOLS; rebuild() },
        )
    }

    private fun symbolRows(): List<View> = listOf(
        row("1234567890".map { letter(it.toString()) }),
        row("@#$_&-+()/".map { letter(it.toString()) }),
        row(
            listOf(key("=\\<", 1.5f, funcStyle, 18f, { type("=") })) +
                "*\"':;!?".map { letter(it.toString()) } +
                listOf(key("⌫", 1.5f, funcStyle, 22f, ::backspace, repeat = true))
        ),
        bottomRow(toggle = "ABC") { page = Page.LETTERS; shift = Shift.OFF; rebuild() },
    )

    private fun bottomRow(toggle: String, onToggle: () -> Unit): View = row(
        listOf(
            key(toggle, 1.5f, funcStyle, 17f, onToggle),
            key(",", 1f, letterStyle, 20f, { type(",") }),
            key(" ", 4f, letterStyle, 16f, ::space),
            key(".", 1f, letterStyle, 20f, { type(".") }),
            key(enterLabel(), 1.5f, enterStyle, 17f, ::enter),
        )
    )

    private fun shiftKey(weight: Float): TextView {
        val label = when (shift) {
            Shift.OFF -> "⇧"
            Shift.ONCE -> "⬆"
            Shift.LOCK -> "⇪"
        }
        return key(label, weight, funcStyle, 22f, ::toggleShift)
    }

    private fun letter(s: String): TextView = key(s, 1f, letterStyle, 22f, { type(s) })

    private fun row(views: List<View>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        views.forEach { addView(it) }
    }

    private fun spacer(weight: Float): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, weight)
    }

    // ------------------------------------------------------------- keys

    private fun key(
        label: String,
        weight: Float,
        style: Style,
        textSp: Float,
        onPress: () -> Unit,
        repeat: Boolean = false,
    ): TextView = TextView(this).apply {
        text = label
        gravity = Gravity.CENTER
        textSize = textSp
        setTextColor(style.text)
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(style.fill)
        }
        layoutParams = LinearLayout.LayoutParams(0, dp(50), weight).apply {
            setMargins(dp(3), dp(4), dp(3), dp(4))
        }
        isSoundEffectsEnabled = false
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(50).start()
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onPress()
                    if (repeat) startRepeat(onPress)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
                    stopRepeat()
                }
            }
            true
        }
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
