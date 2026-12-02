package com.ipp.ippserver.auth

import com.ipp.ippserver.user.domain.UserRole
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class CustomUserDetails(
    val userId: Long,
    private val email: String,
    private val encodePassword: String,
    private val role: UserRole
) : UserDetails {
    override fun getUsername(): String = email
    override fun getPassword(): String = encodePassword
    override fun getAuthorities(): Collection<GrantedAuthority> =
        listOf(SimpleGrantedAuthority("ROLE_${role.name}"))
}