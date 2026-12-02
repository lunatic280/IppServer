package com.ipp.ippserver.utils.entity

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import org.hibernate.proxy.HibernateProxy
import java.time.Instant

/**
 * TODO SEQUENCE 또는 jOOQ 기반 배치 INSERT 변경
 */

@MappedSuperclass
@Access(AccessType.FIELD)
abstract class BaseEntity {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @field:CreationTimestamp
    @field:Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant? = null
        protected set

    @field:UpdateTimestamp
    @field:Column(name = "updated_at", nullable = false)
    var updatedAt: Instant? = null
        protected set

    final override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null) return false

        val thisEffectiveClass = effectiveClass(this)
        val otherEffectiveClass = effectiveClass(other)
        if (thisEffectiveClass != otherEffectiveClass) return false

        val otherEntity = other as? BaseEntity ?: return false
        val thisId = effectiveId(this)
        val otherId = effectiveId(otherEntity)

        return thisId != null && thisId == otherId
    }

    final override fun hashCode(): Int = effectiveClass(this).hashCode()

    override fun toString(): String =
        "${effectiveClass(this).simpleName}(id=${effectiveId(this)})"

    private fun effectiveClass(obj: Any): Class<*> =
        if (obj is HibernateProxy) obj.hibernateLazyInitializer.persistentClass else obj.javaClass

    private fun effectiveId(entity: BaseEntity): Any? =
        if (entity is HibernateProxy) entity.hibernateLazyInitializer.identifier else entity.id
}