package com.ipp.ippserver.question.utils

import org.apache.pdfbox.Loader
import java.io.File
import java.util.concurrent.ConcurrentLinkedDeque

data class PDFChunk(
    val index: Int,
    val startPage: Int,
    val endPage: Int
)


