package com.example.myapplication

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

object DocReader {
    private const val MAX_BYTES = 10 * 1024 * 1024

    fun read(ctx: Context, uri: Uri): Extracted {
        val name = displayName(ctx, uri).lowercase()
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Can't open this file")
        if (bytes.size > MAX_BYTES) error("File too large (max 10 MB)")
        return when {
            name.endsWith(".pdf") -> Extracted.Text(pdfText(ctx, bytes))
            name.endsWith(".docx") -> Extracted.Text(zipText(bytes) { it == "word/document.xml" })
            name.endsWith(".pptx") -> Extracted.Text(zipText(bytes) {
                it.startsWith("ppt/slides/slide") && it.endsWith(".xml")
            })
            name.endsWith(".xlsx") -> Extracted.Text(zipText(bytes) { it == "xl/sharedStrings.xml" })
            name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".csv") ->
                Extracted.Text(bytes.toString(Charsets.UTF_8))
            else -> error("Unsupported file. Use PDF, DOCX, PPTX, XLSX or TXT")
        }
    }

    /** Reads the text layer of a PDF on the phone. Scanned (image-only) PDFs have none. */
    fun pdfText(ctx: Context, bytes: ByteArray): String {
        PDFBoxResourceLoader.init(ctx.applicationContext)
        val text = PDDocument.load(bytes).use { doc -> PDFTextStripper().getText(doc) }.trim()
        if (text.isBlank()) {
            error("This PDF has no selectable text (it may be scanned). Try a text-based PDF, or a Word or PowerPoint file.")
        }
        return text
    }

    fun displayName(ctx: Context, uri: Uri): String =
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        } ?: uri.lastPathSegment.orEmpty()

    private fun zipText(bytes: ByteArray, match: (String) -> Boolean): String {
        val parts = mutableListOf<Pair<String, String>>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                if (match(e.name)) parts += e.name to xmlToText(zin.readBytes().toString(Charsets.UTF_8))
                e = zin.nextEntry
            }
        }
        val text = parts
            .sortedBy { Regex("\\d+").find(it.first)?.value?.toIntOrNull() ?: 0 }
            .joinToString("\n\n") { it.second }
        if (text.isBlank()) error("No readable text found in this file")
        return text
    }

    private fun xmlToText(xml: String): String = xml
        .replace(Regex("</(w:p|a:p|si|row)>"), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&apos;", "'")
        .lines().map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString("\n")
}
