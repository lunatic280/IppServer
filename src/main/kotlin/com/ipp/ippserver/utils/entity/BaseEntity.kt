package com.ipp.ippserver.utils.entity

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import kotlin.time.Instant

@MappedSuperclass
class BaseEntity() {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null

    @field:CreationTimestamp
    @field:Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null
        protected set

    @field:UpdateTimestamp
    @field:Column(name = "updated_at", nullable = false, updatable = false)
    var updatedAt: Instant? = null
        protected set
}