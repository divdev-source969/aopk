package app.aopk

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView

/** Launcher screen: walks the user through enabling and picking AOPK. */
class SetupActivity : Activity() {

    private fun px(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(24), px(96), px(24), px(24))
            setBackgroundColor(Color.parseColor("#080B18"))
        }
        col.addView(TextView(this).apply {
            text = "AOPK"
            textSize = 36f
            setTextColor(Color.WHITE)
        })
        col.addView(TextView(this).apply {
            text = "1. Tap Enable and switch AOPK on.\n2. Tap Switch keyboard and pick AOPK.\n3. Type anywhere."
            textSize = 16f
            setTextColor(Color.parseColor("#99FFFFFF"))
            setPadding(0, px(12), 0, px(8))
        })
        col.addView(button("Enable AOPK") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        col.addView(button("Switch keyboard") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        setContentView(col)
    }

    private fun button(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 17f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        setPadding(px(16), px(16), px(16), px(16))
        background = GradientDrawable().apply {
            cornerRadius = px(28).toFloat()
            setColor(Color.parseColor("#337C8CFF"))
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = px(16) }
        setOnClickListener { onClick() }
    }
}
