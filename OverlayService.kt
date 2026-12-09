package com.wamda.app

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.util.TypedValue
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

class OverlayService : Service() {
    private val h = Handler(Looper.getMainLooper())
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private var cur: View? = null
    private var idx = 0
    private var flip = false
    private var alive = true

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val ch = "wamda"
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(ch, "ومضة", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, ch).setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("ومضة تعمل").setContentText("عباراتك تظهر على جوانب الشاشة")
            .setContentIntent(pi).setOngoing(true).build()
        ServiceCompat.startForeground(this, 1, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)

        val test = i?.action == "test"
        if (!Settings.canDrawOverlays(this) || (!test && !Store.bool(this, "run", false))) {
            stopSelf(); return START_NOT_STICKY
        }
        h.removeCallbacksAndMessages(null); clear()
        if (test) show(i?.getStringExtra("t") ?: "مرحباً من ومضة ✨", i?.getIntExtra("c", 0) ?: 0) {
            if (Store.bool(this, "run", false)) cycle() else stopSelf()
        } else cycle()
        return START_STICKY
    }

    private fun cycle() {
        if (!alive) return
        val list = Store.msgs(this).filter { it.on && it.text.isNotBlank() }
        if (list.isEmpty()) { h.postDelayed({ cycle() }, 3000); return }
        val m = if (Store.bool(this, "rnd", false)) list.random() else list[idx++ % list.size]
        show(m.text, m.col) { h.postDelayed({ cycle() }, Store.int(this, "gap", 8) * 1000L) }
    }

    private fun show(text: String, col: Int, done: () -> Unit) {
        if (!alive) return
        val dm = resources.displayMetrics
        val right = when (Store.int(this, "side", 2)) { 0 -> true; 1 -> false; else -> { flip = !flip; flip } }
        val pos = Store.int(this, "pos", 1)
        val root = FrameLayout(this)
        val b = LayoutInflater.from(this).inflate(R.layout.banner, root, false) as LinearLayout
        Look.style(this, b, text, col)
        b.findViewById<TextView>(R.id.bt).maxWidth = (dm.widthPixels * 0.72).toInt()
        root.addView(b, FrameLayout.LayoutParams(-2, -2, if (right) Gravity.RIGHT else Gravity.LEFT)
            .apply { setMargins(dp(10), 0, dp(10), 0) })
        val wl = WindowManager.LayoutParams(-1, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT)
        wl.gravity = when (pos) { 0 -> Gravity.TOP; 1 -> Gravity.CENTER_VERTICAL; else -> Gravity.BOTTOM }
        wl.y = if (pos == 1) 0 else dp(90)
        val off = dm.widthPixels.toFloat() * (if (right) 1 else -1)
        b.translationX = off; b.alpha = 0f
        wm.addView(root, wl); cur = root
        b.animate().translationX(0f).alpha(1f).setDuration(450).setInterpolator(DecelerateInterpolator()).start()
        h.postDelayed({
            b.animate().translationX(off).alpha(0f).setDuration(400)
                .withEndAction { clear(); done() }.start()
        }, 450 + Store.int(this, "dur", 6) * 1000L)
    }

    private fun clear() { cur?.let { runCatching { wm.removeView(it) } }; cur = null }

    override fun onDestroy() { alive = false; h.removeCallbacksAndMessages(null); clear(); super.onDestroy() }
}
