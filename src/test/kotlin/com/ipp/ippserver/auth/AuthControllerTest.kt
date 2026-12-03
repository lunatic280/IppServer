package com.ipp.ippserver.auth

import com.ipp.ippserver.auth.controller.AuthController
import com.ipp.ippserver.auth.data.LoginRequest
import com.ipp.ippserver.auth.data.SignUpRequest
import com.ipp.ippserver.auth.service.AuthService
import com.ipp.ippserver.auth.service.CustomUserDetailsService
import com.ipp.ippserver.config.SecurityConfig
import com.ipp.ippserver.user.domain.User
import com.ipp.ippserver.user.domain.UserRole
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import tools.jackson.databind.ObjectMapper
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.get

@WebMvcTest(controllers = [AuthController::class])
@Import(SecurityConfig::class)
class AuthControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @MockitoBean
    private lateinit var authService: AuthService

    @MockitoBean
    private lateinit var customUserDetailsService: CustomUserDetailsService

    @Test
    fun `회원가입 성공 시 201 Created와 사용자 정보를 반환한다`() {
        val request = SignUpRequest(
            email = "test@test.com",
            password = "test1234",
            username = "test",
        )

        val savedUser = User.create(
            request.email,
            request.password,
            request.username
        ).apply {
            ReflectionTestUtils.setField(this, "id", 1L)
        }

        given(authService.signUp(request)).willReturn(savedUser)

        mockMvc.post("/api/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status{ isCreated() }
            jsonPath("$.userId") { value(1) }
            jsonPath("$.email") { value("test@test.com") }
        }
    }

    @Test
    fun `이메일 형식이 올바르지 않으면 400과 INVALID_INPUT을 반환합니다`() {
        val request = SignUpRequest("not-an-email", "password1234", "test")

        mockMvc.post("/api/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.errors[0].field") { value("email") }
        }
    }

    @Test
    fun `공백으로만 이루어진 8자 비밀번호는 400을 반환한다`() {
        val request = SignUpRequest("test@example.com", "            ", "test")

        mockMvc.post("/api/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(request)
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("INVALID_INPUT") }
            jsonPath("$.errors[0].field") { value("password") }
        }

        then(authService).shouldHaveNoInteractions()
    }

    @Test
    fun `필수 필드가 누락된 JSON 요청은 400과 MALFORMED_REQUEST를 반환한다`() {
        mockMvc.post("/api/auth/signup") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "test@example.com"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.code") { value("MALFORMED_REQUEST") }
        }
    }

    @Test
    fun `로그인 후 발급된 세션으로 내 정보 조회 및 로그아웃이 동작한다`() {
        val encoded = requireNotNull(passwordEncoder.encode("password1234"))
        given(customUserDetailsService.loadUserByUsername("test@example.com"))
            .willReturn(CustomUserDetails(1L, "test@example.com", encoded, UserRole.ADMIN))

        val loginRequest = mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(LoginRequest(
                "TEST@example.com",
                "password1234"
            ))
        }.andExpect {
            status { isOk() }
            jsonPath("$.userId") {value(1)}
            jsonPath("$.email") {value("test@example.com")}
        }.andReturn()

        val session = loginRequest.request.getSession(false) as
                MockHttpSession

        mockMvc.post("/api/auth/logout") {
            this.session = session
        }.andExpect {
            status { isNoContent() }
        }

        mockMvc.get("/api/auth/me") {
            this.session = session
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `미인증 상태에서 me 조회 시 401을 반환한다`() {
        mockMvc.get("/api/auth/me")
            .andExpect {
                status { isUnauthorized() }
            }
    }

    @Test
    fun `CustomUserDetails로 인증된 상태에서 me 조회 시 200을 반환한다`() {
        val principal = CustomUserDetails(1L, "test@example.com", "encoded", UserRole.USER)

        mockMvc.get("/api/auth/me") {
            with(user(principal))
        }.andExpect {
            status { isOk() }
            jsonPath("$.userId") { value(1) }
            jsonPath("$.email") { value("test@example.com") }
        }
    }

}