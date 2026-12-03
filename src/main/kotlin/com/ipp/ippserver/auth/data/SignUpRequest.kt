package com.ipp.ippserver.auth.data

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class SignUpRequest(
    @field:NotBlank(message = "이메일은 필수입니다.")
    @field:Email(message = "올바른 이메일 형식이 아닙니다.")
    @field:Size(max = 255, message = "이메일은 최대 255자까지 입력할 수 있습니다.")
    val email: String,

    @field:NotBlank(message = "비밀번호는 필수입니다.")
    @field:Size(min = 8, max = 72, message = "비밀번호는 8자 이상 72자 이하로 입력해주세요.")
    val password: String,

    @field:NotBlank(message = "사용자 이름은 필수입니다.")
    @field:Size(max = 20, message = "사용자 이름은 최대 20자까지 입력할 수 있습니다.")
    val username: String
)
