package com.ipp.ippserver.user.domain

import com.ipp.ippserver.utils.entity.BaseEntity
import jakarta.persistence.Access
import jakarta.persistence.AccessType
import jakarta.persistence.Table
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated


/**
 * 답변 개인화를 위한 회원 생성
 *
 * field Access 설정
 *
 * @param email 가입 이메일
 * @param password 비밀번호
 * @param username 사용자 닉네임
 *
 *
 *
 */

@Entity
@Table(name = "users")
@Access(AccessType.FIELD)
class User protected constructor(
    email: String,
    password: String,
    username: String,
    role: UserRole = UserRole.USER,
): BaseEntity() {
    @Column(name = "email", unique = true, nullable = false, length = 255)
    var email: String = email
        protected set

    @Column(name = "password", nullable = false, length = 255)
    var password: String = password
        protected set

    @Column(name = "username", unique = true, nullable = false, length = 20)
    var username: String = username
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    var role: UserRole = role
        protected set


    companion object {
        fun create(
            email: String,
            encodedPassword: String,
            username: String,
        ): User {

            val generalEmail = email.trim().lowercase()
            val trimmedUsername = username.trim()

            require(generalEmail.isNotBlank()) { "이메일은 비어 있을 수 없습니다." }
            require(encodedPassword.isNotBlank()) { "비밀번호는 비어 있을 수 없습니다." }
            require(trimmedUsername.isNotBlank()) { "사용자 이름은 비어 있을 수 없습니다." }

            return User(
                email = generalEmail,
                password = encodedPassword,
                username = trimmedUsername,
                role = UserRole.USER
            )
        }
    }
}