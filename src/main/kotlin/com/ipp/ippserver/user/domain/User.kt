package com.ipp.ippserver.user.domain

import com.ipp.ippserver.utils.entity.BaseEntity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Table
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Column

@Table(name = "user")
class User(
    @field:Column(name = "email", unique = true, nullable = false)
    private var email: String,

    @field:Column(name = "password", unique = true, nullable = false)
    private var password: String,

    @field:Column(name = "username", unique = true, nullable = false)
    private var username: String,

): BaseEntity() {
    fun getEmail(): String {
        return email
    }

    fun getUsername(): String {
        return username
    }
}