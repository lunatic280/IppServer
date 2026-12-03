package com.ipp.ippserver.auth.service

import com.ipp.ippserver.auth.data.SignUpRequest
import com.ipp.ippserver.user.domain.User
import com.ipp.ippserver.user.repository.UserRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentMatchers.any
import org.mockito.BDDMockito.given
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.springframework.security.crypto.password.PasswordEncoder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
@ExtendWith(MockitoExtension::class)
class AuthServiceTest {

    @Mock
    private lateinit var userRepository: UserRepository

    @Mock
    private lateinit var passwordEncoder: PasswordEncoder

    @InjectMocks
    private lateinit var authService: AuthService


    @Test
    fun `회원가입 시 이메일은 소문자 정규화되고 비밀번호는 암호화되어 저장된다`() {
        val request = SignUpRequest( "   Test@Example.com  ",
            "password1234", "test   ")
        given(userRepository.existsByEmail("test@example.com")).willReturn(false)
        given(userRepository.existsByUsername("test")).willReturn(false)
        given(passwordEncoder.encode("password1234")).willReturn("encode-pw")
        given(userRepository.save(any(User::class.java))).willAnswer {
            it.arguments[0] as User
        }

        val result = authService.signUp(request)

        assertEquals("test@example.com", result.email)
        assertEquals("test", result.username)
        assertEquals("encode-pw", result.password)
    }

    @Test
    fun `이미 사용 중인 이메일이면 예외가 발생한다`() {
        val request = SignUpRequest("test@example.com", "password1234",
             "test")
        given(userRepository.existsByEmail("test@example.com")).willReturn(true)

        assertFailsWith<IllegalArgumentException> {
            authService.signUp(request)
        }
    }

}