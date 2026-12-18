package com.juguito.juguitoreader.domain.model

data class TbrEntry(
    val id: Long = 0,
    val title: String = "",
    val author: String = "",
    val series: String = "",
    val genre: String = "",
    val coverUrl: String? = null
)
