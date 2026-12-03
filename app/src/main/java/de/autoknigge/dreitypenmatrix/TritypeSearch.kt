package de.autoknigge.dreitypenmatrix

import android.content.Context
import java.text.Normalizer

/**
 * Suche über alle 162 Varianten und 27 Konstellationen.
 * Versteht Zahlen in vielen Schreibweisen (925, 9-2-5, 9 2 5, 9/2/5), Typnamen und Synonyme,
 * Tippfehler (Levenshtein), Wortanfänge und Abkürzungen und macht Vorschläge.
 */
object TritypeSearch {

    class Entry(
        val order: String,
        val key: String,
        val name: String,
        val groupName: String,
        val nameTokens: List<String>,
        val groupTokens: List<String>,
        val bodyTokens: Set<String>
    )

    class Result(val entries: List<Pair<Entry, Int>>, val didYouMean: String?, val hints: List<String>, val note: String?)

    private var index: List<Entry>? = null
    private val vocab = LinkedHashMap<String, String>() // gefaltet -> Anzeigeform

    /** Synonyme und Abkürzungen je Typ-Zahl. */
    private val TYPE_WORDS = mapOf(
        1 to listOf("Reformer", "Perfektionist", "Idealist", "Prinzipientreue", "Korrekt", "Pedant", "Qualität"),
        2 to listOf("Helfer", "Helfende", "Fürsorger", "Geber", "Unterstützer"),
        3 to listOf("Motivator", "Macher", "Erfolgsmensch", "Leister", "Achiever", "Ehrgeizig"),
        4 to listOf("Individualist", "Romantiker", "Künstler", "Außenseiter", "Sensibel"),
        5 to listOf("Beobachter", "Denker", "Forscher", "Wissen", "Analytiker"),
        6 to listOf("Loyalist", "Skeptiker", "Treue", "Sicherheit", "Wächter", "Vorsichtig"),
        7 to listOf("Enthusiast", "Optimist", "Genießer", "Visionär", "Abenteurer"),
        8 to listOf("Herausforderer", "Boss", "Anführer", "Kämpfer", "Beschützer", "Verteidiger"),
        9 to listOf("Friedensstifter", "Vermittler", "Friedenswahrer", "Harmonie", "Mediator")
    )
    private val STOP = setOf("der", "die", "das", "und", "oder", "mit", "ein", "eine", "zu", "von", "typ", "variante", "konstellation", "nr", "nummer")

    fun fold(s: String): String {
        var t = s.lowercase().replace("ß", "ss")
        t = Normalizer.normalize(t, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
        t = t.replace("ae", "a").replace("oe", "o").replace("ue", "u")
        return t.filter { it.isLetterOrDigit() }
    }

    private fun tokens(s: String): List<String> =
        s.split(Regex("[\\s\\-–—/.,;:()„“\"•\n]+")).map { fold(it) }.filter { it.length >= 2 && it !in STOP }

    private fun rawWords(s: String): List<String> =
        s.split(Regex("[\\s\\-–—/.,;:()„“\"•\n]+")).filter { it.length >= 3 }

    private fun ensure(ctx: Context): List<Entry> {
        index?.let { return it }
        val out = ArrayList<Entry>()
        fun addVocab(w: String) { val f = fold(w); if (f.length >= 3 && f !in STOP) vocab.putIfAbsent(f, w.trim('.', ',', ';', ':')) }
        for ((k, ws) in TYPE_WORDS) { for (w in ws) addVocab(w) }
        for ((key, gname, _) in Tritype.all(ctx)) {
            rawWords(gname).forEach { addVocab(it) }
            for (o in Tritype.orders(key.map { it - '0' })) {
                val d = o.map { it - '0' }
                val v = Tritype.variant(ctx, d) ?: continue
                rawWords(v.name).forEach { addVocab(it) }
                val body = HashSet<String>()
                body.addAll(tokens(v.summary)); body.addAll(tokens(v.tag)); body.addAll(tokens(v.lead))
                body.addAll(tokens(v.text)); body.addAll(tokens(v.strengths)); body.addAll(tokens(v.shadow))
                out.add(Entry(o, key, v.name, gname, tokens(v.name), tokens(gname), body))
            }
        }
        index = out
        return out
    }

    private fun lev(a: String, b: String, max: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > max) return max + 1
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1); cur[0] = i
            var best = cur[0]
            for (j in 1..b.length) {
                val c = if (a[i - 1] == b[j - 1]) 0 else 1
                val v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + c)
                cur[j] = v; if (v < best) best = v
            }
            if (best > max) return max + 1
            prev = cur
        }
        return prev[b.length]
    }

    private fun tol(len: Int) = when { len <= 3 -> 0; len <= 6 -> 1; else -> 2 }

    /** Wie gut passt ein Suchwort auf ein Wort? 0 = gar nicht. */
    private fun match(q: String, w: String): Int {
        if (q == w) return 10
        if (w.startsWith(q) && q.length >= 2) return 7
        if (q.length >= 4 && w.contains(q)) return 5
        val t = tol(q.length)
        if (t > 0 && lev(q, w, t) <= t) return 4
        if (q.length >= 4 && w.length > q.length && lev(q, w.substring(0, q.length), 1) <= 1) return 3
        return 0
    }

    private fun digitsFor(q: String): Set<Int> {
        val out = HashSet<Int>()
        for ((t, ws) in TYPE_WORDS) for (w in ws) { if (match(q, fold(w)) >= 4) out.add(t) }
        for ((t, n) in Tritype.NAMES) if (match(q, fold(n)) >= 4) out.add(t)
        return out
    }

    private val NUMERIC = Regex("^[\\s\\-–—/.,;:_]*\\d(?:[\\s\\-–—/.,;:_]*\\d){0,2}[\\s\\-–—/.,;:_]*$")
    private val TYPECODE = Regex("^(?:typ|type|t|e)?([1-9])$")

    fun search(ctx: Context, query: String): Result {
        val all = ensure(ctx)
        val q = query.trim()
        if (q.isEmpty()) return Result(emptyList(), null, emptyList(), null)

        // 1) reine Zahlenfolge in beliebiger Schreibweise
        if (NUMERIC.matches(q)) {
            val ds = q.filter { it.isDigit() }
            val res = ArrayList<Pair<Entry, Int>>()
            for (e in all) {
                val sc = when {
                    e.order == ds -> 1000
                    ds.length == 3 && e.key == ds.toList().sorted().joinToString("") -> 500
                    ds.length < 3 && e.order.startsWith(ds) -> 400
                    ds.length == 3 -> { val c = ds.count { it in e.order }; if (c >= 2) 100 * c else 0 }
                    else -> if (ds.all { it in e.order }) 200 else 0
                }
                if (sc > 0) res.add(e to sc)
            }
            res.sortBy { -it.second }
            val note = if (ds.length == 3 && res.none { it.second == 1000 })
                "Diese Zahlenfolge gibt es nicht. Eine Variante hat je eine Zahl aus Herz (2, 3, 4), Kopf (5, 6, 7) und Bauch (8, 9, 1). Ähnliche Varianten:" else null
            return Result(res.take(40), null, emptyList(), note)
        }

        // 2) Text: Wörter, Typnamen, Zahlen im Text, Tippfehler
        val words = q.split(Regex("[\\s,;/]+")).filter { it.isNotBlank() }
        val qt = ArrayList<String>()
        val digitFilters = ArrayList<Set<Int>>()
        val exactOrders = ArrayList<String>()
        for (w in words) {
            val f = fold(w)
            if (f.isEmpty() || f in STOP) continue
            if (f.all { it.isDigit() } && f.length == 3) { exactOrders.add(f); continue }
            TYPECODE.matchEntire(f)?.let { digitFilters.add(setOf(it.groupValues[1].toInt())); return@let }
            if (TYPECODE.matches(f)) continue
            qt.add(f)
        }
        val res = ArrayList<Pair<Entry, Int>>()
        val corrected = ArrayList<String>()
        var changed = false
        val typeSets = qt.map { digitsFor(it) }
        for (e in all) {
            var sc = 0
            for (o in exactOrders) { if (e.order == o) sc += 1000 else if (e.key == o.toList().sorted().joinToString("")) sc += 300 }
            for (set in digitFilters) { if (set.any { e.order.contains('0' + it) }) sc += 8 + (if (e.order[0] - '0' in set) 6 else 0) else sc -= 100 }
            var matchedAll = true
            for ((i, t) in qt.withIndex()) {
                var best = 0
                for (w in e.nameTokens) best = maxOf(best, match(t, w) * 3)
                for (w in e.groupTokens) best = maxOf(best, match(t, w) * 2)
                var inBody = 0
                for (w in e.bodyTokens) { val m = match(t, w); if (m > inBody) inBody = m; if (m >= 10) break }
                best = maxOf(best, inBody)
                val ts = typeSets[i]
                if (ts.isNotEmpty()) {
                    val lead = e.order[0] - '0'
                    val bonus = when { lead in ts -> 24; ts.any { e.order.contains('0' + it) } -> 12; else -> 0 }
                    best = maxOf(best, bonus)
                }
                if (best == 0) matchedAll = false
                sc += best
            }
            if (qt.isNotEmpty() && !matchedAll) sc = sc / 3
            if (sc > 0) res.add(e to sc)
        }
        res.sortWith(compareBy({ -it.second }, { it.first.order }))

        // Korrekturvorschlag
        for (t in qt) {
            if (vocab.containsKey(t)) { corrected.add(vocab[t]!!); continue }
            val exactPrefix = vocab.keys.any { it.startsWith(t) }
            if (exactPrefix) { corrected.add(t); continue }
            val tl = tol(t.length)
            val cand = if (tl > 0) vocab.keys.map { it to lev(t, it, tl) }.filter { it.second <= tl }.minByOrNull { it.second } else null
            if (cand != null) { corrected.add(vocab[cand.first]!!); changed = true } else corrected.add(t)
        }
        val dym = if (changed) corrected.joinToString(" ") else null

        // Wortvorschläge zur Vervollständigung des letzten Worts
        val hints = ArrayList<String>()
        val last = qt.lastOrNull()
        if (last != null && last.length >= 2) {
            vocab.entries.filter { it.key.startsWith(last) && it.key != last }.map { it.value }.distinct().sorted().take(6).forEach { hints.add(it) }
            if (hints.isEmpty() && dym == null) {
                vocab.keys.map { it to lev(last, it, 2) }.filter { it.second <= 2 }.sortedBy { it.second }.take(4).forEach { hints.add(vocab[it.first]!!) }
            }
        }
        return Result(res.take(40), dym, hints, null)
    }
}
