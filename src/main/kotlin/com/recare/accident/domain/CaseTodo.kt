package com.recare.accident.domain

import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity
@Table(name = "case_todos")
class CaseTodo(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    val accidentCase: AccidentCase,

    @Column(nullable = false, length = 150)
    var title: String = "",

    @Column(length = 255)
    var description: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var priority: TodoPriority = TodoPriority.MEDIUM,

    var dueDate: LocalDate? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: TodoStatus = TodoStatus.TODO,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_document_id")
    var linkedDocument: CaseDocument? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_timeline_id")
    var linkedTimeline: CaseTimeline? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    var updatedAt: LocalDateTime = LocalDateTime.now()
)
