package com.wamda.app

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils

object Look {
    class Theme(val name: String, b: String, a: String, t: String) {
        val bg = Color.parseColor(b); val accent = Color.parseColor(a); val text = Color.parseColor(t)
    }

    val themes = listOf(
        Theme("ليل ذهبي", "#F2121638", "#F5B942", "#FFFFFF"),
        Theme("زمرّدي", "#F20B3D2E", "#34D399", "#FFFFFF"),
        Theme("ياقوتي", "#F24A0D1F", "#FB7185", "#FFFFFF"),
        Theme("محيط", "#F20C3B5C", "#38BDF8", "#FFFFFF"),
        Theme("بنفسجي", "#F22E1065", "#C084FC", "#FFFFFF"),
        Theme("غروب", "#F27C2D12", "#FB923C", "#FFFFFF"),
        Theme("فحمي", "#F218181B", "#E4E4E7", "#FFFFFF"),
        Theme("ذهب ملكي", "#F21C1917", "#FACC15", "#FDE68A"),
        Theme("ورقي", "#FFFFFDF5", "#D97706", "#1B1F3B"),
        Theme("نعناع", "#FFECFDF5", "#059669", "#064E3B"),
        Theme("سماوي", "#FFE0F2FE", "#0284C7", "#0C4A6E"),
        Theme("وردي", "#FFFCE7F3", "#DB2777", "#500724")
    )

    // الفهرس 0 = حسب السمة
    val palette = intArrayOf(0, Color.parseColor("#C62828"), Color.parseColor("#EF6C00"),
        Color.parseColor("#2E7D32"), Color.parseColor("#00838F"), Color.parseColor("#1565C0"),
        Color.parseColor("#6A1B9A"), Color.parseColor("#C2185B"))

    val fonts = listOf(
        "كايرو" to "cairo.ttf", "تجوّل" to "tajawal.ttf", "أميري" to "amiri.ttf",
        "المراعي" to "almarai.ttf", "شانغا" to "changa.ttf", "المسيري" to "elmessiri.ttf",
        "ريم كوفي" to "reemkufi.ttf", "لاليزار" to "lalezar.ttf", "هرمتان" to "harmattan.ttf",
        "لطيف" to "lateef.ttf", "شهرزاد" to "scheherazade.ttf", "عارف رقعة" to "arefruqaa.ttf",
        "مدى" to "mada.ttf", "مركزي" to "markazi.ttf", "روبيك" to "rubik.ttf",
        "نوتو كوفي" to "kufi.ttf", "فايبز" to "vibes.ttf"
    )

    private val cache = HashMap<String, Typeface>()

    fun font(c: Context, i: Int): Typeface {
        val f = fonts[i.coerceIn(0, fonts.size - 1)].second
        return cache.getOrPut(f) {
            runCatching { Typeface.createFromAsset(c.assets, "fonts/$f") }.getOrDefault(Typeface.DEFAULT)
        }
    }

    /** يطبّق السمة والخط والحجم واللون على البانر (يُستعمل في الخدمة وفي المعاينة). */
    fun style(c: Context, b: LinearLayout, text: String, col: Int) {
        val th = themes[Store.int(c, "theme", 0).coerceIn(0, themes.size - 1)]
        var bg = th.bg; var acc = th.accent; var tc = th.text
        if (col in 1 until palette.size) {
            bg = palette[col]
            tc = if (ColorUtils.calculateLuminance(bg) > 0.55) Color.parseColor("#1B1F3B") else Color.WHITE
            acc = tc
        }
        b.background = GradientDrawable().apply {
            setColor(bg); cornerRadius = c.dp(18).toFloat(); setStroke(c.dp(1), ColorUtils.setAlphaComponent(acc, 0x99))
        }
        b.findViewById<View>(R.id.bar).setBackgroundColor(acc)
        b.findViewById<TextView>(R.id.bt).apply {
            this.text = text; setTextColor(tc)
            typeface = font(c, Store.int(c, "font", 0))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, Store.int(c, "size", 18).toFloat())
        }
    }
}
