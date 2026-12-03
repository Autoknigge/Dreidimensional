package de.autoknigge.dreitypenmatrix

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/** Senden und PDF erstellen: ganze Seite oder markierte Textteile. Das PDF entsteht lokal und wird über „Senden an“ weitergegeben (inkl. Drucken). */
object Export {

    class Item(val text: String, val bold: Boolean, val size: Float)

    const val NO_SHARE = "noshare"

    /** Sammelt die sichtbaren Texte einer Seite in Reihenfolge (ohne anklickbare Kacheln und Knöpfe). */
    fun collect(root: View, out: MutableList<Item> = ArrayList()): List<Item> {
        if (root.tag == NO_SHARE) return out
        if (root is TextView) {
            val t = root.text?.toString()?.trim().orEmpty()
            if (t.length > 1) out.add(Item(t, root.typeface?.isBold == true, root.textSize / root.resources.displayMetrics.scaledDensity))
            return out
        }
        if (root is ViewGroup) {
            if (root.isClickable) return out
            for (i in 0 until root.childCount) collect(root.getChildAt(i), out)
        }
        return out
    }

    fun plainText(items: List<Item>, title: String): String =
        (listOf(title) + items.map { it.text }).joinToString("\n\n") + "\n\nDreidimensional – eine Idee von autoknigge.de"

    fun sendText(ctx: Context, subject: String, text: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(Intent.createChooser(i, "Senden an"))
    }

    fun sendPdf(ctx: Context, title: String, items: List<Item>) {
        val file = createPdf(ctx, title, items)
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, "PDF senden an"))
    }

    private fun safeName(s: String) = s.replace(Regex("[^A-Za-z0-9ÄÖÜäöüß_-]+"), "_").trim('_').take(60).ifEmpty { "Dreidimensional" }

    fun createPdf(ctx: Context, title: String, items: List<Item>): File {
        val dir = File(ctx.cacheDir, "pdf").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val file = File(dir, "Dreidimensional_${safeName(title)}.pdf")
        val pw = 595; val ph = 842; val m = 46; val footer = 30
        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun newPage() {
            page?.let { drawFooter(it, pw, ph, pageNo); doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNo).create())
            y = m.toFloat()
        }
        newPage()
        val all = ArrayList<Item>()
        all.add(Item(title, true, 20f))
        all.addAll(items)
        for ((idx, it) in all.withIndex()) {
            val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = (if (idx == 0) 20f else it.size * 0.78f)
                typeface = if (it.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val w = pw - 2 * m
            val layout = StaticLayout.Builder.obtain(it.text, 0, it.text.length, paint, w)
                .setLineSpacing(0f, 1.18f).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            var line = 0
            while (line < layout.lineCount) {
                val room = ph - footer - m - y
                var end = line
                while (end < layout.lineCount && layout.getLineBottom(end) - layout.getLineTop(line) <= room) end++
                if (end == line) { newPage(); continue }
                val c = page!!.canvas
                c.save()
                c.translate(m.toFloat(), y - layout.getLineTop(line))
                c.clipRect(0f, layout.getLineTop(line).toFloat(), w.toFloat(), layout.getLineBottom(end - 1).toFloat())
                layout.draw(c)
                c.restore()
                y += (layout.getLineBottom(end - 1) - layout.getLineTop(line)).toFloat()
                line = end
                if (line < layout.lineCount) newPage()
            }
            y += if (idx == 0) 14f else 9f
        }
        page?.let { drawFooter(it, pw, ph, pageNo); doc.finishPage(it) }
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawFooter(p: PdfDocument.Page, pw: Int, ph: Int, no: Int) {
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { color = 0xFF777777.toInt(); textSize = 8.5f }
        p.canvas.drawText("Dreidimensional – eine Idee von autoknigge.de", 46f, (ph - 20).toFloat(), paint)
        p.canvas.drawText("Seite $no", (pw - 46 - 40).toFloat(), (ph - 20).toFloat(), paint)
    }
}
