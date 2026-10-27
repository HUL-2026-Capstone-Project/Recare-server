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

    /** 예전 단일 진료과목 칸. 지금은 쓰지 않고 진료과목은 [HospitalSpecialty] 에 둔다 */
    @Column(length = 100)
    var specialty: String? = null,

    /** 심평원 종별 (상급종합, 종합병원, 병원, 의원 …). 심평원 목록에서 못 찾은 병원은 null */
    @Column(length = 30)
    var hospitalType: String? = null,

    /** 심평원 암호화 요양기호. 심평원 데이터와 다시 맞출 때 쓴다 */
    @Column(length = 120)
    var hiraYkiho: String? = null,

    @Column(nullable = false)
    var supportsCompensation: Boolean = false,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
