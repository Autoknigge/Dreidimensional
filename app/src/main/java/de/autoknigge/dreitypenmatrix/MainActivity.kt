package de.autoknigge.dreitypenmatrix

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat

/** 3D-Enneagramm: Nachschlagewerk und Test zur Enneagramm-Matrix (27 Konstellationen, 162 Varianten). */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val URL_APPS = "https://autoknigge.de/apps/"
        private const val URL_IMPRINT = "https://autoknigge.de/impressum"
        private const val URL_PRIVACY = "https://autoknigge.de/dreidimensional/datenschutz.html"
        private val GOLD = Color.parseColor("#D4AF37")
        private val INK = Color.parseColor("#F1EEDC")
        private val DIM = Color.parseColor("#B9C4BC")
        private val PANEL = Color.parseColor("#17301F")
        private val LINE = Color.parseColor("#2C4A38")
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }

    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var adManager: AdManager
    private lateinit var host: FrameLayout
    private val back = ArrayList<() -> Unit>()

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        prefs = getSharedPreferences("dreitypenmatrix", MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_screen)
        }
        Ui.insets(root)
        host = FrameLayout(this)
        root.addView(host, LinearLayout.LayoutParams(MATCH, 0, 1f))
        val adSettings = link("Werbe-Einstellungen", null)
        val footer = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(dp(4), 0, dp(4), 0) }
        footer.addView(link("Datenschutz", URL_PRIVACY))
        footer.addView(text("·", 12f, GOLD))
        footer.addView(link("Impressum", URL_IMPRINT))
        footer.addView(text("·", 12f, GOLD))
        footer.addView(adSettings)
        footer.addView(text("·", 12f, GOLD))
        footer.addView(link("Weitere Apps", URL_APPS))
        root.addView(footer, LinearLayout.LayoutParams(MATCH, WRAP))
        val adBox = FrameLayout(this).apply {
            setBackgroundResource(R.drawable.bg_ad)
            minimumHeight = dp(60)
        }
        root.addView(adBox, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(root)
        adManager = AdManager(this, adBox, adSettings, true, true) // Banner, Start-Anzeige, Anzeige nach dem Test
        showIntro { adManager.start() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (back.isEmpty()) { isEnabled = false; onBackPressedDispatcher.onBackPressed() } else back.removeAt(back.size - 1)()
            }
        })
        showHome()
    }

    // ------------------------------------------------------------------ Bausteine

    private fun text(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = t
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun link(label: String, url: String?) = text(label, 12f, GOLD).apply {
        paintFlags = paintFlags or Paint.UNDERLINE_TEXT_FLAG
        setPadding(dp(6), dp(8), dp(6), dp(8))
        maxLines = 1
        if (url != null) setOnClickListener { Ui.openUrl(this@MainActivity, url) }
    }

    private fun card(bg: Int = PANEL, stroke: Int = LINE) = GradientDrawable().apply {
        setColor(bg)
        setStroke(dp(1), stroke)
        cornerRadius = dp(14).toFloat()
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    // 3D-Kacheln wie im PDF-Profi: Farbe der Reihe nach (gelb, amber, rot, braun, oliv, grün, ocker)
    private var tileN = 0
    private val TILE_BG = intArrayOf(R.drawable.bg_tile_yellow, R.drawable.bg_tile_amber, R.drawable.bg_tile_red, R.drawable.bg_tile_brown,
        R.drawable.bg_tile_olive, R.drawable.bg_tile_gruen, R.drawable.bg_tile_ocker)
    private val TILE_DARK = booleanArrayOf(true, true, false, false, false, false, false)

    private fun bigButton(icon: String, title: String, sub: String, onClick: () -> Unit): View = LinearLayout(this).apply {
        val n = tileN++ % TILE_BG.size
        val dark = TILE_DARK[n]
        val c1 = Color.parseColor(if (dark) "#2A1A06" else "#FFE9A0")
        val c2 = Color.parseColor(if (dark) "#3A2509" else "#FFDC94")
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setBackgroundResource(TILE_BG[n])
        minimumHeight = dp(64)
        setPadding(dp(16), dp(6), dp(20), dp(11))
        isClickable = true
        setOnClickListener { onClick() }
        addView(text(icon, if (icon.length > 2) 15f else 26f, if (icon.length > 2) c1 else c1, icon.length > 2).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(dp(if (icon.length > 2) 52 else 48), WRAP))
        val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        col.addView(text(title, 17f, c1, true))
        if (sub.isNotEmpty()) col.addView(text(sub, 13f, c2))
        addView(col, LinearLayout.LayoutParams(0, WRAP, 1f))
        addView(text("›", 24f, c1, true))
    }

    /** Titelkachel (orange wie „Optimales Ladefenster“ in der Solarprognose) mit den drei Zahlen und dem Namen. */
    private fun titleTile(label: String, d: List<Int>, name: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundResource(R.drawable.bg_titelkachel)
        setPadding(dp(16), dp(14), dp(16), dp(16))
        addView(text("$label ${d.joinToString("-")}", 30f, Color.BLACK, true).apply {
            gravity = Gravity.CENTER; maxLines = 1
            androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(this, 16, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        }, LinearLayout.LayoutParams(MATCH, WRAP))
        if (name.isNotEmpty()) addView(text(name, 19f, Color.BLACK, true).apply { gravity = Gravity.CENTER }, lp(2))
    }

    /** Farbige 3D-Kachel je Zentrum: Herz rot, Kopf grün, Bauch orange. */
    private fun typeTile(t: Int, ci: Int): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundResource(when (ci) { 0 -> R.drawable.bg_kachel_herz; 1 -> R.drawable.bg_kachel_kopf; else -> R.drawable.bg_kachel_bauch })
        minimumHeight = dp(64)
        setPadding(dp(18), dp(8), dp(22), dp(13))
        val head = if (ci == 2) 0xFF2B1204.toInt() else 0xFFFFE9A0.toInt()
        val sub = if (ci == 2) 0xFF3D1B07.toInt() else 0xFFFFDC94.toInt()
        addView(text("$t · ${Tritype.NAMES[t]}  (${Tritype.CENTERS[ci].name})", 17f, head, true))
        addView(text(Tritype.SHORT.getValue(t), 13f, sub))
    }

    private var currentContent: View? = null
    private var currentTitle = ""

    /** Zeile mit „Senden“ und „Als PDF“ für die ganze Seite. */
    private fun addShareBar(c: LinearLayout, title: () -> String) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; tag = Export.NO_SHARE }
        row.addView(triChip("📤 Senden", false) {
            val items = Export.collect(currentContent ?: return@triChip)
            Export.sendText(this, title(), Export.plainText(items, title()))
        }, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.addView(triChip("📄 Als PDF", false) {
            try { Export.sendPdf(this, title(), Export.collect(currentContent ?: return@triChip)) }
            catch (e: Exception) { Toast.makeText(this, "PDF konnte nicht erstellt werden.", Toast.LENGTH_LONG).show() }
        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { leftMargin = dp(6) })
        c.addView(row, lp(2))
    }

    /** Macht lange Texte markierbar; in der Auswahl gibt es „Senden“ und „Als PDF“ nur für den markierten Teil. */
    private fun enableSelection(root: View) {
        if (root is TextView) {
            if (root.text.length > 30 && root.tag != Export.NO_SHARE) {
                root.setTextIsSelectable(true)
                root.customSelectionActionModeCallback = object : ActionMode.Callback {
                    override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                        menu.add(0, 9001, 0, "Senden"); menu.add(0, 9002, 1, "Als PDF"); return true
                    }
                    override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
                    override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                        if (item.itemId != 9001 && item.itemId != 9002) return false
                        val a = root.selectionStart.coerceAtLeast(0); val b = root.selectionEnd.coerceAtLeast(0)
                        val sel = root.text.substring(minOf(a, b), maxOf(a, b)).trim()
                        mode.finish()
                        if (sel.isEmpty()) return true
                        val title = if (currentTitle.isNotEmpty()) currentTitle else "3D-Enneagramm"
                        if (item.itemId == 9001) Export.sendText(this@MainActivity, title, sel + "\n\n3D-Enneagramm – eine Idee von autoknigge.de")
                        else try { Export.sendPdf(this@MainActivity, title, listOf(Export.Item(sel, false, 15f))) }
                        catch (e: Exception) { Toast.makeText(this@MainActivity, "PDF konnte nicht erstellt werden.", Toast.LENGTH_LONG).show() }
                        return true
                    }
                    override fun onDestroyActionMode(mode: ActionMode) {}
                }
            }
            return
        }
        if (root is ViewGroup && !root.isClickable) for (i in 0 until root.childCount) enableSelection(root.getChildAt(i))
    }

    private fun push(prev: () -> Unit) { back.add(prev) }

    private fun screen(title: String, backTo: (() -> Unit)?, content: (LinearLayout) -> Unit): LinearLayout {
        host.removeAllViews()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(6), dp(4), dp(14), dp(4)) }
        if (backTo != null) {
            top.addView(text("‹", 32f, GOLD).apply {
                gravity = Gravity.CENTER
                contentDescription = "Zurück"
                setOnClickListener { backTo() }
            }, LinearLayout.LayoutParams(dp(46), dp(46)))
        } else top.setPadding(dp(16), dp(10), dp(14), dp(4))
        if (title.isNotEmpty()) {
            top.addView(text(title, 20f, GOLD, true).apply { maxLines = 1 })
            root.addView(top, LinearLayout.LayoutParams(MATCH, WRAP))
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(6), dp(14), dp(14)) }
        content(col)
        currentContent = col
        currentTitle = title
        enableSelection(col)
        root.addView(ScrollView(this).apply { addView(col, ViewGroup.LayoutParams(MATCH, WRAP)) }, LinearLayout.LayoutParams(MATCH, 0, 1f))
        host.addView(root, FrameLayout.LayoutParams(MATCH, MATCH))
        return root
    }

    /** Platz für eine native Anzeige am Ende einer Seite; Abstand gegen versehentliches Antippen. */
    private fun nativeSlot(c: LinearLayout) {
        val slot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        c.addView(slot, lp(28))
        if (::adManager.isInitialized) adManager.loadNative(slot, GOLD, INK, PANEL)
    }

    // ------------------------------------------------------------------ Tritype

    // Farben der Typ-Kreise aus dem Buch (Seite 58): hell / dunkel
    private val TYPE_COL = mapOf(
        1 to ("#F59C3C" to "#E0761E"), 2 to ("#FCE772" to "#F0B91F"), 3 to ("#B8BF26" to "#5E7A12"),
        4 to ("#5ED0C2" to "#2E8A80"), 5 to ("#3D88D2" to "#1E4F8C"), 6 to ("#295788" to "#0B1B33"),
        7 to ("#AB2D57" to "#6E1A3A"), 8 to ("#E6809C" to "#C85A7E"), 9 to ("#D64C2F" to "#A82019")
    )

    private fun triChip(label: String, on: Boolean, type: Int = 0, click: () -> Unit): TextView = text(label, 14f, INK).apply {
        setPadding(dp(8), dp(10), dp(8), dp(10)); gravity = Gravity.CENTER; isClickable = true
        val col = TYPE_COL[type]
        if (col == null) {
            background = if (on) card(Color.parseColor("#3C3A1F"), GOLD) else card()
        } else {
            val hi = Color.parseColor(col.first); val lo = Color.parseColor(col.second)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(hi, lo)).apply {
                cornerRadius = dp(14).toFloat()
                if (on) setStroke(dp(3), Color.WHITE) else setStroke(dp(1), lo)
            }
            alpha = if (on) 1f else 0.85f
            val mid = Color.rgb((Color.red(hi) + Color.red(lo)) / 2, (Color.green(hi) + Color.green(lo)) / 2, (Color.blue(hi) + Color.blue(lo)) / 2)
            setTextColor(if (lum(mid) > 0.3) Color.parseColor("#111111") else Color.WHITE)
            setTypeface(typeface, if (on) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        setOnClickListener { click() }
    }

    private fun showIntro(then: () -> Unit) {
        if (prefs.getBoolean("intro_seen", false)) { then(); return }
        AlertDialog.Builder(this)
            .setTitle("Kostenlos dank Werbung")
            .setMessage(
                "Diese App ist kostenlos und finanziert sich durch Werbung: ein Banner am unteren Rand, beim Start eine Anzeige und nach dem Test eine weitere.\n\n" +
                    "Im nächsten Schritt kannst du der Nutzung deiner Daten für Werbezwecke zustimmen und damit die kostenlose App unterstützen. " +
                    "Deine Auswahl kannst du jederzeit unter „Werbe-Einstellungen“ ändern."
            )
            .setCancelable(false)
            .setPositiveButton("Weiter") { _, _ ->
                prefs.edit().putBoolean("intro_seen", true).apply()
                then()
            }
            .show()
    }

    override fun onPause() {
        if (::adManager.isInitialized) adManager.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::adManager.isInitialized) adManager.resume()
    }

    override fun onDestroy() {
        if (::adManager.isInitialized) adManager.destroy()
        super.onDestroy()
    }

    private fun showHome() = showTritypeHome()

    private fun showTritypeHome() {
        tileN = 0
        back.clear()
        screen("", null, { c ->
            val versionName = try { packageManager.getPackageInfo(packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
            val kopf = FrameLayout(this).apply { clipChildren = false }
            kopf.addView(android.widget.ImageView(this).apply {
                setImageResource(R.drawable.logo_quer); adjustViewBounds = true
                scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                contentDescription = "3D-Enneagramm – 162 Enneagramm-Varianten"
            }, FrameLayout.LayoutParams(MATCH, WRAP))
            val bn = versionName.substringAfterLast('.').takeLast(3)
            if (bn.isNotEmpty()) {
                val tv = text(bn, 12f, Color.parseColor("#F2C94C")).apply { maxLines = 1; gravity = Gravity.CENTER_HORIZONTAL }
                val vlp = FrameLayout.LayoutParams(dp(30), WRAP, Gravity.BOTTOM or Gravity.START).apply { bottomMargin = dp(9) }
                kopf.addView(tv, vlp)
                // unter dem "3D" ganz unten unter der Welle (Mitte bei ca. 69 % der Breite)
                kopf.addOnLayoutChangeListener { v, l, _, r, _, _, _, _, _ ->
                    val m = ((r - l) * 0.69f).toInt() - dp(15) - dp(19)
                    if (vlp.leftMargin != m) { vlp.leftMargin = m; tv.layoutParams = vlp }
                }
            }
            c.addView(kopf, lp(6))
            c.addView(bigButton("💡", "Warum 3D-Enneagramm?", "Eine kurze Einleitung") { push { showTritypeHome() }; showTritypeIntro() }, lp(16))
            c.addView(bigButton("🔍", "Suchen", "Zahl, Name oder Stichwort") { push { showTritypeHome() }; showTritypeSearch() }, lp(10))
            c.addView(bigButton("🔢", "Hauptfixierungen", "alle 1er, 2er, 3er … der Reihe nach") { push { showTritypeHome() }; showTritypeByFirst() }, lp(10))
            c.addView(bigButton("📚", "27 Konstellationen", "der Überblick") { push { showTritypeHome() }; showTritypeGroups() }, lp(10))
            c.addView(bigButton("🎯", "Direkteinstieg", "wenn du deine Variante kennst") { push { showTritypeHome() }; showTritypeLookup() }, lp(10))
            c.addView(bigButton("🧩", "162 Varianten", "alle Namen und Texte zum Lesen") { push { showTritypeHome() }; showTritypeVariants() }, lp(10))
            c.addView(bigButton("🧭", "Der 5-Minuten-Test", "findet deine Konstellation und Variante") { push { showTritypeHome() }; triSel.clear(); showTritypeTest(0) }, lp(10))
        })
    }

    private fun showTritypeGroups() {
        back.clear(); push { showTritypeHome() }
        screen("Alle Konstellationen", { showTritypeHome() }, { c ->
            c.addView(text("Tippe eine Konstellation an. Du siehst ihren Überblick und ihre sechs Varianten.", 13f, DIM), lp(4))
            for ((key, name, _) in Tritype.all(this)) {
                c.addView(bigButton(key, name, Tritype.orders(key.map { it - '0' }).sorted().joinToString(" · ")) {
                    push { showTritypeGroups() }; showTritypeGroup(key.map { it - '0' })
                }, lp(8))
            }
            c.addView(text("Eigene Forschung und Zusammenstellung von Marc Krekler aus einem breiten Informationsfeld. Das Enneagramm ist ein Modell zur Selbstreflexion und Orientierung, keine Diagnose.", 11f, DIM), lp(22))
            nativeSlot(c)
        })
    }

    /** Zart eingefärbte Textkachel (durchscheinende Pastellfläche mit feinem Rand). */
    private fun tintTile(t: String, color: Int): View = TextView(this).apply {
        text = t; textSize = 15f; setTextColor(INK); setLineSpacing(0f, 1.1f)
        setPadding(dp(16), dp(12), dp(16), dp(14))
        background = GradientDrawable().apply {
            setColor((color and 0x00FFFFFF) or 0x30000000)
            setStroke(dp(1), (color and 0x00FFFFFF) or 0x80000000.toInt())
            cornerRadius = dp(16).toFloat()
        }
    }

    private fun showTritypeIntro() {
        back.clear(); push { showTritypeHome() }
        val tints = intArrayOf(0xFFF28B82.toInt(), 0xFF81C995.toInt(), 0xFFFDD663.toInt(), 0xFF8AB4F8.toInt(), 0xFFC58AF9.toInt(), 0xFF78D9EC.toInt())
        screen("Warum 3D-Enneagramm?", { showTritypeHome() }, { c ->
            addShareBar(c) { "Warum 3D-Enneagramm?" }
            c.addView(text("Warum drei Dimensionen manchmal mehr erzählen als eine", 19f, GOLD, true), lp(10))
            c.addView(tintTile("Das Enneagramm eröffnet einen faszinierenden Zugang zur menschlichen Persönlichkeit. Es hilft uns, grundlegende Motivationen, innere Konflikte und wiederkehrende Verhaltensmuster zu verstehen. Doch ein Mensch lässt sich selten vollständig durch einen einzigen Typ beschreiben – auch dann nicht, wenn Flügel und Instinktvariante berücksichtigt werden.", tints[0 % tints.size]), lp(10))
            c.addView(tintTile("Die Betrachtung von drei Persönlichkeitsdimensionen eröffnet eine zusätzliche Perspektive: Sie verbindet die drei grundlegenden psychischen Zentren – Denken, Fühlen und Handeln – zu einem umfassenderen Persönlichkeitsbild.", tints[1 % tints.size]), lp(10))
            c.addView(tintTile("Dabei geht es nicht nur darum, welcher Typ ein Mensch ist, sondern auch darum, wie unterschiedliche innere Ausrichtungen zusammenwirken und sich gegenseitig prägen.", tints[2 % tints.size]), lp(10))
            c.addView(tintTile("Wir betrachten hier die Charakterfixierungen als ein Konglomerat aus jeweils einer Komponente der Herz-, Kopf- und Bauchtriade, woraus sich 162 Varianten ableiten lassen.", tints[3 % tints.size]), lp(10))
            c.addView(tintTile("Während Flügel und Subtypen die Ausprägungen eines Grundtyps näher beschreiben, macht die dreidimensionale Betrachtung sichtbar, welche weiteren Persönlichkeitsmuster neben der dominanten Grundausrichtung wirksam sind.", tints[4 % tints.size]), lp(10))
            c.addView(tintTile("Sie kann dadurch Zusammenhänge erklären, die bei einer eindimensionalen Typisierung zunächst widersprüchlich oder schwer einzuordnen erscheinen.", tints[5 % tints.size]), lp(10))
            c.addView(tintTile("Besonders interessant wird dabei die Reihenfolge der drei Typen: Sie eröffnet die Möglichkeit, zwischen der grundlegenden Orientierung, ihrer unmittelbaren Nuancierung und einer ergänzenden Persönlichkeitsfärbung zu unterscheiden.", tints[6 % tints.size]), lp(10))
            c.addView(tintTile("3D-Enneagramm lädt dazu ein, den Menschen nicht auf eine einzelne Typenbeschreibung zu reduzieren, sondern ihn als Zusammenspiel mehrerer innerer Kräfte zu betrachten. Nicht als Ersatz für die klassische Enneagramm-Lehre, sondern als Erweiterung – mit dem Ziel, die Vielschichtigkeit menschlicher Persönlichkeit differenzierter zu verstehen.", tints[7 % tints.size]), lp(10))
            c.addView(text("Logo und Grafiken dieser App wurden mit KI erstellt.", 12f, DIM), lp(10))
        })
    }

    private val VAR_COLORS = arrayOf(
        intArrayOf(0xFFC2432A.toInt(), 0xFFC84A2E.toInt(), 0xFFCE5133.toInt(), 0xFFD35731.toInt(), 0xFFD45A38.toInt(), 0xFFD55E3F.toInt(), 0xFFD86346.toInt(), 0xFFD9694C.toInt(), 0xFFDA6E53.toInt(), 0xFFDC745A.toInt(), 0xFFDD7A60.toInt(), 0xFFDE8067.toInt(), 0xFFE0856E.toInt(), 0xFFE28B76.toInt(), 0xFFE4917E.toInt(), 0xFFE69886.toInt(), 0xFFE89F8F.toInt(), 0xFFEAAC9C.toInt()),
        intArrayOf(0xFF437939.toInt(), 0xFF467F3C.toInt(), 0xFF49843E.toInt(), 0xFF4C8A41.toInt(), 0xFF4F8F44.toInt(), 0xFF539546.toInt(), 0xFF569A49.toInt(), 0xFF59A04C.toInt(), 0xFF5CA64E.toInt(), 0xFF5FAB51.toInt(), 0xFF63AE56.toInt(), 0xFF69B15B.toInt(), 0xFF6EB461.toInt(), 0xFF73B666.toInt(), 0xFF78B96C.toInt(), 0xFF7DBC71.toInt(), 0xFF82BE77.toInt(), 0xFF87C17C.toInt()),
        intArrayOf(0xFFFF6106.toInt(), 0xFFFF670E.toInt(), 0xFFFF6C16.toInt(), 0xFFFF711E.toInt(), 0xFFFF7626.toInt(), 0xFFFF7B2E.toInt(), 0xFFFF8037.toInt(), 0xFFFF853F.toInt(), 0xFFFF8B47.toInt(), 0xFFFF904F.toInt(), 0xFFFF9557.toInt(), 0xFFFF9A5F.toInt(), 0xFFFF9F68.toInt(), 0xFFFFA470.toInt(), 0xFFFFAA78.toInt(), 0xFFFFAF80.toInt(), 0xFFFFB488.toInt(), 0xFFFFB990.toInt())
    )

    private fun lum(c: Int): Double {
        fun ch(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
        return 0.2126 * ch((c shr 16) and 255) + 0.7152 * ch((c shr 8) and 255) + 0.0722 * ch(c and 255)
    }

    /** Variantenkachel in Zentrumsfarbe (Herz rot, Kopf grün, Bauch orange), 18 Abstufungen von dunkel nach hell. */
    private fun variantTile(order: String, name: String, ci: Int, shade: Int, onClick: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val s = shade.coerceIn(0, 17)
        val z = when (ci) { 0 -> "herz"; 1 -> "kopf"; else -> "bauch" }
        setBackgroundResource(resources.getIdentifier("bg_var_${z}_$s", "drawable", packageName))
        minimumHeight = dp(58)
        setPadding(dp(16), dp(5), dp(18), dp(11))
        isClickable = true
        setOnClickListener { onClick() }
        // Schriftfarbe mit dem besseren Kontrast (hell oder dunkel) zur Kachelfarbe.
        val bg = lum(VAR_COLORS[ci][s]) + 0.05
        val darkText = 0xFF1E1206.toInt(); val lightText = 0xFFFFF8E1.toInt()
        val cDark = bg / (lum(darkText) + 0.05); val cLight = (lum(lightText) + 0.05) / (lum(VAR_COLORS[ci][s]) + 0.05)
        val dark = cDark >= cLight
        val head = if (dark) darkText else lightText
        val num = if (dark) 0xFF33200A.toInt() else 0xFFFFE9A0.toInt()
        addView(text(order.toList().joinToString("-"), 15f, num, true), LinearLayout.LayoutParams(dp(62), WRAP))
        addView(text(name, 16f, head, true), LinearLayout.LayoutParams(0, WRAP, 1f))
        addView(text("›", 24f, head, true))
    }

    private fun showTritypeByFirst() {
        back.clear(); push { showTritypeHome() }
        screen("Hauptfixierungen", { showTritypeHome() }, { c ->
            c.addView(text("Geordnet nach der ersten Zahl, also dem Typ, der zuerst reagiert. Herz in Rot, Kopf in Grün, Bauch in Orange. Tippe eine Variante an.", 13f, DIM), lp(4))
            val all = Tritype.all(this).flatMap { (key, _, _) -> Tritype.orders(key.map { it - '0' }) }.sorted()
            for (t in 1..9) {
                val ci = Tritype.centerIndex(t)
                c.addView(typeTile(t, ci), lp(20))
                for ((idx, o) in all.filter { it[0] - '0' == t }.withIndex()) {
                    val d = o.map { it - '0' }
                    val shade = idx
                    val name = Tritype.variant(this, d)?.name ?: o
                    c.addView(variantTile(o, name, ci, shade) { push { showTritypeByFirst() }; showTritypeResult(d) }, lp(8))
                }
            }
        })
    }

    private var lastSearch = ""

    private fun showTritypeSearch() {
        back.clear(); push { showTritypeHome() }
        screen("Suchen", { showTritypeHome() }, { c ->
            val input = EditText(this).apply {
                hint = "z. B. 925, 9-2-5, Helfer, Sinnsucher"
                setHintTextColor(DIM); setTextColor(INK); textSize = 17f
                background = card(); setPadding(dp(14), dp(12), dp(14), dp(12))
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                imeOptions = EditorInfo.IME_ACTION_SEARCH
                setSingleLine(true)
                setText(lastSearch)
                setSelection(text.length)
            }
            c.addView(input, lp(4))
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(box, lp(6))

            fun setQuery(q: String) { input.setText(q); input.setSelection(input.text.length) }
            fun chips(labels: List<String>, onTap: (String) -> Unit) {
                var i = 0
                while (i < labels.size) {
                    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for (k in 0..2) {
                        if (i + k >= labels.size) break
                        val l = labels[i + k]
                        row.addView(triChip(l, false) { onTap(l) }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                    }
                    box.addView(row, lp(6)); i += 3
                }
            }
            fun render() {
                box.removeAllViews()
                val q = input.text.toString()
                lastSearch = q
                if (q.isBlank()) {
                    box.addView(text("Du kannst Zahlen so schreiben: 925, 9-2-5, 9 2 5 oder 9/2/5. Auch Teile wie 92 oder eine einzelne Zahl gehen. Dazu passen Namen (Friedensstifter), Typen (Helfer, Typ 2) und Stichwörter. Kleine Tippfehler sind kein Problem.", 13f, DIM), lp(8))
                    box.addView(text("Zum Ausprobieren", 13f, GOLD, true), lp(14))
                    chips(listOf("925", "9-2-5", "Helfer", "Sinnsucher", "Typ 8", "Friedensstifter")) { setQuery(it) }
                    return
                }
                val r = TritypeSearch.search(this, q)
                if (r.note != null) box.addView(text(r.note, 13f, DIM), lp(6))
                if (r.didYouMean != null) {
                    box.addView(text("Meintest du …", 13f, GOLD, true), lp(6))
                    chips(listOf(r.didYouMean)) { setQuery(it) }
                }
                if (r.hints.isNotEmpty()) {
                    box.addView(text("Vorschläge", 13f, GOLD, true), lp(10))
                    chips(r.hints) { h ->
                        val parts = input.text.toString().trimEnd().split(" ").toMutableList()
                        if (parts.isNotEmpty()) parts[parts.size - 1] = h
                        setQuery(parts.joinToString(" "))
                    }
                }
                if (r.entries.isEmpty()) {
                    box.addView(text("Nichts gefunden. Versuche eine Zahl (z. B. 925), einen Typ (z. B. Helfer) oder ein Stichwort.", 14f, INK), lp(14))
                    return
                }
                val first = r.entries[0]
                if (first.second >= 500) {
                    val key = first.first.key
                    box.addView(bigButton(key, "Konstellation: ${first.first.groupName}", "Überblick und alle sechs Varianten") {
                        push { showTritypeSearch() }; showTritypeGroup(key.map { it - '0' })
                    }, lp(12))
                }
                box.addView(text("${r.entries.size} Varianten", 13f, GOLD, true), lp(14))
                for ((e, _) in r.entries) {
                    box.addView(bigButton(e.order, e.name, "Konstellation: ${e.groupName}") {
                        push { showTritypeSearch() }; showTritypeResult(e.order.map { it - '0' })
                    }, lp(6))
                }
            }
            input.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c1: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c2: Int) {}
                override fun afterTextChanged(s: Editable?) { render() }
            })
            render()
            nativeSlot(c)
        })
    }

    private fun showTritypeVariants() {
        back.clear(); push { showTritypeHome() }
        screen("162 Varianten", { showTritypeHome() }, { c ->
            c.addView(text("Tippe eine Variante an. Sie sind nach Konstellationen geordnet.", 13f, DIM), lp(4))
            for ((key, name, _) in Tritype.all(this)) {
                c.addView(text("$key · $name", 14f, GOLD, true), lp(18))
                for (o in Tritype.orders(key.map { it - '0' })) {
                    val d = o.map { it - '0' }
                    val vn = Tritype.variant(this, d)?.name ?: o
                    c.addView(bigButton(o, vn, "") { push { showTritypeVariants() }; showTritypeResult(d) }, lp(6))
                }
            }
        })
    }

    private fun showTritypeGroup(d: List<Int>) {
        screen("Konstellation ${d.joinToString("")}", { showTritypeGroups() }, { c ->
            val grp = Tritype.group(this, d)
            c.addView(titleTile("Konstellation", d, grp?.name ?: ""), lp(8))
            addShareBar(c) { "Konstellation ${d.joinToString("-")} ${grp?.name ?: ""}".trim() }
            for (t in d) {
                val ci = Tritype.centerIndex(t)
                c.addView(typeTile(t, ci), lp(8))
            }
            if (grp != null) {
                c.addView(text("Die Konstellation", 13f, GOLD, true), lp(18))
                c.addView(text(grp.text, 15f, INK), lp(4))
                fun block(title: String, f: String, size: Float = 14f, color: Int = INK) {
                    val t = Tritype.field(this, d, f)
                    if (t.isNotEmpty()) {
                        if (title.isNotEmpty()) c.addView(text(title, 13f, GOLD, true), lp(18))
                        c.addView(text(t, size, color), lp(if (title.isEmpty()) 10 else 4))
                    }
                }
                block("", "compare", 14f, DIM)
                block("Grundcharakter", "basis", 15f)
                block("Die zentrale Unterscheidung", "distinction")
                block("Die drei Ausrichtungen", "directions")
                block("Zusammenfassende Charakterisierung", "closing")
                block("", "orders_note", 11f, DIM)
            }
            c.addView(text("Die sechs Varianten", 13f, GOLD, true), lp(18))
            for (o in Tritype.orders(d)) {
                val od = o.map { it - '0' }
                val vn = Tritype.variant(this, od)?.name ?: o
                c.addView(bigButton(o, vn, "") { push { showTritypeGroup(d) }; showTritypeResult(od) }, lp(6))
            }
        })
    }

    private fun showTritypeLookup() {
        back.clear(); push { showTritypeHome() }
        val pick = intArrayOf(0, 0, 0)
        screen("Variante nachschlagen", { showTritypeHome() }, { c ->
            c.addView(text("Wähle aus jedem Zentrum eine Zahl und dann die Reihenfolge.", 13f, DIM), lp(4))
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(box, lp(0))
            var order = ArrayList<Int>()
            fun render() {
                box.removeAllViews()
                for ((ci, center) in Tritype.CENTERS.withIndex()) {
                    box.addView(text("${center.name} · ${center.sub}", 13f, GOLD, true), lp(14))
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for ((k, t) in center.types.withIndex()) {
                        line.addView(triChip("$t\n${Tritype.NAMES[t]}", pick[ci] == t, t) {
                            pick[ci] = t; order = ArrayList(order.filter { o -> Tritype.centerIndex(o) != ci }); render()
                        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                    }
                    box.addView(line, lp(6))
                }
                if (pick.all { it > 0 }) {
                    box.addView(text("Reihenfolge: tippe die Zahlen nacheinander an, zuerst die wichtigste", 13f, GOLD, true), lp(18))
                    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                    for ((k, t) in pick.withIndex()) {
                        val pos = order.indexOf(t)
                        line.addView(triChip(if (pos >= 0) "${pos + 1}.  $t" else "$t", pos >= 0, t) {
                            if (pos >= 0) order.remove(t) else order.add(t)
                            render()
                        }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                    }
                    box.addView(line, lp(6))
                    val ready = order.size == 3
                    box.addView(bigButton("📖", "Anzeigen", if (ready) order.joinToString("") else "Bitte alle drei Zahlen in eine Reihenfolge bringen") {
                        if (!ready) android.widget.Toast.makeText(this@MainActivity, "Bitte die Reihenfolge festlegen.", android.widget.Toast.LENGTH_SHORT).show()
                        else { push { showTritypeLookup() }; showTritypeResult(order.toList()) }
                    }, lp(20))
                }
            }
            render()
            nativeSlot(c)
        })
    }

    /** Test: je Zentrum Aussagen ankreuzen; die Zahl mit den meisten Treffern gewinnt. Danach die Reihenfolge. */
    private val triSel = HashMap<Int, MutableSet<Int>>()      // Zahl -> angekreuzte Aussagen
    private val triPick = intArrayOf(0, 0, 0)                 // gewählte Zahl je Zentrum
    private val triOrder = ArrayList<Int>()                   // Reihenfolge nach Zentrum-Index

    private fun showTritypeTest(step: Int) {
        back.clear()
        if (step == 0) { triPick.fill(0); triOrder.clear() }
        if (step == 3) triOrder.clear()
        push { if (step == 0) showTritypeHome() else showTritypeTest(step - 1) }
        when {
            step in 0..2 -> showTritypeCenter(step)
            else -> showTritypeOrder(step - 3)
        }
    }

    private fun showTritypeCenter(ci: Int) {
        val center = Tritype.CENTERS[ci]
        val sel = HashMap<Int, MutableSet<Int>>()
        for (t in center.types) sel[t] = triSel.getOrPut(t) { mutableSetOf() }
        screen("${center.name} (${ci + 1} von 3)", { if (ci == 0) showTritypeHome() else showTritypeTest(ci - 1) }, { c ->
            c.addView(text("Tippe alles an, was auf dich zutrifft. Es gibt keine falschen Antworten. Denk an dich, wie du meistens bist, nicht an Ausnahmen.", 13f, DIM), lp(4))
            for (t in center.types) {
                c.addView(text("$t · ${Tritype.NAMES[t]}", 12f, GOLD, true), lp(16))
                val views = ArrayList<Pair<Int, TextView>>()
                fun restyle() { for ((i, v) in views) v.background = if (sel[t]!!.contains(i)) card(Color.parseColor("#3C3A1F"), GOLD) else card() }
                for ((i, s) in Tritype.STATEMENTS.getValue(t).withIndex()) {
                    val v = text(s, 15f, INK).apply {
                        setPadding(dp(14), dp(11), dp(14), dp(11)); isClickable = true
                        setOnClickListener { if (!sel[t]!!.add(i)) sel[t]!!.remove(i); restyle() }
                    }
                    views.add(i to v); c.addView(v, lp(8))
                }
                restyle()
            }
            c.addView(bigButton("➡️", "Weiter", "") {
                val score = center.types.associateWith { sel[it]!!.size }
                val best = score.values.maxOrNull() ?: 0
                val tied = score.filter { it.value == best }.keys.toList()
                if (tied.size == 1) { triPick[ci] = tied[0]; showTritypeTest(ci + 1) }
                else showTritypeTie(ci, tied)
            }, lp(22))
        })
    }

    private fun showTritypeTie(ci: Int, tied: List<Int>) {
        back.clear(); push { showTritypeCenter(ci) }
        screen("${Tritype.CENTERS[ci].name}: Entscheidung", { showTritypeCenter(ci) }, { c ->
            c.addView(text("Zwei oder mehr Konstellationen passen gleich gut. Welche trifft dich im Kern am ehesten?", 14f, INK), lp(6))
            for (t in tied) {
                c.addView(bigButton("$t", Tritype.NAMES.getValue(t), Tritype.SHORT.getValue(t)) {
                    triPick[ci] = t; showTritypeTest(ci + 1)
                }, lp(10))
            }
        })
    }

    private fun showTritypeOrder(n: Int) {
        // n = 0: erste Reaktion, n = 1: zweite Reaktion (aus den zwei übrigen), danach Ergebnis
        val left = (0..2).filter { it !in triOrder }
        if (left.size == 1) {
            triOrder.add(left[0])
            val d = triOrder.map { triPick[it] }
            prefs.edit().putString("tri_last", d.joinToString("")).apply()
            showTritypeResult(d)
            adManager.showInterstitialIfDue()
            return
        }
        screen(if (n == 0) "Reihenfolge (1 von 2)" else "Reihenfolge (2 von 2)", {
            if (triOrder.isNotEmpty()) { triOrder.removeAt(triOrder.size - 1) ; showTritypeOrder(0) } else showTritypeTest(2)
        }, { c ->
            c.addView(text(if (n == 0) "Wenn etwas Wichtiges schiefgeht: Was geschieht bei dir zuerst?" else "Und was kommt als Zweites?", 15f, INK, true), lp(6))
            for (ci in left) {
                c.addView(bigButton("${triPick[ci]}", Tritype.FIRST_REACTION[ci], "") {
                    triOrder.add(ci); showTritypeOrder(n + 1)
                }, lp(10))
            }
        })
    }

    private fun showTritypeResult(d: List<Int>) {
        back.clear(); push { showTritypeHome() }
        screen("Deine Variante ${d.joinToString("")}", { showTritypeHome() }, { c ->
            val grp = Tritype.group(this, d)
            val variant = Tritype.variant(this, d)
            c.addView(titleTile("Variante", d, variant?.name ?: ""), lp(8))
            addShareBar(c) { "Variante ${d.joinToString("-")} ${variant?.name ?: ""}".trim() }
            if (grp != null) c.addView(bigButton("🧭", "Konstellation: ${grp.name}", "Überblick und alle sechs Varianten") {
                push { showTritypeResult(d) }; showTritypeGroup(Tritype.key(d).map { it - '0' })
            }, lp(12))
            for (t in d) {
                val ci = Tritype.centerIndex(t)
                c.addView(typeTile(t, ci), lp(8))
            }
            if (variant != null) {
                c.addView(text("Deine Variante", 13f, GOLD, true), lp(18))
                if (variant.tag.isNotEmpty()) c.addView(text(variant.tag, 13f, DIM), lp(2))
                if (variant.summary.isNotEmpty()) c.addView(text(variant.summary, 14f, INK), lp(8))
                c.addView(text(variant.text, 15f, INK), lp(8))
                if (variant.nuance.isNotEmpty()) c.addView(text("Nuance: ${variant.nuance}", 14f, INK), lp(8))
                if (variant.strengths.isNotEmpty()) c.addView(text("Stärken: ${variant.strengths}", 14f, INK), lp(8))
                if (variant.shadow.isNotEmpty()) c.addView(text("Schattenseite: ${variant.shadow}", 14f, DIM), lp(8))
                if (variant.motto.isNotEmpty()) c.addView(text(variant.motto, 14f, INK), lp(8))
                if (variant.lead.isNotEmpty()) c.addView(text("Grundausrichtung: ${variant.lead}" + (if (variant.leadText.isNotEmpty()) ". ${variant.leadText}" else ""), 13f, DIM), lp(10))
                if (variant.second.isNotEmpty()) c.addView(text("Zweite Zahl (${d[1]}): ${variant.second}", 13f, DIM), lp(4))
            }
            // Native Anzeige (nur mit Einwilligung und wenn geladen)
            val adSlot = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(adSlot, lp(16))
            if (::adManager.isInitialized) adManager.loadNative(adSlot, GOLD, INK, PANEL)
            val (flow, perPos) = Tritype.nuance(d)
            c.addView(text("Was deine Reihenfolge ändert", 13f, GOLD, true), lp(18))
            c.addView(text(flow, 14f, INK), lp(4))
            for ((i, line) in perPos.withIndex()) c.addView(text("${i + 1}. Zahl ${d[i]}: $line", 13f, DIM), lp(6))
            c.addView(text("Die erste Zahl prägt die Grundidentität und das bevorzugte Erleben, die zweite beeinflusst, wie du deine Bedürfnisse verfolgst, die dritte wirkt als ergänzende Strategie oder Hintergrundtendenz. Das ist eine allgemeine Deutung nach dem Muster Herz, Kopf, Bauch und gilt für jede Typenstruktur, keine offizielle Typenlehre.", 11f, DIM), lp(8))
            c.addView(text("Die sechs Varianten dieser Konstellation (antippen)", 13f, GOLD, true), lp(18))
            val os = Tritype.orders(d)
            for (rowStart in 0..3 step 3) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (k in 0..2) {
                    val o = os[rowStart + k]
                    row.addView(triChip(o, o == d.joinToString("")) {
                        showTritypeResult(o.map { it - '0' })
                    }, LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (k > 0) leftMargin = dp(6) })
                }
                c.addView(row, lp(6))
            }
            c.addView(text("Orientierung, keine Diagnose. Der Haupttyp und der Untertyp bleiben in der Regel wichtiger als der Tritype.", 11f, DIM), lp(10))
        })
    }

}
