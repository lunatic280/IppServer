package com.ipp.ippserver.question.utils

import org.apache.pdfbox.Loader
import java.io.File
import java.util.concurrent.ConcurrentLinkedDeque

class PDF {
    companion object {
        fun divideWorkerChunk(totalPage: Int, chunkSize: Int): ConcurrentLinkedDeque<PDFChunk> {
            val size = chunkSize
            var chunk = 1
            var index = 0
            val queue = ConcurrentLinkedDeque<PDFChunk>()
            while (chunk <= totalPage) {
                val start = chunk
                val end = minOf(chunk + size - 1, totalPage)
                val pdfChunk = PDFChunk(
                    index = index,
                    startPage = start,
                    endPage = end
                )
                queue.addLast(pdfChunk)
                index++
                chunk += size
            }
            return queue
        }

        fun getTotalPage(file: File): Int {
            return Loader.loadPDF(file).use {
                it.numberOfPages
            }
        }
    }
}