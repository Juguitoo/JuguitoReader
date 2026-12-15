package com.juguito.juguitoreader.domain.model

enum class FooterItem { CHAPTER, REMAINING, PROGRESS, CLOCK, BATTERY, SESSION }
enum class ReaderShortcut { TEXT, BRIGHTNESS, THEME, FONT, FOOTER, RULER }

data class ReaderLayout(
    val footer: List<FooterItem> = listOf(FooterItem.CHAPTER, FooterItem.REMAINING),
    val shortcuts: List<ReaderShortcut> = listOf(ReaderShortcut.TEXT, ReaderShortcut.BRIGHTNESS, ReaderShortcut.THEME),
    val rulerEnabled: Boolean = false,
    val rulerPosition: Float = 0.4f
) {
    // An empty side means the reader explicitly hid all items in that section.
    fun encode(): String = footer.joinToString(",") + ":" + shortcuts.joinToString(",") +
        ":$rulerEnabled:$rulerPosition"

    companion object {
        fun decode(value: String?): ReaderLayout {
            val sections = value?.split(':') ?: return ReaderLayout()
            if (sections.size != 2 && sections.size != 4) return ReaderLayout()
            return ReaderLayout(
                footer = parse(sections[0], FooterItem.entries),
                shortcuts = parse(sections[1], ReaderShortcut.entries),
                rulerEnabled = sections.getOrNull(2).toBoolean(),
                rulerPosition = sections.getOrNull(3)?.toFloatOrNull()?.takeIf { it in 0f..1f } ?: ReaderLayout().rulerPosition
            )
        }

        private fun <T : Enum<T>> parse(raw: String, choices: List<T>): List<T> =
            raw.split(',').mapNotNull { name -> choices.find { it.name == name } }.distinct()
    }
}
