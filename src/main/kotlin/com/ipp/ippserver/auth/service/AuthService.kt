package com.ipp.ippserver.auth.service

import com.ipp.ippserver.auth.data.SignUpRequest
import com.ipp.ippserver.user.domain.User
import com.ipp.ippserver.user.repository.UserRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {

    // 회원가입: 입력값 정규화·중복/비밀번호 검증 후 비밀번호를 암호화해 사용자 저장
    @Transactional
    fun signUp(request: SignUpRequest): User {
        val normalizedEmail = request.email.trim().lowercase()
        val trimmedUsername = request.username.trim()

        // 이메일·사용자 이름 중복 및 비밀번호 최소 길이 검증
        require(!userRepository.existsByEmail(normalizedEmail)) { "이미 사용 중인 이메일 입니다." }
        require(!userRepository.existsByUsername(trimmedUsername)) { "이미 사용 중인 사용자 이름입니다." }
        require(request.password.length >= 8) { "비밀번호는 8자 이상입니다." }

        // 평문 비밀번호를 BCrypt로 해싱한 뒤 회원 엔티티 생성 및 저장
        val encodePassword = requireNotNull(passwordEncoder.encode(request.password))
        val user = User.create(
            email = normalizedEmail,
            encodedPassword = encodePassword,
            username = trimmedUsername,
        )
        return userRepository.save(user)
    }
}