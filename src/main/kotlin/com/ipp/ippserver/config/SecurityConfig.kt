package com.ipp.ippserver.config

import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher

@Configuration
@EnableWebSecurity
class SecurityConfig {

    // 비밀번호 단방향 해싱 및 로그인 검증에 사용할 인코더
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    // 인증 정보(SecurityContext)를 HttpSession에 저장·복원하는 저장소 (필터와 컨트롤러가 공유)
    @Bean
    fun securityContextRepository(): SecurityContextRepository =
        HttpSessionSecurityContextRepository()

    // AuthController에서 수동 로그인 시 인증을 위임하기 위해 AuthenticationManager 빈 노출
    @Bean
    fun authenticationManager(
        configuration: AuthenticationConfiguration,
    ): AuthenticationManager = configuration.authenticationManager

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        securityContextRepository: SecurityContextRepository,
    ): SecurityFilterChain {
        http {
            // 개발/API 테스트 단계에서는 비활성화, 프론트엔드 배포 시 CSRF 전략 적용 필요
            csrf { disable() }
            // REST API 방식 로그인을 사용하므로 기본 폼 로그인·HTTP Basic 인증 비활성화
            formLogin { disable() }
            httpBasic { disable() }

            // 회원가입·로그인만 비인증 허용, 나머지 모든 API는 로그인 필요
            authorizeHttpRequests {
                authorize(DispatcherTypeRequestMatcher(DispatcherType.ERROR), permitAll)
                authorize("/api/auth/signup", permitAll)
                authorize("/api/auth/login", permitAll)
                authorize(anyRequest, authenticated)
            }

            // 이후 요청에서 세션 쿠키(JSESSIONID)로 인증 상태를 복원할 수 있도록 저장소 연결
            securityContext {
                this.securityContextRepository = securityContextRepository
            }

            // 미인증 요청 시 HTML 리다이렉트나 403 대신 401 반환
            exceptionHandling {
                authenticationEntryPoint = HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
            }
        }
        return http.build()
    }
}