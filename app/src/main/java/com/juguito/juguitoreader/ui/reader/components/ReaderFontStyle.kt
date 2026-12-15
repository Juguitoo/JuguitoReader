package com.juguito.juguitoreader.ui.reader.components

import android.content.Context
import android.webkit.WebResourceResponse
import androidx.webkit.WebViewAssetLoader
import com.juguito.juguitoreader.ui.reader.ReaderFont

private const val FONT_PATH = "/reader-fonts/"

private val fontResources = ReaderFont.entries.flatMap {
    listOfNotNull(it.regular, it.italic, it.bold, it.boldItalic)
}.associateBy { it.toString() }

internal fun WebViewAssetLoader.Builder.readerFonts(context: Context) =
    addPathHandler(FONT_PATH) { path ->
        fontResources[path]?.let { id ->
            WebResourceResponse(if (id in openDyslexicFaces) "font/otf" else "font/ttf",
                null, context.resources.openRawResource(id))
        }
    }

private val openDyslexicFaces = with(ReaderFont.OPEN_DYSLEXIC) { setOf(regular, italic, bold, boldItalic) }

private fun ReaderFont.css(): String {
    if (this == ReaderFont.ORIGINAL) return ""
    if (this == ReaderFont.DEFAULT) return "body { font-family: Georgia, serif !important; }"
    val family = "JR_$name"
    fun face(id: Int?, style: String, weight: String) = if (id == null) "" else
        "@font-face{font-family:$family;src:url(https://${WebViewAssetLoader.DEFAULT_DOMAIN}$FONT_PATH$id);" +
            "font-style:$style;font-weight:$weight;}"
    val weight = if (bold == null) "400 700" else "400"
    return face(regular, "normal", weight) + face(italic, "italic", weight) +
        face(bold, "normal", "700") + face(boldItalic, "italic", "700") + """
        body { font-family: $family, serif !important; }
        body :is(p, div, span, li, blockquote, a, em, strong, i, b, small, section, article,
                 h1, h2, h3, h4, h5, h6, dt, dd, td, th, figcaption, cite, q, mark):not(code *, pre *, kbd *, samp *, svg *, math *) {
            font-family: $family, serif !important;
        }
        body, body p, body li, body blockquote { line-height: $lineHeight !important; }
        ${if (this == ReaderFont.OPEN_DYSLEXIC) "body, body p { text-align: start !important; }" else ""}
    """.trimIndent()
}

// Keep the same line in view even when a wider face changes the number of lines.
internal fun readerFontScript(font: ReaderFont, preservePosition: Boolean): String = """
    (function() {
        var style = document.getElementById('jr-reader-font');
        if (!style) {
            style = document.createElement('style');
            style.id = 'jr-reader-font';
            document.head.appendChild(style);
        }
        var anchor = $preservePosition && window.scrollY > 0 && document.caretRangeFromPoint
            ? document.caretRangeFromPoint(innerWidth / 2, innerHeight / 3) : null;
        var top = anchor && anchor.getBoundingClientRect().top;
        var css = `${font.css()}`;
        style.textContent = css;
        if ($preservePosition) {
            document.body.offsetHeight;
            document.fonts.ready.then(function() {
                if (style.textContent !== css) return;
                if (anchor && anchor.startContainer.isConnected)
                    window.scrollBy(0, anchor.getBoundingClientRect().top - top);
                // Reflow changes the scroll fraction without adding any reading.
                if (typeof currentWordsRead === 'function' && typeof AndroidBridge !== 'undefined') {
                    AndroidBridge.reportInitialWordsRead(currentWordsRead(), chapterIndex);
                    scheduleProgressReport();
                }
            });
        }
    })();
""".trimIndent()
