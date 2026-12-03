package com.ipp.ippserver.auth.controller

import com.ipp.ippserver.auth.CustomUserDetails
import com.ipp.ippserver.auth.data.AuthUserResponse
import com.ipp.ippserver.auth.data.LoginRequest
import com.ipp.ippserver.auth.data.SignUpRequest
import com.ipp.ippserver.auth.service.AuthService
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController


@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService,
    private val authenticationManager: AuthenticationManager,
    private val securityContextRepository: SecurityContextRepository
) {
    // 로그인 시 기존 세션 ID를 교체해 세션 고정 공격(Session Fixation) 방지
    private val sessionStrategy = ChangeSessionIdAuthenticationStrategy()
    // 로그아웃 시 서버 HttpSession 무효화 및 SecurityContext 초기화 담당
    private val logoutHandler = SecurityContextLogoutHandler()

    // 회원가입 처리 후 생성된 사용자 정보 반환 (201 Created)
    @PostMapping("/signup")
    fun signUp(@Valid @RequestBody request: SignUpRequest): ResponseEntity<AuthUserResponse> {
        val user = authService.signUp(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(
            AuthUserResponse(
                userId = requireNotNull(user.id),
                email = user.email
            )
        )
    }

    // 이메일·비밀번호 검증 후 세션 기반 인증 상태 저장 및 JSESSIONID 발급
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody request: LoginRequest,
        httpRequest: HttpServletRequest,
        httpResponse: HttpServletResponse
    ): ResponseEntity<AuthUserResponse> {
        // 1. 이메일 정규화 후 미인증 토큰 생성
        val token = UsernamePasswordAuthenticationToken.unauthenticated(
            request.email.trim().lowercase(),
            request.password,
        )

        // 2. AuthenticationManager에 인증 위임 (CustomUserDetailsService 조회 + BCrypt 비밀번호 검증)
        val authentication = authenticationManager.authenticate(token)

        // 3. 기존 세션이 있을 경우 세션 ID 교체 (세션 고정 공격 방어)
        sessionStrategy.onAuthentication(authentication, httpRequest, httpResponse)

        // 4. 새 SecurityContext에 인증 객체 저장 후 HttpSession에 명시적으로 영속화
        val context= SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, httpRequest, httpResponse)

        // 5. 인증 완료된 사용자 정보 반환
        val principal = authentication.principal as CustomUserDetails
        return ResponseEntity.ok(
            AuthUserResponse(userId = principal.userId, email = principal.username)
        )
    }

    // 현재 세션 무효화 및 SecurityContext 제거 (204 No Content)
    @PostMapping("/logout")
    fun logout(
        httpRequest: HttpServletRequest,
        httpResponse: HttpServletResponse,
        authentication: Authentication?
    ): ResponseEntity<Void> {
        logoutHandler.logout(httpRequest, httpResponse, authentication)
        return ResponseEntity.noContent().build()
    }

    // 세션에서 복원된 현재 로그인 사용자 정보 조회
    @GetMapping("/me")
    fun me(@AuthenticationPrincipal user: CustomUserDetails): ResponseEntity<AuthUserResponse> {
        return ResponseEntity.ok(
            AuthUserResponse(userId = user.userId, email = user.username)
        )
    }


}