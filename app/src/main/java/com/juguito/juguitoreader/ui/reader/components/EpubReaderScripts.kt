package com.juguito.juguitoreader.ui.reader.components

import com.juguito.juguitoreader.ui.reader.ReaderTheme

internal const val EPUB_BODY_SIZE = 14
internal const val EPUB_LINE_HEIGHT = 1.6f

internal fun viewportScript(): String = """
    var meta = document.createElement('meta');
    meta.name = 'viewport';
    meta.content = 'width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes';
    document.getElementsByTagName('head')[0].appendChild(meta);
""".trimIndent()

internal fun styleScript(theme: ReaderTheme): String {
    val css = """
        html, body {
            background-color: ${theme.bgColor} !important;
            color: ${theme.textColor} !important;
            margin: 0 !important;
            padding: 0 !important;
            max-width: 100% !important;
            overflow-x: hidden !important;
            -webkit-text-size-adjust: 100% !important;
            --jr-bg: ${theme.bgColor};
            --jr-text: ${theme.textColor};
        }
        body {
            display: block !important;
            padding-top: 12vh !important;
            padding-left: 24px !important;
            padding-right: 24px !important;
            padding-bottom: 6vh !important;
            line-height: $EPUB_LINE_HEIGHT !important;
            font-size: ${EPUB_BODY_SIZE}px !important;
            text-align: justify !important;
        }
        * {
            max-width: 100% !important;
            box-sizing: border-box !important;
            overflow-wrap: break-word !important;
            word-wrap: break-word !important;
        }
        img, svg, image {
            display: block !important;
            max-width: 100% !important;
            height: auto !important;
            margin: 1.5em auto !important;
            object-fit: contain !important;
        }
        h1, h2, h3 {
            text-align: center !important;
            margin-bottom: 2em !important;
            page-break-after: avoid !important;
        }
        ::selection {
            background-color: rgba(255,127,80,0.35) !important;
        }
    """.trimIndent().replace("\n", " ")

    return "var style = document.createElement('style'); style.innerHTML = '$css'; document.head.appendChild(style);"
}

internal fun themeScript(theme: ReaderTheme): String = """
    document.documentElement.style.setProperty('background-color', '${theme.bgColor}', 'important');
    document.body.style.setProperty('background-color', '${theme.bgColor}', 'important');
    document.documentElement.style.setProperty('color', '${theme.textColor}', 'important');
    document.body.style.setProperty('color', '${theme.textColor}', 'important');
""".trimIndent()

internal fun restoreScrollScript(scrollPosition: Float): String = """
    setTimeout(function() {
        var scrollableHeight = document.body.scrollHeight - window.innerHeight;
        var targetPos = $scrollPosition;
        if (targetPos > 1.1) {
            window.scrollTo(0, targetPos);
        } else if (scrollableHeight > 0) {
            window.scrollTo(0, scrollableHeight * targetPos);
        }
        AndroidBridge.reportScrollPosition(currentScrollPercent(), chapterIndex);
        if (typeof updateReadingTime === 'function') updateReadingTime();
    }, 100);
""".trimIndent()

internal fun behaviorScript(scrollPosition: Float, wpm: Int, currentChapterIndex: Int): String = """
    var wpm = $wpm;
    var chapterIndex = $currentChapterIndex;

    function currentScrollPercent() {
        var scrollableHeight = document.body.scrollHeight - window.innerHeight;
        if (scrollableHeight <= 0) return 1.0;
        if (window.scrollY >= scrollableHeight - 5) return 1.0;
        return Math.max(0, Math.min(1, window.scrollY / scrollableHeight));
    }

    function currentWordsRead() {
        var totalWords = document.body.innerText.split(/\s+/).length;
        return Math.round(totalWords * currentScrollPercent());
    }

    function updateReadingTime() {
        var totalWords = document.body.innerText.split(/\s+/).length;
        var scrollPercent = currentScrollPercent();
        var minutesLeft = Math.ceil(totalWords * (1 - scrollPercent) / wpm);

        AndroidBridge.reportTimeRemaining(minutesLeft, chapterIndex);
        AndroidBridge.reportWordsRead(Math.round(totalWords * scrollPercent), chapterIndex);
    }

    var targetPos = $scrollPosition;
    setTimeout(function() {
        document.fonts.ready.then(function() {
            var scrollableHeight = document.body.scrollHeight - window.innerHeight;
            if (targetPos > 1.1) {
                window.scrollTo(0, targetPos);
            } else if (scrollableHeight > 0) {
                window.scrollTo(0, scrollableHeight * targetPos);
            }
            AndroidBridge.reportScrollPosition(currentScrollPercent(), chapterIndex);
            AndroidBridge.reportInitialWordsRead(currentWordsRead(), chapterIndex);
            updateReadingTime();
        });
    }, 100);

    var scrollTimeout;
    function scheduleProgressReport() {
        clearTimeout(scrollTimeout);
        scrollTimeout = setTimeout(function () {
            AndroidBridge.reportScrollPosition(currentScrollPercent(), chapterIndex);
            updateReadingTime();
        }, 500);
    }

    window.onscroll = scheduleProgressReport;
    window.addEventListener('resize', scheduleProgressReport);
    if (typeof ResizeObserver !== 'undefined') {
        new ResizeObserver(scheduleProgressReport).observe(document.documentElement);
    }

    var startY = 0;
    var isAtTop = false;
    var isAtBottom = false;

    window.addEventListener('touchstart', function(e) {
        startY = e.touches[0].clientY;
        isAtTop = (window.scrollY <= 5);

        var scrollableHeight = document.body.scrollHeight - window.innerHeight;
        isAtBottom = (window.scrollY >= scrollableHeight - 5);
    }, {passive: true});

    window.addEventListener('touchmove', function(e) {
        if (!isAtTop && !isAtBottom) return;
        var currentY = e.touches[0].clientY;
        var deltaY = startY - currentY;

        if ((isAtTop && deltaY < 0) || (isAtBottom && deltaY > 0)) {
            AndroidBridge.updateOverscroll(deltaY);
        }
    }, {passive: true});

    window.addEventListener('touchend', function(e) {
        AndroidBridge.updateOverscroll(0);

        var endY = e.changedTouches[0].clientY;
        var deltaY = startY - endY;

        if (isAtBottom && deltaY > 80) {
            AndroidBridge.goToNextChapter();
        }
        else if (isAtTop && deltaY < -80) {
            AndroidBridge.goToPreviousChapter();
        }
    }, {passive: true});

    var selectionTimer;
    document.addEventListener('selectionchange', function() {
        clearTimeout(selectionTimer);
        selectionTimer = setTimeout(reportSelection, 250);
    });

    function reportSelection() {
        var sel = window.getSelection();
        if (!sel || sel.isCollapsed || sel.rangeCount === 0) {
            AndroidBridge.reportTextSelected('', '', '', currentScrollPercent(), chapterIndex, false, 0, 0, 0, 0);
            return;
        }
        var range = sel.getRangeAt(0);
        if (selectionHitsMark(range)) {
            AndroidBridge.reportTextSelected('', '', '', currentScrollPercent(), chapterIndex, true, 0, 0, 0, 0);
            return;
        }
        var quote = sel.toString().replace(/\u00ad/g, '').replace(/\s+/g, ' ').trim();
        if (!quote) {
            AndroidBridge.reportTextSelected('', '', '', currentScrollPercent(), chapterIndex, false, 0, 0, 0, 0);
            return;
        }
        var prefix = contextAround(range.startContainer, range.startOffset, true);
        var suffix = contextAround(range.endContainer, range.endOffset, false);
        var rect = range.getBoundingClientRect();
        AndroidBridge.reportTextSelected(
            quote, prefix, suffix, currentScrollPercent(), chapterIndex, false,
            rect.left, rect.top, rect.right, rect.bottom
        );
    }

    function contextAround(container, offset, before) {
        if (!container || container.nodeType !== 3) return '';
        var nodes = textNodes();
        var index = nodes.indexOf(container);
        if (index < 0) return '';
        var out = before
            ? nodes[index].textContent.substring(0, offset)
            : nodes[index].textContent.substring(offset);
        if (before) {
            for (var i = index - 1; i >= 0 && out.length < 48; i--) out = nodes[i].textContent + out;
            out = out.replace(/\u00ad/g, '').replace(/\s+/g, ' ');
            return out.substring(Math.max(0, out.length - 48));
        }
        for (var j = index + 1; j < nodes.length && out.length < 48; j++) out = out + nodes[j].textContent;
        return out.replace(/\u00ad/g, '').replace(/\s+/g, ' ').substring(0, 48);
    }

    function selectionHitsMark(range) {
        var marks = document.querySelectorAll('.jr-mark');
        for (var i = 0; i < marks.length; i++) {
            try {
                if (range.intersectsNode(marks[i])) return true;
            } catch (e) {}
        }
        return false;
    }
""".trimIndent()
