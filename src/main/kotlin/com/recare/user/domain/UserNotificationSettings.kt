package com.recare.user.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(
    name = "user_notification_settings",
    uniqueConstraints = [UniqueConstraint(name = "uk_notification_settings_user", columnNames = ["user_id"])]
)
class UserNotificationSettings(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    val user: User,

    @Column(name = "push_enabled", nullable = false)
    var pushEnabled: Boolean = true,

    @Column(name = "case_enabled", nullable = false)
    var caseEnabled: Boolean = true,

    @Column(name = "doc_enabled", nullable = false)
    var docEnabled: Boolean = true,

    @Column(name = "pay_enabled", nullable = false)
    var payEnabled: Boolean = true,

    @Column(name = "info_enabled", nullable = false)
    var infoEnabled: Boolean = true,

    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
)
