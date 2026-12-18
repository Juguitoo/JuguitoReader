package com.juguito.juguitoreader.ui.reader

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.ui.reader.components.bookmarkEngineScript
import org.junit.Test
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class BookmarkPageScriptTest {
    @Test
    fun tappingChapterPinConsumesTapWithoutOpeningImage() {
        val script = """
            var consumed = false;
            var opened = false;
            var AndroidBridge = {
                consumeReaderTap: function() { consumed = true; },
                reportPinnedImageTapped: function() { opened = true; }
            };
            ${bookmarkEngineScript()}
            paintBookmarks([[7, 'IMAGE', '', '', '', 'map.png', '', '']]);
            document.querySelector('.jr-image-pin svg').dispatchEvent(new MouseEvent('click', { bubbles: true }));
            consumed && !opened;
        """.trimIndent()
        checkScript("<img src='map.png'>", script)
    }

    @Test
    fun repeatedQuoteUsesBothSidesOfContextAcrossInlineElementsAndSoftHyphens() {
        val body = """
            <p>Left: same words other</p>
            <p>Different: same words end</p>
            <p id="target">Left: sa&shy;me   <em>words</em> end</p>
        """.trimIndent()
        val script = """
            ${bookmarkEngineScript()}
            paintBookmarks([[7, 'NOTE', 'same words', 'Left: ', ' end', '', 'BLUE', 'Note']]);
            var target = document.getElementById('target');
            var match = locateQuote('same words', 'Left: ', ' end');
            var marked = Array.from(target.querySelectorAll('.jr-mark')).map(function(n) { return n.textContent; });
            target.contains(match.start.node) && target.contains(match.end.node) &&
                normalizeQuote(marked.join('')) === 'same words' &&
                document.querySelectorAll('p:not(#target) .jr-mark').length === 0;
        """.trimIndent()
        checkScript(body, script)
    }

    private fun checkScript(body: String, script: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val result = CompletableFuture<String>()
        lateinit var webView: WebView
        instrumentation.runOnMainSync {
            webView = WebView(instrumentation.targetContext).apply {
                settings.javaScriptEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(script) { result.complete(it) }
                    }
                }
                loadDataWithBaseURL(null, "<html><body>$body</body></html>", "text/html", "utf-8", null)
            }
        }
        try {
            assertThat(result.get(15, TimeUnit.SECONDS)).isEqualTo("true")
        } finally {
            instrumentation.runOnMainSync { webView.destroy() }
        }
    }
}
