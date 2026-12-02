package com.ipp.ippserver.auth.data

data class SignUpRequest(
    val email: String,
    val password: String,
    val username: String
)
