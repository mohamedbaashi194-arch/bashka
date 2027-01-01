package com.bashkastudio.nobel

import android.app.Activity
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.random.Random

val GOLD = Color.parseColor("#F5A623")
val GOLD2 = Color.parseColor("#FF9B28")
val PANEL = Color.parseColor("#160B26")
val CARD = Color.parseColor("#241335")
val MUTED = Color.parseColor("#B9A8CC")

fun rounded(color: Int, radius: Float, stroke: Int = 0, strokeColor: Int = GOLD): GradientDrawable {
    val d = GradientDrawable(); d.setColor(color); d.cornerRadius = radius
    if (stroke > 0) d.setStroke(stroke, strokeColor); return d
}

class BoardView(ctx: android.content.Context) : View(ctx) {
    var red = intArrayOf(-1, -1, -1, -1)
    var blue = intArrayOf(-1, -1, -1, -1)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onMeasure(w: Int, h: Int) { val s = MeasureSpec.getSize(w); setMeasuredDimension(s, s) }
    private fun cellPos(i: Int, n: Int): Pair<Int, Int> {
        // 52 cells around perimeter of 14x14
        return when {
            i < 14 -> Pair(i, 0)
            i < 27 -> Pair(13, i - 13)
            i < 40 -> Pair(39 - i, 13)
            else -> Pair(0, 52 - i)
        }
    }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val n = 14; val cell = width.toFloat() / n
        p.style = Paint.Style.FILL; p.color = Color.parseColor("#2A1545")
        c.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 36f, 36f, p)
        for (i in 0 until 52) {
            val (x, y) = cellPos(i, n)
            p.color = when (i % 13) { 0 -> Color.parseColor("#7A4A12"); else -> Color.parseColor("#1E1033") }
            c.drawRoundRect(x * cell + 3, y * cell + 3, (x + 1) * cell - 3, (y + 1) * cell - 3, 10f, 10f, p)
            p.color = GOLD; p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f
            c.drawRoundRect(x * cell + 3, y * cell + 3, (x + 1) * cell - 3, (y + 1) * cell - 3, 10f, 10f, p)
            p.style = Paint.Style.FILL
        }
        p.color = Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = cell * 0.85f; c.drawText("🔥", width / 2f, height / 2f - cell * 0.4f, p)
        p.textSize = cell * 0.55f; p.color = GOLD
        c.drawText("NOBEL", width / 2f, height / 2f + cell * 0.55f, p)
        c.drawText("LUDO", width / 2f, height / 2f + cell * 1.25f, p)
        fun pawn(pos: Int, idx: Int, color: Int, baseX: Float, baseY: Float) {
            val cx: Float; val cy: Float
            if (pos < 0 || pos >= 51) {
                cx = width * baseX + (idx % 2) * cell * 1.1f
                cy = height * baseY + (idx / 2) * cell * 1.1f
            } else {
                val (x, y) = cellPos(pos, n); cx = (x + 0.5f) * cell; cy = (y + 0.5f) * cell
            }
            p.color = color; c.drawCircle(cx, cy, cell * 0.38f, p)
            p.color = Color.WHITE; p.style = Paint.Style.STROKE; p.strokeWidth = 3f
            c.drawCircle(cx, cy, cell * 0.38f, p); p.style = Paint.Style.FILL
            p.textSize = cell * 0.45f; c.drawText("${idx + 1}", cx, cy + cell * 0.16f, p)
        }
        for (i in 0..3) pawn(red[i], i, Color.parseColor("#E53935"), 0.16f, 0.16f)
        for (i in 0..3) pawn(blue[i], i, Color.parseColor("#1E88E5"), 0.68f, 0.68f)
    }
}

class FloatingService : Service() {
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private var diceView: TextView? = null
    private val history = mutableListOf<Int>()
    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val ctx = this
        fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
        val root = LinearLayout(ctx); root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(14), dp(10), dp(14), dp(10)); root.gravity = Gravity.CENTER
        root.background = rounded(PANEL, 48f, 3)
        val title = TextView(ctx); title.text = "🔥 NOBEL STAR LUDO v2.0"
        title.setTextColor(GOLD); title.textSize = 13f; title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER; root.addView(title)
        val dice = TextView(ctx); dice.text = "🎲  ?"; dice.setTextColor(Color.WHITE)
        dice.textSize = 42f; dice.typeface = Typeface.DEFAULT_BOLD; dice.gravity = Gravity.CENTER
        root.addView(dice); diceView = dice
        val hint = TextView(ctx); hint.text = "Tap = ROLL  •  Drag = move\nLong-press = close"
        hint.setTextColor(MUTED); hint.textSize = 11f; hint.gravity = Gravity.CENTER; root.addView(hint)
        val undo = Button(ctx); undo.text = "↩ UNDO"
        undo.setTextColor(Color.BLACK); undo.background = rounded(GOLD, 40f)
        undo.setOnClickListener {
            if (history.isNotEmpty()) {
                history.removeAt(history.size - 1)
                dice.text = if (history.isEmpty()) "🎲  ?" else "🎲  ${history.last()}"
                Toast.makeText(ctx, "Undo: ${history.joinToString(" ")}", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(undo)
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val params = WindowManager.LayoutParams(
            dp(220), WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START; params.x = dp(16); params.y = dp(120)
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        val handler = Handler(Looper.getMainLooper())
        val longPress = Runnable { stopSelf() }
        root.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y; moved = false
                    handler.postDelayed(longPress, 650); true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (abs(dx) > 18 || abs(dy) > 18) { moved = true; handler.removeCallbacks(longPress) }
                    if (moved) { params.x = startX + dx.toInt(); params.y = startY + dy.toInt(); wm.updateViewLayout(root, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPress)
                    if (!moved) {
                        val v = Random.nextInt(1, 7); history.add(v); dice.text = "🎲  $v"
                    }
                    true
                }
                else -> false
            }
        }
        panel = root
        try { wm.addView(root, params) } catch (ex: Exception) { stopSelf() }
    }
    override fun onDestroy() { panel?.let { try { wm.removeView(it) } catch (e: Exception) {} }; super.onDestroy() }
}

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var red = intArrayOf(-1, -1, -1, -1)
    private var blue = intArrayOf(-1, -1, -1, -1)
    private var dice = 0
    private var awaiting = false
    private var smart = "Off"
    private var guest = Random.nextInt(1000, 9999)
    private val history = mutableListOf<String>()
    private data class Snap(val r: IntArray, val b: IntArray, val d: Int)
    private val stack = mutableListOf<Snap>()

    private lateinit var board: BoardView
    private lateinit var diceText: TextView
    private lateinit var status: TextView
    private lateinit var historyText: TextView
    private lateinit var undoSwitch: Switch
    private val pawnBtns = mutableListOf<Button>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tv(t: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val x = TextView(this); x.text = t; x.textSize = size; x.setTextColor(color)
        if (bold) x.typeface = Typeface.DEFAULT_BOLD; return x
    }
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    private fun featureRow(parent: LinearLayout, title: String, sub: String, control: View) {
        val row = LinearLayout(this); row.orientation = LinearLayout.HORIZONTAL; row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(16), dp(12), dp(16), dp(12)); row.background = rounded(CARD, 36f, 1, Color.parseColor("#4A2A6B"))
        val lp = LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(5), 0, dp(5)); row.layoutParams = lp
        val col = LinearLayout(this); col.orientation = LinearLayout.VERTICAL
        col.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        col.addView(tv(title, 17f, Color.WHITE, true)); col.addView(tv(sub, 12f, MUTED))
        row.addView(col); row.addView(control); parent.addView(row)
    }
    private fun goldBtn(t: String): Button {
        val b = Button(this); b.text = t; b.setTextColor(Color.BLACK); b.typeface = Typeface.DEFAULT_BOLD
        b.background = rounded(GOLD, 44f); b.setPadding(dp(18), dp(6), dp(18), dp(6)); return b
    }
    private fun outlineBtn(t: String): Button {
        val b = Button(this); b.text = t; b.setTextColor(GOLD); b.typeface = Typeface.DEFAULT_BOLD
        b.background = rounded(Color.TRANSPARENT, 44f, 2); b.setPadding(dp(18), dp(6), dp(18), dp(6)); return b
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val scroll = ScrollView(this)
        val outer = LinearLayout(this); outer.orientation = LinearLayout.VERTICAL
        outer.setPadding(dp(10), dp(14), dp(10), dp(14))
        outer.background = rounded(Color.parseColor("#4A1166"), 0f)
        scroll.addView(outer)
        val panel = LinearLayout(this); panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(14), dp(14), dp(14), dp(14)); panel.background = rounded(PANEL, 56f, 3)
        outer.addView(panel)

        // Header
        val head = LinearLayout(this); head.orientation = LinearLayout.HORIZONTAL; head.gravity = Gravity.CENTER_VERTICAL
        head.addView(tv("🔥 ", 22f, GOLD, true))
        val ht = tv("NOBEL STAR LUDO", 19f, Color.WHITE, true)
        ht.layoutParams = LinearLayout.LayoutParams(0, -2, 1f); head.addView(ht)
        for (label in listOf("🌐 EN", "v2.0", "✕")) {
            val pill = tv(label, 13f, GOLD, true); pill.setPadding(dp(12), dp(6), dp(12), dp(6))
            pill.background = rounded(Color.TRANSPARENT, 40f, 2)
            val lp = LinearLayout.LayoutParams(-2, -2); lp.setMargins(dp(4), 0, 0, 0); pill.layoutParams = lp
            if (label == "✕") pill.setOnClickListener { moveTaskToBack(true) }
            head.addView(pill)
        }
        panel.addView(head)

        val feat = tv("🎛  FEATURES", 15f, GOLD, true)
        feat.setPadding(dp(16), dp(8), dp(16), dp(8)); feat.background = rounded(Color.TRANSPARENT, 40f, 2)
        val flp = LinearLayout.LayoutParams(-2, -2); flp.setMargins(0, dp(16), 0, dp(6)); feat.layoutParams = flp
        panel.addView(feat)

        undoSwitch = Switch(this); undoSwitch.isChecked = true
        undoSwitch.setOnCheckedChangeListener { _, on -> toast("Undo re-roll: ${if (on) "ON" else "OFF"}") }
        featureRow(panel, "Undo re-roll", "Undo, then roll: a fresh number every time", undoSwitch)

        val adsSwitch = Switch(this)
        adsSwitch.setOnCheckedChangeListener { _, _ -> toast("Ads ma jiraan app-kan gudihiisa") }
        featureRow(panel, "Disable ads", "Block interstitials, banners and app-open…", adsSwitch)

        val streamSwitch = Switch(this)
        streamSwitch.setOnCheckedChangeListener { _, on ->
            if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            toast("Stream Proof: ${if (on) "ON" else "OFF"}")
        }
        featureRow(panel, "Stream Proof", "Menu leaves the screen while you record", streamSwitch)

        // Smart play segmented
        val seg = LinearLayout(this); seg.orientation = LinearLayout.HORIZONTAL
        seg.background = rounded(Color.parseColor("#1E1033"), 44f)
        val segBtns = mutableListOf<TextView>()
        for (mode in listOf("Off", "Assist", "Auto")) {
            val b = tv(mode, 14f, MUTED, true); b.setPadding(dp(14), dp(8), dp(14), dp(8)); b.gravity = Gravity.CENTER
            b.setOnClickListener {
                smart = mode
                segBtns.forEach { it.background = null; it.setTextColor(MUTED) }
                b.background = rounded(GOLD, 44f); b.setTextColor(Color.BLACK)
                toast("Smart play: $mode")
                if (mode != "Off") updateStatus()
            }
            if (mode == "Off") { b.background = rounded(GOLD, 44f); b.setTextColor(Color.BLACK) }
            segBtns.add(b); seg.addView(b)
        }
        featureRow(panel, "Smart play", "Off · Assist · Auto", seg)

        val resetBtn = outlineBtn("RESET")
        resetBtn.setOnClickListener { resetGame() }
        featureRow(panel, "Reset Guest", "Clear local guest identity", resetBtn)

        val undoBtn = outlineBtn("UNDO")
        undoBtn.setOnClickListener { undo() }
        featureRow(panel, "Unlimited Undo", "Press the game's undo 12 times", undoBtn)

        // Simulator
        val simTitle = tv("🎲  LUDO SIMULATOR — gudaha ku ciyaar", 16f, GOLD, true)
        val slp = LinearLayout.LayoutParams(-1, -2); slp.setMargins(0, dp(18), 0, dp(8)); simTitle.layoutParams = slp
        panel.addView(simTitle)
        board = BoardView(this); panel.addView(board)
        diceText = tv("🎲  ?", 40f, Color.WHITE, true); diceText.gravity = Gravity.CENTER; panel.addView(diceText)
        status = tv("ROLL taabo. 6 = pawn soo saar, mar kale roll.", 14f, MUTED); status.gravity = Gravity.CENTER; panel.addView(status)

        val pawnRow = LinearLayout(this); pawnRow.orientation = LinearLayout.HORIZONTAL
        for (i in 0..3) {
            val b = outlineBtn("🔴 ${i + 1}")
            b.layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            b.setOnClickListener { movePawn(i) }
            pawnBtns.add(b); pawnRow.addView(b)
        }
        panel.addView(pawnRow)

        val actionRow = LinearLayout(this); actionRow.orientation = LinearLayout.HORIZONTAL
        val rollBtn = goldBtn("🎲 ROLL"); rollBtn.textSize = 18f
        rollBtn.layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
        rollBtn.setOnClickListener { if (!awaiting) roll() else toast("Pawn dooro marka hore") }
        val undoBtn2 = outlineBtn("↩ UNDO"); undoBtn2.textSize = 18f
        undoBtn2.layoutParams = LinearLayout.LayoutParams(0, dp(56), 1f)
        undoBtn2.setOnClickListener { undo() }
        actionRow.addView(rollBtn); actionRow.addView(undoBtn2); panel.addView(actionRow)

        val floatBtn = goldBtn("🔥 FLOATING PANEL"); floatBtn.textSize = 17f
        val fblp = LinearLayout.LayoutParams(-1, dp(56)); fblp.setMargins(0, dp(12), 0, dp(6)); floatBtn.layoutParams = fblp
        floatBtn.setOnClickListener { startFloating() }
        panel.addView(floatBtn)
        val fh = tv("Floating: tap = roll • drag = move • long-press = close", 12f, MUTED)
        fh.gravity = Gravity.CENTER; panel.addView(fh)

        historyText = tv("History: —", 13f, MUTED)
        val hlp = LinearLayout.LayoutParams(-1, -2); hlp.setMargins(0, dp(12), 0, dp(6)); historyText.layoutParams = hlp
        panel.addView(historyText)
        val foot = tv("Simulator gudaha app-ka oo keliya — Ludo Star server-kiisa ma beddelo. Bashka Studio", 11f, MUTED)
        foot.gravity = Gravity.CENTER; panel.addView(foot)

        setContentView(scroll)
        refresh()
    }

    private fun refresh() {
        board.red = red.copyOf(); board.blue = blue.copyOf(); board.invalidate()
        diceText.text = if (dice == 0) "🎲  ?" else "🎲  $dice"
        historyText.text = "History: " + if (history.isEmpty()) "—" else history.takeLast(10).joinToString("  ")
        for (i in 0..3) {
            val pos = when { red[i] < 0 -> "base"; red[i] >= 51 -> "HOME"; else -> "${red[i]}" }
            pawnBtns[i].text = "🔴${i + 1}:$pos"
        }
    }
    private fun movable(pawns: IntArray, d: Int): List<Int> =
        (0..3).filter { (pawns[it] < 0 && d == 6) || (pawns[it] in 0..50 && pawns[it] + d <= 51) }
    private fun best(pawns: IntArray, enemy: IntArray, d: Int): Int? {
        val m = movable(pawns, d); if (m.isEmpty()) return null
        return m.maxByOrNull { i ->
            val dest = if (pawns[i] < 0) 0 else pawns[i] + d
            var score = dest
            if (enemy.any { it == dest && dest < 51 }) score += 100
            if (pawns[i] < 0) score += 50
            if (dest == 51) score += 80
            score
        }
    }
    private fun updateStatus() {
        if (awaiting && smart != "Off") {
            val b = best(red, blue, dice)
            status.text = if (b != null) "Smart $smart: pawn ${b + 1} dhaqaaji" else status.text
        }
    }
    private fun roll() {
        stack.add(Snap(red.copyOf(), blue.copyOf(), dice))
        dice = Random.nextInt(1, 7)
        history.add("🔴$dice")
        val m = movable(red, dice)
        if (m.isEmpty()) {
            status.text = "🎲 $dice — pawn ma dhaqaaqi karo. Blue turn…"
            refresh()
            if (dice != 6) handler.postDelayed({ aiTurn() }, 800) else status.text = "🎲 6 — mar kale ROLL"
            return
        }
        awaiting = true
        status.text = "🎲 $dice — pawn dooro (${m.joinToString { "${it + 1}" }})"
        refresh(); updateStatus()
        if (smart == "Auto") handler.postDelayed({ best(red, blue, dice)?.let { movePawn(it) } }, 700)
    }
    private fun movePawn(i: Int) {
        if (!awaiting) { toast("ROLL marka hore"); return }
        if (i !in movable(red, dice)) { toast("Pawn ${i + 1} ma dhaqaaqi karo"); return }
        red[i] = if (red[i] < 0) 0 else red[i] + dice
        var msg = "🔴 Pawn ${i + 1} → ${if (red[i] >= 51) "HOME" else red[i].toString()}"
        for (j in 0..3) if (blue[j] == red[i] && red[i] < 51) { blue[j] = -1; msg += "  •  🔵${j + 1} waa la qabtay!" }
        awaiting = false; status.text = msg; refresh()
        if (red.all { it >= 51 }) { status.text = "🏆 Waad guulaysatay!"; return }
        if (dice == 6) status.text = "$msg  •  6! Mar kale ROLL"
        else handler.postDelayed({ aiTurn() }, 800)
    }
    private fun aiTurn() {
        val d = Random.nextInt(1, 7); history.add("🔵$d")
        val b = best(blue, red, d)
        if (b == null) { status.text = "🔵 $d — ma dhaqaaqi karo. ROLL taabo."; refresh(); return }
        blue[b] = if (blue[b] < 0) 0 else blue[b] + d
        var msg = "🔵 $d — pawn ${b + 1} → ${if (blue[b] >= 51) "HOME" else blue[b].toString()}"
        for (j in 0..3) if (red[j] == blue[b] && blue[b] < 51) { red[j] = -1; msg += "  •  🔴${j + 1} waa la qabtay!" }
        status.text = msg; refresh()
        if (blue.all { it >= 51 }) { status.text = "🔵 Blue waa guulaystay. RESET taabo."; return }
        if (d == 6) handler.postDelayed({ aiTurn() }, 800)
    }
    private fun undo() {
        if (stack.isEmpty()) { toast("Undo ma jiro"); return }
        val s = stack.removeAt(stack.size - 1)
        red = s.r; blue = s.b; dice = s.d; awaiting = false
        history.add("↩")
        status.text = "Undo waa dhacay"
        refresh()
        if (undoSwitch.isChecked) handler.postDelayed({ roll() }, 350)
    }
    private fun resetGame() {
        red = intArrayOf(-1, -1, -1, -1); blue = intArrayOf(-1, -1, -1, -1)
        dice = 0; awaiting = false; stack.clear(); history.clear()
        guest = Random.nextInt(1000, 9999)
        status.text = "Guest cusub: #$guest — ROLL taabo"
        refresh(); toast("Reset Guest: #$guest")
    }
    private fun startFloating() {
        if (!Settings.canDrawOverlays(this)) {
            toast("Allow display over other apps, kadib soo laabo")
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startService(Intent(this, FloatingService::class.java))
        toast("Floating panel waa furmay 🔥")
        moveTaskToBack(true)
    }
}
