package com.recare.hospital.domain

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "hospitals")
class Hospital(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, unique = true, length = 20)
    var institutionCode: String = "",

    @Column(nullable = false, length = 150)
    var name: String = "",

    @Column(length = 10)
    var postalCode: String? = null,

    @Column(nullable = false, length = 255)
    var address: String = "",

    @Column(length = 50)
    var phone: String? = null,

    @Column(precision = 10, scale = 7)
    var latitude: BigDecimal? = null,

    @Column(precision = 10, scale = 7)
    var longitude: BigDecimal? = null,

    @Column(nullable = false)
    var isDesignated: Boolean = false,

    @Column(length = 100)
    var specialty: String? = null,

    @Column(nullable = false)
    var supportsCompensation: Boolean = false,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
