package com.juguito.juguitoreader.ui.reader

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookmarkKind
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import com.juguito.juguitoreader.domain.model.Book
import com.juguito.juguitoreader.domain.model.Bookmark
import com.juguito.juguitoreader.domain.model.EpubContent
import com.juguito.juguitoreader.domain.model.ReadingProgress
import com.juguito.juguitoreader.ui.reader.bookmark.BookmarksSheet
import com.juguito.juguitoreader.ui.theme.JuguitoReaderTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

class PinnedImageViewerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun closeButtonAndBackReturnToImageList() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("reader", ".png", context.cacheDir)
        try {
            file.outputStream().use {
                Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            val image = Bookmark(
                id = 7, bookId = 1, kind = BookmarkKind.IMAGE, chapterHref = "chapter.xhtml",
                quote = "Map", prefix = "", suffix = "", imageSrc = file.name, color = null,
                noteText = "Image caption", scrollPosition = 0f, createdAt = 0L
            )
            val initial = ReaderUiState.Success(
                book = Book(id = 1, title = "Book", author = "Author", isPhysical = false),
                epubContent = EpubContent(context.cacheDir.absolutePath, listOf(image.chapterHref), emptyList()),
                readingProgress = ReadingProgress(1, ProgressUnit.DIGITAL, 1, 0, 0f, 0L),
                bookSessions = emptyList(), bookmarks = listOf(image), currentChapterIndex = 0,
                showBookmarkList = true, libraryTab = LibraryTab.IMAGES
            )
            compose.setContent {
                var state by remember { mutableStateOf(initial) }
                JuguitoReaderTheme {
                    if (state.showBookmarkList) BookmarksSheet(state) { event ->
                        state = when (event) {
                            is ReaderEvent.OnOpenPinnedImage -> state.copy(openImageId = event.id)
                            ReaderEvent.OnClosePinnedImage -> state.copy(openImageId = null)
                            ReaderEvent.OnCloseLibrarySheet -> state.copy(showBookmarkList = false)
                            else -> error("Unexpected event: $event")
                        }
                    }
                }
            }

            val caption = compose.onNodeWithText("Image caption")
            val close = compose.onNodeWithContentDescription(context.getString(R.string.close_image))
            caption.performClick()
            close.assertIsDisplayed().performTouchInput { click() }
            close.assertDoesNotExist()
            caption.assertIsDisplayed().performClick()
            close.assertIsDisplayed()
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            compose.waitForIdle()
            close.assertDoesNotExist()
            caption.assertIsDisplayed()
        } finally {
            file.delete()
        }
    }
}
