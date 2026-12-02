package com.ipp.ippserver.auth.controller

import com.ipp.ippserver.auth.CustomUserDetails
import com.ipp.ippserver.auth.data.AuthUserResponse
import com.ipp.ippserver.auth.data.LoginRequest
import com.ipp.ippserver.auth.data.SignUpRequest
import com.ipp.ippserver.auth.service.AuthService
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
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
    private val sessionStrategy = ChangeSessionIdAuthenticationStrategy()
    private val logoutHandler = SecurityContextLogoutHandler()

    @PostMapping("/signup")
    fun signUp(@RequestBody request: SignUpRequest): ResponseEntity<AuthUserResponse> {
        val user = authService.signUp(request)
        return ResponseEntity.status(HttpStatus.CREATED).body(
            AuthUserResponse(
                userId = requireNotNull(user.id),
                email = user.email
            )
        )
    }

    @PostMapping("/login")
    fun login(
        @RequestBody request: LoginRequest,
        httpRequest: HttpServletRequest,
        httpResponse: HttpServletResponse
    ): ResponseEntity<AuthUserResponse> {
        val token = UsernamePasswordAuthenticationToken.unauthenticated(
            request.email.trim().lowercase(),
            request.password,
        )

        val authentication = authenticationManager.authenticate(token)

        sessionStrategy.onAuthentication(authentication, httpRequest, httpResponse)

        val context= SecurityContextHolder.createEmptyContext()
        context.authentication = authentication
        SecurityContextHolder.setContext(context)
        securityContextRepository.saveContext(context, httpRequest, httpResponse)

        val principal = authentication.principal as CustomUserDetails
        return ResponseEntity.ok(
            AuthUserResponse(userId = principal.userId, email = principal.username)
        )
    }

    @PostMapping("/logout")
    fun logout(
        httpRequest: HttpServletRequest,
        httpResponse: HttpServletResponse,
        authentication: Authentication?
    ): ResponseEntity<Void> {
        logoutHandler.logout(httpRequest, httpResponse, authentication)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/me")
    fun me(@AuthenticationPrincipal user: CustomUserDetails): ResponseEntity<AuthUserResponse> {
        return ResponseEntity.ok(
            AuthUserResponse(userId = user.userId, email = user.username)
        )
    }


}