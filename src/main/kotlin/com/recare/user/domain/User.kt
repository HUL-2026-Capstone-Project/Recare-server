package com.recare.user.domain

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "users")
class User(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    /** 로그인 식별자. 사용자가 직접 정한다. */
    @Column(name = "login_id", nullable = false, unique = true, length = 30)
    var loginId: String = "",

    @Column(nullable = false, length = 50)
    var name: String = "",

    /** 주민등록번호 앞 6자리 + 뒷자리 첫 자리에서 도출한다. 원본은 저장하지 않는다. */
    var birthDate: LocalDate? = null,

    @Column(length = 20)
    var gender: String? = null,

    /**
     * 본인인증에 쓰는 휴대폰 번호. 로그인 식별자가 아니므로 unique 가 아니다.
     * 한 번호로 여러 계정을 만들 수 있고, 아이디 찾기에서 함께 조회된다.
     */
    @Column(nullable = false, length = 30)
    var phone: String = "",

    /** 통신사 (SKT / KT / LGU / MVNO) */
    @Column(length = 20)
    var carrier: String? = null,

    @Column(length = 100)
    var email: String? = null,

    @Column(nullable = false)
    var passwordHash: String = "",

    @Column(length = 255)
    var address: String? = null,

    @Column(length = 20)
    var language: String = "KO",

    @Column(name = "is_verified", nullable = false)
    var isVerified: Boolean = false,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
