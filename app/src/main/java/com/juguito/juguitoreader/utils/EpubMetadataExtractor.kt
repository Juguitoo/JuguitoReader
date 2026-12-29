package com.juguito.juguitoreader.utils

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.juguito.juguitoreader.utils.FileUtils.writeBounded
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipInputStream

/** Metadata read from an EPUB package during import. */
data class EpubMetaData(
    val title: String?,
    val author: String?,
    val series: String?,
    val seriesOrder: Double?,
    val genres: List<String>,
    val publisher: String?,
    val coverUrl: String?
)

/** Maximum number of bytes extracted for an EPUB cover. */
internal const val MAX_COVER_BYTES = 20L * 1024 * 1024

internal object EpubMetadataExtractor {
    fun extractMetadata(context: Context, uri: Uri, persistCover: Boolean): EpubMetaData {
        var title: String? = null
        var author: String? = null
        var series: String? = null
        var seriesOrder: Double? = null
        val genres = mutableListOf<String>()
        var publisher: String? = null
        var coverId: String? = null
        var coverHref: String? = null
        var coverUrl: String? = null
        var opfPath = ""

        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zip ->
                    var entry = zip.nextEntry

                    while(entry != null) {
                        if (entry.name.endsWith(".opf")) {
                            opfPath = entry.name
                            val parser = Xml.newPullParser()
                            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                            parser.setInput(zip, null)

                            var eventType = parser.eventType

                            while(eventType != XmlPullParser.END_DOCUMENT) {
                                if (eventType == XmlPullParser.START_TAG) {
                                    val tagName = parser.name ?: ""

                                    if (tagName.contains("title", ignoreCase = true) && title == null) {
                                        title = parser.nextText()
                                    } else if (tagName.contains("creator", ignoreCase = true) && author == null) {
                                        author = parser.nextText()
                                    } else if (tagName.contains("subject", ignoreCase = true)) {
                                        val genre = parser.nextText()
                                        if (!genre.isNullOrBlank()) genres.add(genre)
                                    } else if (tagName.equals("meta", ignoreCase = true)) {
                                        val nameAttr = parser.getAttributeValue(null, "name")
                                        val contentAttr = parser.getAttributeValue(null, "content")

                                        when (nameAttr) {
                                            "calibre:series" -> {
                                                series = contentAttr
                                            }
                                            "calibre:series_index" -> {
                                                seriesOrder = contentAttr.toDoubleOrNull()
                                            }
                                            "cover" -> {
                                                coverId = contentAttr
                                            }
                                        }
                                    } else if (tagName.contains("publisher", ignoreCase = true) && publisher == null) {
                                        publisher = parser.nextText()
                                    } else if (tagName.contains("item", ignoreCase = true) && coverId != null) {
                                        val idAttr = parser.getAttributeValue(null, "id")
                                        val hrefAttr = parser.getAttributeValue(null, "href")
                                        if (idAttr == coverId && hrefAttr != null) coverHref = hrefAttr
                                    }
                                }
                                eventType = parser.next()
                            }
                            break
                        }
                        entry = zip.nextEntry
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (coverHref != null) {
            var coverFile: File? = null
            try {
                val opfDir = if (opfPath.contains("/")) opfPath.substringBeforeLast("/") + "/" else ""
                val fullCoverZipPath = opfDir + coverHref
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    ZipInputStream(inputStream).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            if (entry.name == fullCoverZipPath) {
                                coverFile = if (persistCover) {
                                    File(context.filesDir, "cover_${System.currentTimeMillis()}.jpg")
                                } else {
                                    File(context.cacheDir, "covers/cover_${System.currentTimeMillis()}.jpg").also { it.parentFile?.mkdirs() }
                                }
                                writeBounded(zip, coverFile, MAX_COVER_BYTES)
                                coverUrl = coverFile.absolutePath
                                break
                            }
                            entry = zip.nextEntry
                        }
                    }
                }
            } catch (e: Exception) {
                coverFile?.delete()
                coverUrl = null
                e.printStackTrace()
            }
        }
        return EpubMetaData(
            title = title,
            author = author,
            series = series,
            seriesOrder = seriesOrder,
            genres = genres,
            publisher = publisher,
            coverUrl = coverUrl
        )
    }
}
