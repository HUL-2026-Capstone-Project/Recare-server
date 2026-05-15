package com.sanjae.user.repository

import com.sanjae.user.domain.User
import org.springframework.data.jpa.repository.JpaRepository

interface UserRepository : JpaRepository<User, Long> {
    fun findByPhone(phone: String): User?
    fun existsByPhone(phone: String): Boolean
}