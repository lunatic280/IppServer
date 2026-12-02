package com.ipp.ippserver.auth.data

data class LoginRequest(
    val email: String,
    val password: String
)
