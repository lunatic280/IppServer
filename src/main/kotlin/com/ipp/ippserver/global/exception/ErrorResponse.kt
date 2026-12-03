package com.ipp.ippserver.global.exception

data class ErrorResponse(
    val code: String,
    val message: String,
    val errors: List<FieldErrorDetail> = emptyList()
)
