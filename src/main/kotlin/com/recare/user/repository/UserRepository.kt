package com.recare.user.repository

import com.recare.user.domain.User
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface UserRepository : JpaRepository<User, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :userId")
    fun findByIdForUpdate(@Param("userId") userId: Long): User?

    fun findByLoginId(loginId: String): User?
    fun existsByLoginId(loginId: String): Boolean

    /** 아이디 찾기 — 한 번호/이메일에 여러 계정이 있을 수 있다. */
    fun findAllByNameAndPhoneOrderByCreatedAtAsc(name: String, phone: String): List<User>
    fun findAllByNameAndEmailOrderByCreatedAtAsc(name: String, email: String): List<User>

    fun findByLoginIdAndPhone(loginId: String, phone: String): User?
    fun findByLoginIdAndEmail(loginId: String, email: String): User?
}
