package com.ipp.ippserver.auth.service

import com.ipp.ippserver.auth.CustomUserDetails
import com.ipp.ippserver.user.repository.UserRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

// Spring Security 로그인 인증 시 DB에서 사용자를 조회해 UserDetails로 변환하는 서비스
@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
): UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        // 로그인 식별자(이메일) 정규화 후 DB 조회 (없으면 인증 실패 예외 발생)
        val normalizedEmail = username.trim().lowercase()
        val user = userRepository.findByEmail(normalizedEmail)
            ?: throw UsernameNotFoundException("사용자를 찾을  수 없습니다. $normalizedEmail")

        // 조회한 회원 정보를 Spring Security 인증 주체(CustomUserDetails)로 래핑해 반환
        return CustomUserDetails(
            userId = requireNotNull(user.id) { "사용자 ID가 존재하지 않습니다." },
            email = user.email,
            encodePassword = user.password,
            role = user.role
        )
    }
}