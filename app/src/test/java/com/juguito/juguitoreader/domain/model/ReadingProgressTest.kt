package com.juguito.juguitoreader.domain.model

import com.google.common.truth.Truth.assertThat
import com.juguito.juguitoreader.domain.enums.ProgressUnit
import org.junit.Test

class ReadingProgressTest {

    @Test
    fun `digital percentage includes the clamped scroll offset`() {
        val progress = progress(
            unit = ProgressUnit.DIGITAL,
            total = 4,
            current = 1,
            scrollPosition = 1.5f,
        )

        assertThat(progress.percentage).isEqualTo(50)
    }

    @Test
    fun `physical percentage ignores digital scroll offset`() {
        val chapterProgress = progress(
            unit = ProgressUnit.CHAPTERS,
            total = 40,
            current = 12,
            scrollPosition = 0.99f,
        )
        val pageProgress = progress(
            unit = ProgressUnit.PAGES,
            total = 200,
            current = 50,
            scrollPosition = 0.99f,
        )

        assertThat(chapterProgress.percentage).isEqualTo(30)
        assertThat(pageProgress.percentage).isEqualTo(25)
    }

    @Test
    fun `percentage is null when current or total is unavailable or invalid`() {
        assertThat(progress(total = null, current = 1).percentage).isNull()
        assertThat(progress(total = 0, current = 1).percentage).isNull()
        assertThat(progress(total = 10, current = null).percentage).isNull()
        assertThat(progress(total = 10, current = -1).percentage).isNull()
    }

    @Test
    fun `percentage keeps zero progress and clamps completed progress`() {
        assertThat(progress(total = 10, current = 0).percentage).isEqualTo(0)
        assertThat(progress(total = 10, current = 11).percentage).isEqualTo(100)
    }

    @Test
    fun `incomplete physical progress never rounds up to complete`() {
        assertThat(progress(unit = ProgressUnit.PAGES, total = 500, current = 498).percentage)
            .isEqualTo(99)
        assertThat(progress(unit = ProgressUnit.PAGES, total = 500, current = 499).percentage)
            .isEqualTo(99)
    }

    @Test
    fun `complete physical progress reaches one hundred percent`() {
        assertThat(progress(unit = ProgressUnit.PAGES, total = 500, current = 500).percentage)
            .isEqualTo(100)
    }

    private fun progress(
        unit: ProgressUnit = ProgressUnit.DIGITAL,
        total: Int?,
        current: Int?,
        scrollPosition: Float = 0f,
    ) = ReadingProgress(
        bookId = 1,
        progressUnit = unit,
        totalValue = total,
        currentValue = current,
        scrollPosition = scrollPosition,
        lastReadAt = 0L,
    )
}
