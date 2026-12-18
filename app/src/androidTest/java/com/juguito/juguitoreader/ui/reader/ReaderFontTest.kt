package com.juguito.juguitoreader.ui.reader

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.ui.reader.components.readerFontScript
import com.juguito.juguitoreader.ui.reader.components.readerFonts
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class ReaderFontTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var web: WebView

    @Test
    fun bundledFacesLoadOfflinePreserveEmphasisAndRestorePublisherFont() {
        val loaded = CompletableFuture<Unit>()
        val paragraph = "<p>¿Qué ocurrió? ¡Árboles y cigüeñas! <i>Más allá</i> del río, <b>él</b> vio <b><i>la montaña.</i></b></p>"
        rule.setContent {
            AndroidView(modifier = Modifier.size(300.dp, 420.dp), factory = { context ->
                val loader = WebViewAssetLoader.Builder().readerFonts(context).build()
                WebView(context).apply {
                    web = this
                    settings.javaScriptEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                            loader.shouldInterceptRequest(request.url)
                        override fun onPageFinished(view: WebView, url: String) {
                            loaded.complete(Unit)
                        }
                    }
                    val html = "<meta name='viewport' content='width=device-width'>" +
                        "<style>p {font:14px monospace}</style><body>${paragraph.repeat(60)}</body>"
                    loadDataWithBaseURL("https://appassets.androidplatform.net/epub/test.html", html, "text/html", "utf-8", null)
                }
            }, onRelease = { it.destroy() })
        }
        loaded.get(15, TimeUnit.SECONDS)
        runJs("""
            scrollTo(0,600);
            var chapterIndex = 3, baseline = 0;
            function currentWordsRead() { return 123; }
            function scheduleProgressReport() {}
            var AndroidBridge = { reportInitialWordsRead: function(words, chapter) {
                if (chapter === 3) baseline = words;
            }};
        """.trimIndent())
        for (zoom in listOf(80, 100, 160)) {
            rule.runOnUiThread { web.settings.textZoom = zoom }
            checkBundledFonts()
        }
        runJs(readerFontScript(ReaderFont.ORIGINAL, true))
        assertThat(runJs("getComputedStyle(document.querySelector('p')).fontFamily")).contains("monospace")
    }

    private fun checkBundledFonts() {
        for (font in ReaderFont.entries.filter { it.regular != null }) {
            runJs("baseline = 0")
            runJs(readerFontScript(font, true) + """
                window.loadedFaces = 0;
                Promise.all(['normal','italic','bold','italic bold'].map(function(style) {
                    return document.fonts.load(style + ' 14px JR_${font.name}');
                })).then(function(faces) {
                    window.loadedFaces = faces.filter(function(f) { return f.length && f[0].status === 'loaded'; }).length;
                });
            """.trimIndent())
            rule.waitUntil(10000) { runJs("window.loadedFaces") == "4" }
            rule.waitUntil(5000) { runJs("baseline") == "123" }
            assertThat(runJs("getComputedStyle(document.querySelector('p')).fontFamily")).contains("JR_${font.name}")
            assertThat(runJs("getComputedStyle(document.querySelector('i')).fontStyle")).contains("italic")
            assertThat(runJs("getComputedStyle(document.querySelector('b')).fontWeight")).isEqualTo("\"700\"")
            assertThat(runJs("document.body.scrollWidth <= innerWidth && scrollY > 0")).isEqualTo("true")
        }
    }

    private fun runJs(script: String): String {
        val result = CompletableFuture<String>()
        rule.runOnUiThread { web.evaluateJavascript(script) { result.complete(it) } }
        return result.get(5, TimeUnit.SECONDS)
    }
}
