package com.recare.accident.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "case_branch_infos")
class CaseBranchInfo(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false, unique = true)
    val accidentCase: AccidentCase,

    @Column(length = 100)
    var originalBranchName: String? = null,

    @Column(length = 100)
    var currentBranchName: String? = null,

    @Column(length = 255)
    var originalBranchDesc: String? = null,

    @Column(length = 255)
    var currentBranchDesc: String? = null,

    @Column(length = 255)
    var note: String? = null,

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
