package com.ipp.ippserver.question.controller

import com.ipp.ippserver.question.data.PDFExtractResponse
import com.ipp.ippserver.question.service.PdfExtractService
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.nio.file.Files

@RestController
@RequestMapping("/api/questions")
class QuestionController(
    private val pdfExtractService: PdfExtractService
) {
    @PostMapping("/extract", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun extract(
        @RequestParam("file") file: MultipartFile
    ): ResponseEntity<PDFExtractResponse> {
        if (file.isEmpty) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "업로드된 파일이 비어 있습니다.")
        }

        val isPdf = file.contentType == MediaType.APPLICATION_PDF_VALUE ||
                file.originalFilename?.endsWith(".pdf", ignoreCase = true) == true

        if (!isPdf) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "PDF 파일만 업로드할 수 있습니다.")
        }


        val tempFile = Files.createTempFile("ipp-pdf", ".pdf").toFile()
        return try {
            file.transferTo(tempFile)

            val text = runBlocking {
                withTimeoutOrNull(60_000L) {
                    pdfExtractService.extractText(tempFile)
                }
            } ?: throw ResponseStatusException(
                HttpStatus.GATEWAY_TIMEOUT,
                "PDF 텍스트 추출 시간이 초과되었습니다."
            )

            ResponseEntity.ok(PDFExtractResponse(text))
        } finally {
            tempFile.delete()
        }
    }
}