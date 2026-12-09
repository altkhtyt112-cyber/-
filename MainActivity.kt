package com.wamda.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {
    private lateinit var list: MutableList<Msg>
    private lateinit var adapter: MsgAdapter
    private lateinit var btn: MaterialButton
    private lateinit var status: TextView
    private lateinit var empty: View
    private val notifPerm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { startSvc() }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        btn = findViewById(R.id.btnToggle); status = findViewById(R.id.status); empty = findViewById(R.id.empty)
        list = Store.msgs(this)
        adapter = MsgAdapter(list, { edit(it) }, { confirmDelete(it) }, { Store.save(this, list) })
        findViewById<RecyclerView>(R.id.rv).apply { layoutManager = LinearLayoutManager(context); adapter = this@MainActivity.adapter }
        btn.setOnClickListener { if (Store.bool(this, "run", false)) stopSvc() else start() }
        findViewById<View>(R.id.btnOptions).setOnClickListener { startActivity(Intent(this, OptionsActivity::class.java)) }
        findViewById<View>(R.id.btnTest).setOnClickListener { test() }
        findViewById<View>(R.id.fab).setOnClickListener { edit(null) }
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun refresh() {
        val run = Store.bool(this, "run", false)
        btn.text = if (run) "⏹ إيقاف ومضة" else "▶ تشغيل ومضة"
        status.text = if (run) "● تعمل الآن" else "○ متوقفة"
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun hasOverlay(): Boolean {
        if (Settings.canDrawOverlays(this)) return true
        Toast.makeText(this, "فعّل «العرض فوق التطبيقات الأخرى» لـ ومضة ثم ارجع", Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        return false
    }

    private fun start() {
        if (!hasOverlay()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS); return
        }
        startSvc()
    }

    private fun startSvc() {
        Store.setBool(this, "run", true)
        ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
        refresh()
    }

    private fun stopSvc() {
        Store.setBool(this, "run", false)
        stopService(Intent(this, OverlayService::class.java))
        refresh()
    }

    private fun test() {
        if (!hasOverlay()) return
        val f = list.firstOrNull { it.on }
        ContextCompat.startForegroundService(this,
            Intent(this, OverlayService::class.java).setAction("test")
                .putExtra("t", f?.text ?: "مرحباً من ومضة ✨").putExtra("c", f?.col ?: 0))
    }

    private fun edit(m: Msg?) {
        val et = EditText(this).apply {
            setText(m?.text ?: ""); hint = "اكتب العبارة هنا…"; minLines = 2
            gravity = Gravity.TOP or Gravity.START
        }
        var sel = m?.col ?: 0
        val dots = Look.palette.indices.map { View(this) }
        val row = LinearLayout(this).apply { setPadding(0, dp(8), 0, 0) }
        fun paint() = dots.forEachIndexed { i, v ->
            v.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (i == 0) Color.parseColor("#E5E7EB") else Look.palette[i])
                setStroke(dp(if (i == sel) 3 else 1), Color.parseColor(if (i == sel) "#1B1F3B" else "#9CA3AF"))
            }
        }
        dots.forEachIndexed { i, v ->
            v.layoutParams = LinearLayout.LayoutParams(dp(24), dp(24)).apply { marginEnd = dp(6) }
            v.setOnClickListener { sel = i; paint() }; row.addView(v)
        }
        paint()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), 0)
            addView(et)
            addView(TextView(context).apply { text = "لون العبارة (الرمادي = حسب السمة)"; setPadding(0, dp(14), 0, 0) })
            addView(row)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(if (m == null) "عبارة جديدة" else "تعديل العبارة").setView(box)
            .setPositiveButton("حفظ") { _, _ ->
                val t = et.text.toString().trim()
                if (t.isNotEmpty()) {
                    if (m == null) list.add(0, Msg(System.currentTimeMillis(), t, true, sel)) else { m.text = t; m.col = sel }
                    Store.save(this, list); adapter.notifyDataSetChanged(); refresh()
                }
            }.setNegativeButton("إلغاء", null).show()
    }

    private fun confirmDelete(m: Msg) {
        MaterialAlertDialogBuilder(this).setTitle("حذف العبارة؟").setMessage(m.text)
            .setPositiveButton("حذف") { _, _ ->
                list.remove(m); Store.save(this, list); adapter.notifyDataSetChanged(); refresh()
            }.setNegativeButton("إلغاء", null).show()
    }
}

class MsgAdapter(
    private val l: List<Msg>, private val onEdit: (Msg) -> Unit,
    private val onDel: (Msg) -> Unit, private val onChange: () -> Unit
) : RecyclerView.Adapter<MsgAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val t: TextView = v.findViewById(R.id.tvText)
        val sw: MaterialSwitch = v.findViewById(R.id.sw)
        val ed: View = v.findViewById(R.id.btnEdit)
        val del: View = v.findViewById(R.id.btnDel)
    }
    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(LayoutInflater.from(p.context).inflate(R.layout.item_msg, p, false))
    override fun getItemCount() = l.size
    override fun onBindViewHolder(h: VH, i: Int) {
        val m = l[i]
        h.t.text = m.text
        (h.itemView as MaterialCardView).apply {
            strokeColor = if (m.col > 0) Look.palette[m.col] else 0
            strokeWidth = if (m.col > 0) (2 * resources.displayMetrics.density).toInt() else 0
        }
        h.sw.setOnCheckedChangeListener(null); h.sw.isChecked = m.on
        h.sw.setOnCheckedChangeListener { _, c -> m.on = c; onChange() }
        h.ed.setOnClickListener { onEdit(m) }; h.del.setOnClickListener { onDel(m) }
    }
}
