package com.juguito.juguitoreader.ui.reader.components

import android.content.Context
import android.graphics.Bitmap
import android.view.ContextThemeWrapper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import androidx.webkit.WebViewAssetLoader
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.model.Bookmark
import com.juguito.juguitoreader.ui.reader.ReaderEvent
import com.juguito.juguitoreader.ui.reader.ReaderFont
import com.juguito.juguitoreader.ui.reader.ReaderTheme
import com.juguito.juguitoreader.ui.reader.ReaderUiState
import com.juguito.juguitoreader.utils.resolveWpm
import java.io.File

private const val JS_BRIDGE_NAME = "AndroidBridge"
private const val STYLE_REVEAL_TIMEOUT_MS = 2_000L

private class WebViewHolder(
    var loader: WebViewAssetLoader,
    var baseDir: String,
    var theme: ReaderTheme,
    var font: ReaderFont,
    var scrollPosition: Float,
    var wpm: Int,
    var chapterIndex: Int,
    var pendingJump: Bookmark? = null,
    var appliedJumpId: Int? = null,
    var loadedUrl: String? = null,
    var chapterBookmarks: List<Bookmark> = emptyList(),
    var paintKey: String = "",
    var runtimeReady: Boolean = false,
    var captureBookmarkRequest: Int = 0,
    var appliedCaptureRequest: Int = 0,
    var clearSelectionRequest: Int = 0,
    var appliedClearRequest: Int = 0,
    var pendingActiveMarkId: Int? = null,
    var pendingActiveColor: String = "#FF7F50",
    var appliedActiveKey: String = ""
) {
    var isDestroyed: Boolean = false
    var pendingReveal: Runnable? = null
    var consumeTap: Boolean = false
    var pendingToggle: Runnable? = null
}

@Composable
fun EpubWebView(
    state: ReaderUiState.Success,
    onEvent: (ReaderEvent) -> Unit,
    onOverscroll: (Float) -> Unit,
    systemMenu: SystemMenuState
) {
    val primaryHex = "#%06X".format(0xFFFFFF and MaterialTheme.colorScheme.primary.toArgb())
    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp, bottom = if (state.layout.footer.isEmpty()) 16.dp else 0.dp),
        factory = { context ->
            val holder = WebViewHolder(
                loader = createAssetLoader(context, state.epubContent.baseDir),
                baseDir = state.epubContent.baseDir,
                theme = state.theme,
                font = state.readerFont,
                scrollPosition = state.readingProgress.scrollPosition,
                wpm = resolveWpm(state.bookSessions),
                chapterIndex = state.currentChapterIndex
            )

            ReaderWebView(ContextThemeWrapper(context, R.style.Theme_JuguitoReader_WebView)).apply {
                tag = holder
                onSystemActionsChanged = { systemMenu.actions = it }
                systemMenu.perform = { id -> performSystemAction(id) }
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(state.theme.bgColor.toColorInt())
                visibility = View.INVISIBLE

                addJavascriptInterface(
                    AndroidBridge(
                        onEvent = onEvent,
                        onOverscroll = onOverscroll,
                        onConsumeTap = { post { holder.consumeTap = true } }
                    ),
                    JS_BRIDGE_NAME
                )

                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                        return holder.loader.shouldInterceptRequest(request.url)
                    }

                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        return request.url.host != WebViewAssetLoader.DEFAULT_DOMAIN
                    }

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        holder.runtimeReady = false
                        holder.appliedActiveKey = ""
                        view?.let { hideUntilStyled(it, holder) }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        val loadedView = view ?: return
                        val payload = bookmarkPayload(holder.chapterBookmarks)
                        val script = listOf(
                            viewportScript(),
                            styleScript(holder.theme),
                            readerFontScript(holder.font, preservePosition = false),
                            behaviorScript(holder.scrollPosition, holder.wpm, holder.chapterIndex),
                            bookmarkEngineScript(),
                            "paintBookmarks($payload);"
                        ).joinToString(separator = "\n")
                        loadedView.evaluateJavascript(script) {
                            holder.runtimeReady = true
                            val latest = bookmarkPayload(holder.chapterBookmarks)
                            holder.paintKey = latest
                            if (latest != payload) {
                                loadedView.evaluateJavascript("paintBookmarks($latest);", null)
                            }
                            if (holder.appliedCaptureRequest != holder.captureBookmarkRequest) {
                                holder.appliedCaptureRequest = holder.captureBookmarkRequest
                                loadedView.evaluateJavascript("captureBookmarkHere();", null)
                            }
                            revealStyledContent(loadedView, holder)
                            holder.appliedActiveKey = ""
                            applyActiveMark(loadedView, holder)
                        }
                        val bookmark = holder.pendingJump
                        if (bookmark != null && holder.appliedJumpId != bookmark.id) {
                            holder.appliedJumpId = bookmark.id
                            loadedView.evaluateJavascript(jumpToBookmarkScript(bookmark), null)
                        }
                        holder.loadedUrl = loadedView.url
                    }

                    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                        val deadView = view ?: return true
                        releaseWebView(deadView)
                        onEvent(ReaderEvent.OnRenderProcessGone)
                        return true
                    }
                }

                val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapUp(e: MotionEvent): Boolean {
                        holder.pendingToggle?.let { removeCallbacks(it) }
                        val toggle = Runnable {
                            if (!holder.consumeTap) onEvent(ReaderEvent.OnToggleControls)
                            holder.consumeTap = false
                            holder.pendingToggle = null
                        }
                        holder.pendingToggle = toggle
                        postDelayed(toggle, 100)
                        return true
                    }
                })

                setOnTouchListener { _, event ->
                    gestureDetector.onTouchEvent(event)
                    false
                }

                settings.apply {
                    javaScriptEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    textZoom = 100
                }
            }
        },
        update = { webView ->
            val holder = webView.tag as WebViewHolder

            if (!holder.isDestroyed) {
                if (holder.baseDir != state.epubContent.baseDir) {
                    holder.baseDir = state.epubContent.baseDir
                    holder.loader = createAssetLoader(webView.context, state.epubContent.baseDir)
                }
                holder.scrollPosition = state.readingProgress.scrollPosition
                if (holder.font != state.readerFont) {
                    holder.font = state.readerFont
                    if (webView.url == state.currentChapterUrl) {
                        webView.evaluateJavascript(readerFontScript(holder.font, preservePosition = true), null)
                    }
                }

                if (holder.theme != state.theme) {
                    holder.theme = state.theme
                    webView.setBackgroundColor(state.theme.bgColor.toColorInt())
                    webView.evaluateJavascript(themeScript(state.theme), null)
                }

                val newWpm = resolveWpm(state.bookSessions)
                val wpmChanged = holder.wpm != newWpm
                holder.wpm = newWpm

                holder.chapterIndex = state.currentChapterIndex

                holder.pendingJump = state.pendingJump
                if (state.pendingJump == null) holder.appliedJumpId = null

                val chapterHref = state.epubContent.spine.getOrNull(state.currentChapterIndex)
                holder.chapterBookmarks = state.bookmarks.filter { it.chapterHref == chapterHref }
                holder.captureBookmarkRequest = state.captureBookmarkRequest
                holder.clearSelectionRequest = state.clearSelectionRequest
                holder.pendingActiveMarkId = state.markMenuId
                holder.pendingActiveColor = primaryHex

                if (webView.url != state.currentChapterUrl) {
                    webView.loadUrl(state.currentChapterUrl)
                } else {
                    if (wpmChanged) {
                        webView.evaluateJavascript(
                            "wpm = $newWpm; if (typeof updateReadingTime === 'function') updateReadingTime();",
                            null
                        )
                    }
                    if (holder.loadedUrl == webView.url && holder.runtimeReady) {
                        val bookmark = holder.pendingJump
                        if (bookmark != null && holder.appliedJumpId != bookmark.id) {
                            holder.appliedJumpId = bookmark.id
                            webView.evaluateJavascript(jumpToBookmarkScript(bookmark), null)
                        }
                        if (holder.appliedCaptureRequest != holder.captureBookmarkRequest) {
                            holder.appliedCaptureRequest = holder.captureBookmarkRequest
                            webView.evaluateJavascript("captureBookmarkHere();", null)
                        }
                        val paintPayload = bookmarkPayload(holder.chapterBookmarks)
                        if (paintPayload != holder.paintKey) {
                            holder.paintKey = paintPayload
                            webView.evaluateJavascript("paintBookmarks($paintPayload);", null)
                        }
                        if (holder.appliedClearRequest != holder.clearSelectionRequest) {
                            holder.appliedClearRequest = holder.clearSelectionRequest
                            webView.evaluateJavascript(
                                "var sel = window.getSelection(); if (sel) sel.removeAllRanges();",
                                null
                            )
                        }
                        applyActiveMark(webView, holder)
                    }
                }

                if (webView.settings.textZoom != state.textZoom) {
                    webView.settings.textZoom = state.textZoom
                    webView.evaluateJavascript(restoreScrollScript(state.readingProgress.scrollPosition), null)
                }
            }
        },
        onRelease = { webView ->
            releaseWebView(webView)
        }
    )
}

private fun applyActiveMark(webView: WebView, holder: WebViewHolder) {
    if (!holder.runtimeReady || holder.loadedUrl != webView.url) return
    val key = "${holder.pendingActiveMarkId ?: "none"}:${holder.pendingActiveColor}"
    if (holder.appliedActiveKey == key) return
    holder.appliedActiveKey = key
    val id = holder.pendingActiveMarkId?.toString() ?: "null"
    webView.evaluateJavascript("setActiveMark($id, '${holder.pendingActiveColor}');", null)
}

private fun createAssetLoader(context: Context, baseDir: String): WebViewAssetLoader =
    WebViewAssetLoader.Builder()
        .setDomain(WebViewAssetLoader.DEFAULT_DOMAIN)
        .readerFonts(context)
        .addPathHandler("/epub/", WebViewAssetLoader.InternalStoragePathHandler(context, File(baseDir)))
        .build()

private fun hideUntilStyled(webView: WebView, holder: WebViewHolder) {
    holder.pendingReveal?.let(webView::removeCallbacks)
    webView.setBackgroundColor(holder.theme.bgColor.toColorInt())
    webView.visibility = View.INVISIBLE

    val reveal = Runnable { webView.visibility = View.VISIBLE }
    holder.pendingReveal = reveal
    webView.postDelayed(reveal, STYLE_REVEAL_TIMEOUT_MS)
}

private fun revealStyledContent(webView: WebView, holder: WebViewHolder) {
    holder.pendingReveal?.let(webView::removeCallbacks)
    holder.pendingReveal = null
    if (!holder.isDestroyed) webView.visibility = View.VISIBLE
}

private fun releaseWebView(webView: WebView) {
    val holder = webView.tag as? WebViewHolder
    if (holder?.isDestroyed == true) return
    holder?.isDestroyed = true
    holder?.pendingReveal?.let(webView::removeCallbacks)
    holder?.pendingReveal = null

    (webView.parent as? ViewGroup)?.removeView(webView)
    webView.stopLoading()
    webView.removeJavascriptInterface(JS_BRIDGE_NAME)
    webView.destroy()
}
