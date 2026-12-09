package com.wamda.app

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider

class OptionsActivity : AppCompatActivity() {
    private lateinit var box: LinearLayout
    private lateinit var prev: FrameLayout

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(TextView(this).apply {
            text = "⚙ خياراتي"; textSize = 26f; setTextColor(Color.parseColor("#F5B942"))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setBackgroundResource(R.drawable.bg_header); setPadding(dp(24), dp(28), dp(24), dp(28))
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(14), dp(18), dp(14)) }
        val card = MaterialCardView(this).apply { radius = dp(20).toFloat(); addView(box) }
        root.addView(ScrollView(this).apply {
            setPadding(dp(16), dp(16), dp(16), dp(8)); clipToPadding = false; addView(card)
        }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(MaterialButton(this).apply {
            text = "تم"; setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(MATCH_PARENT, dp(58)).apply { setMargins(dp(16), dp(8), dp(16), dp(16)) })
        setContentView(root)

        prev = FrameLayout(this).apply { setPadding(0, dp(4), 0, dp(8)) }
        box.addView(label("معاينة"))
        box.addView(prev)
        toggle("السمة (${Look.themes.size})", "theme", 0, Look.themes.map { it.name })
        toggle("الخط (${Look.fonts.size})", "font", 0, Look.fonts.map { it.first }) { btn, i ->
            btn.typeface = Look.font(this, i)
        }
        slider("مدة ظهور العبارة", "dur", 2f, 30f, 6, "ثانية")
        slider("الفاصل بين العبارات", "gap", 2f, 120f, 8, "ثانية")
        slider("حجم الخط", "size", 12f, 30f, 18, "")
        toggle("جهة الظهور", "side", 2, listOf("يمين", "يسار", "بالتناوب"))
        toggle("موضع الظهور", "pos", 1, listOf("أعلى", "وسط", "أسفل"))
        sw("ترتيب عشوائي للعبارات", "rnd", false)
        sw("التشغيل تلقائياً بعد إعادة تشغيل الجوال", "boot", true)
        refreshPreview()
    }

    private fun refreshPreview() {
        prev.removeAllViews()
        val b = layoutInflater.inflate(R.layout.banner, prev, false) as LinearLayout
        Look.style(this, b, "هكذا ستبدو عباراتك ✨", 0)
        prev.addView(b)
    }

    private fun label(t: String) = TextView(this).apply {
        text = t; textSize = 16f; setTextColor(Color.parseColor("#1B1F3B")); setPadding(0, dp(12), 0, dp(4))
    }

    private fun sw(title: String, key: String, def: Boolean) {
        box.addView(MaterialSwitch(this).apply {
            text = title; isChecked = Store.bool(context, key, def)
            setOnCheckedChangeListener { _, c -> Store.setBool(context, key, c) }
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
    }

    private fun slider(title: String, key: String, min: Float, max: Float, def: Int, unit: String) {
        val tv = label("")
        val s = Slider(this).apply {
            valueFrom = min; valueTo = max; stepSize = 1f
            value = Store.int(this@OptionsActivity, key, def).toFloat().coerceIn(min, max)
        }
        fun upd(v: Float) { tv.text = "$title: ${v.toInt()} $unit" }
        upd(s.value)
        s.addOnChangeListener { _, v, _ -> upd(v); Store.setInt(this, key, v.toInt()); refreshPreview() }
        box.addView(tv); box.addView(s)
    }

    private fun toggle(title: String, key: String, def: Int, names: List<String>,
                       style: (MaterialButton, Int) -> Unit = { _, _ -> }) {
        box.addView(label(title))
        val many = names.size > 3
        val g = MaterialButtonToggleGroup(this).apply { isSingleSelection = true; isSelectionRequired = true }
        val btns = names.mapIndexed { i, n ->
            MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                id = View.generateViewId(); text = n; style(this, i)
                layoutParams = if (many) LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
                else LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            }
        }
        btns.forEach { g.addView(it) }
        g.check(btns[Store.int(this, key, def).coerceIn(0, btns.size - 1)].id)
        g.addOnButtonCheckedListener { _, id, checked ->
            if (checked) { Store.setInt(this, key, btns.indexOfFirst { it.id == id }); refreshPreview() }
        }
        if (many) box.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(g)
        }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        else box.addView(g, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }
}
