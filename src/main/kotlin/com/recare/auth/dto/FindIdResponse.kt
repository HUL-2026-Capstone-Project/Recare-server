package com.recare.auth.dto

import java.time.LocalDate

data class FindIdResponse(
    val accounts: List<Account>
) {
    data class Account(
        /** 일부를 가린 아이디. 전체 아이디는 내려주지 않는다. */
        val maskedLoginId: String,
        val joinedAt: LocalDate
    )
}
