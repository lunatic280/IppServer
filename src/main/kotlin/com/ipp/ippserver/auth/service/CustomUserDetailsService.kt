package com.ipp.ippserver.auth.service

import com.ipp.ippserver.auth.CustomUserDetails
import com.ipp.ippserver.user.repository.UserRepository
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class CustomUserDetailsService(
    private val userRepository: UserRepository
): UserDetailsService {
    override fun loadUserByUsername(username: String): UserDetails {
        val normalizedEmail = username.trim().lowercase()
        val user = userRepository.findByEmail(normalizedEmail)
            ?: throw UsernameNotFoundException("사용자를 찾을  수 없습니다. $normalizedEmail")

        return CustomUserDetails(
            userId = requireNotNull(user.id) { "사용자 ID가 존재하지 않습니다." },
            email = user.email,
            encodePassword = user.password,
            role = user.role
        )
    }
}