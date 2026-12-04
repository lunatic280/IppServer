package com.ipp.ippserver.question.service

import com.ipp.ippserver.question.utils.PDF
import com.ipp.ippserver.question.utils.PDFChunk

import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.coroutineScope

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.springframework.stereotype.Service
import java.io.File
import java.util.concurrent.ConcurrentLinkedDeque

@Service
class PdfExtractService(
    private val pdfDispatcher: ExecutorCoroutineDispatcher,
    private val pdfSemaphore: Semaphore
) {
    suspend fun extractText(
        file: File,
        workerCount: Int = 4,
        chunkSize: Int = 50
    ): String {

        require(chunkSize > 0) { "chunkSize must be > 0" }
        require(workerCount > 0) { "workerCount must be > 0" }

        return pdfSemaphore.withPermit {
            Loader.loadPDF(file).use { initialDoc ->
                val queue = PDF.divideWorkerChunk(totalPage = initialDoc.numberOfPages,
                    chunkSize = chunkSize)

                if (queue.isEmpty()) return@withPermit ""

                val results = arrayOfNulls<String>(queue.size)
                val actualWorkers = minOf(workerCount, queue.size)

                coroutineScope {
                    repeat(actualWorkers) { idx ->
                        launch(pdfDispatcher) {
                            if (idx == 0) {
                                extractChunks(initialDoc, queue, results)
                            } else {
                                Loader.loadPDF(file).use { doc ->
                                    extractChunks(doc, queue, results)
                                }
                            }
                        }
                    }
                }
                results.joinToString("") { it ?: error("누락된 청크 발생") }
            }
        }
    }

    private suspend fun extractChunks(
        document: PDDocument,
        queue: ConcurrentLinkedDeque<PDFChunk>,
        results: Array<String?>
    ) {
        val stripper = PDFTextStripper()
        while (true) {
            currentCoroutineContext().ensureActive()
            val chunk = queue.poll() ?: break
            stripper.startPage = chunk.startPage
            stripper.endPage = chunk.endPage
            results[chunk.index] = stripper.getText(document)
        }
    }
}