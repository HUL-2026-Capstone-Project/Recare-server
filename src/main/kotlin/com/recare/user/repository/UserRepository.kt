package com.recare.user.repository

import com.recare.user.domain.User
import org.springframework.data.jpa.repository.JpaRepository

interface UserRepository : JpaRepository<User, Long> {
    fun findByLoginId(loginId: String): User?
    fun existsByLoginId(loginId: String): Boolean

    /** 아이디 찾기 — 한 번호/이메일에 여러 계정이 있을 수 있다. */
    fun findAllByNameAndPhoneOrderByCreatedAtAsc(name: String, phone: String): List<User>
    fun findAllByNameAndEmailOrderByCreatedAtAsc(name: String, email: String): List<User>

    fun findByLoginIdAndPhone(loginId: String, phone: String): User?
    fun findByLoginIdAndEmail(loginId: String, email: String): User?
}
