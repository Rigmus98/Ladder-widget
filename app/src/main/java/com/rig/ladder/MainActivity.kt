package com.rig.ladder

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private val inputs = mutableMapOf<String, EditText>()
    private lateinit var list: LinearLayout
    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun card(color: Int = 0xFF0E1846.toInt(), stroke: Int = 0xFF2A3570.toInt()) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(16).toFloat(); setStroke(dp(1), stroke) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = 0xFF0B1026.toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(20), dp(16), dp(40)) }
        root.addView(TextView(this).apply { text = "\$30K Ladder"; setTextColor(0xFF3EE07A.toInt()); textSize = 28f; setTypeface(typeface, 1) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        root.addView(TextView(this).apply { text = "Tonight's numbers (leave blank if you don't own it)"; setTextColor(0xFFE6ECFF.toInt()); textSize = 17f
            setTypeface(typeface, 1); setPadding(0, dp(22), 0, dp(8)) })
        val sp = Ladder.prefs(this)
        if (!sp.contains("k5")) sp.edit().putString("k5", "5079").putString("safe", "0").putString("counted", "0").apply()
        for ((k, label) in Ladder.FIELDS) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(4), 0, dp(4)) }
            row.addView(TextView(this).apply { text = label; setTextColor(0xFF8E9BC9.toInt()); textSize = 15f }, LinearLayout.LayoutParams(0, -2, 1f))
            val e = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(sp.getString(k, "")); setTextColor(Color.WHITE); setHintTextColor(0xFF4A5590.toInt()); hint = "—"
                gravity = Gravity.END; background = card(0xFF050A22.toInt()); setPadding(dp(12), dp(10), dp(12), dp(10)) }
            inputs[k] = e; row.addView(e, LinearLayout.LayoutParams(dp(140), -2))
            root.addView(row)
        }
        root.addView(Button(this).apply { text = "Save & update widget"; setTextColor(0xFF04202A.toInt()); textSize = 16f
            background = card(0xFF3EE07A.toInt(), 0xFF3EE07A.toInt())
            setOnClickListener {
                val ed = sp.edit(); for ((k, e) in inputs) { val t = e.text.toString().trim(); if (t.isEmpty()) ed.remove(k) else ed.putString(k, t) }
                ed.apply(); LadderWidget.refresh(this@MainActivity); render()
                Toast.makeText(this@MainActivity, "Saved", Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(16) })
        root.addView(TextView(this).apply { text = "Add the widget: long-press your home screen → Widgets → \$30K Ladder."
            setTextColor(0xFF8E9BC9.toInt()); textSize = 13f; setPadding(0, dp(12), 0, 0) })
        setContentView(ScrollView(this).apply { setBackgroundColor(0xFF0B1026.toInt()); addView(root) })
        render()
    }

    private fun render() {
        val r = Ladder.compute(this)
        list.removeAllViews()
        list.addView(TextView(this).apply { text = "Overall ${(r.overall * 100).toInt()}% · ${r.cleared} of ${r.steps.size} cleared · \$30K by ${Ladder.eta(this@MainActivity)} at 3%/day"
            setTextColor(0xFFE6ECFF.toInt()); textSize = 16f; setPadding(0, dp(4), 0, dp(12)) })
        r.steps.forEachIndexed { i, s ->
            val done = s.p >= 1; val now = i == r.cur && !done
            val accent = if (now) 0xFFFFC93C.toInt() else 0xFF3EE07A.toInt()
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12))
                background = card(stroke = if (now) 0xFFFFC93C.toInt() else if (done) 0xFF1E7A45.toInt() else 0xFF2A3570.toInt())
                alpha = if (!done && !now) .6f else 1f }
            val tag = if (done) "CLEARED ✓" else if (now) "NOW" else "LOCKED"
            box.addView(TextView(this).apply { text = "${i + 1}. ${s.title}   ·   $tag"; setTextColor(0xFFE6ECFF.toInt()); textSize = 14f; setTypeface(typeface, 1) })
            box.addView(TextView(this).apply { text = "${(s.p * 100).toInt()}%"; setTextColor(accent); textSize = 26f; setTypeface(typeface, 1) })
            box.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 1000; progress = (s.p * 1000).toInt()
                progressDrawable = resources.getDrawable(if (now) R.drawable.bar_yellow else R.drawable.bar_green, null) }, LinearLayout.LayoutParams(-1, dp(8)))
            box.addView(TextView(this).apply { text = "${Ladder.money(s.have)} of ${Ladder.money(s.need)} · ${s.left}"; setTextColor(0xFF8E9BC9.toInt()); textSize = 13f
                setPadding(0, dp(4), 0, 0) })
            list.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
    }
}
