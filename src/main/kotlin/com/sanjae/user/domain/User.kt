package com.sanjae.user.domain

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "users")
class User(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 50)
    var name: String = "",

    var birthDate: LocalDate? = null,

    @Column(length = 20)
    var gender: String? = null,

    @Column(nullable = false, unique = true, length = 30)
    var phone: String = "",

    @Column(length = 100)
    var email: String? = null,

    @Column(nullable = false)
    var passwordHash: String = "",

    @Column(length = 255)
    var address: String? = null,

    @Column(length = 255)
    var workAddress: String? = null,

    @Column(length = 100)
    var jobType: String? = null,

    @Column(length = 50)
    var workerType: String? = null,

    @Column(length = 20)
    var language: String = "KO",

    var isVerified: Boolean = false,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)