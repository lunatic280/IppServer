package com.ipp.ippserver.global.exception.handler

import com.ipp.ippserver.global.exception.ErrorResponse
import com.ipp.ippserver.global.exception.FieldErrorDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    //Valid 검증 실패 -> 400 Bad Request
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val fieldErrors = e.bindingResult.fieldErrors.map {
            FieldErrorDetail(
                field = it.field,
                message = it.defaultMessage ?: "올바르지 않은 값입니다.",
            )
        }
        return ResponseEntity.badRequest().body(
            ErrorResponse(
                code = "INVALID_INPUT",
                message = "입력값을 확인해 주세요.",
                errors = fieldErrors,
            )
        )
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleNotReadable(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> {
        return ResponseEntity.badRequest().body(
            ErrorResponse(
                code = "MALFORMED_REQUEST",
                message = "요청 본문 형식이 올바르지 않거나 필수 필드가 누락되었습니다."
            )
        )
    }
}