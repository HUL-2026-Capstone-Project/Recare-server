package com.recare.auth.dto

import com.recare.common.PhoneNumber
import com.recare.user.dto.TermsAgreementRequest
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class SignUpRequest(
    @field:NotBlank
    val name: String,

    @field:NotBlank
    @field:Pattern(
        regexp = "^[a-zA-Z0-9_]{4,20}$",
        message = "아이디는 영문, 숫자, 밑줄 조합 4~20자여야 합니다."
    )
    val loginId: String,

    @field:NotBlank
    @field:Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    val password: String,

    /** 주민등록번호 앞 6자리 (YYMMDD) */
    @field:NotBlank
    @field:Pattern(regexp = "^\\d{6}$", message = "주민등록번호 앞 6자리를 입력해주세요.")
    val residentFront: String,

    /** 주민등록번호 뒷자리 첫 1자리. 출생연도 세기와 성별 판별에만 쓰고 저장하지 않는다. */
    @field:NotBlank
    @field:Pattern(regexp = "^[0-9]$", message = "주민등록번호 뒷자리 첫 자리를 입력해주세요.")
    val residentGenderDigit: String,

    @field:NotBlank
    @field:Pattern(regexp = "^(SKT|KT|LGU|MVNO)$", message = "통신사를 선택해주세요.")
    val carrier: String,

    @field:NotBlank
    @field:Pattern(regexp = PhoneNumber.PATTERN, message = PhoneNumber.MESSAGE)
    val phone: String,

    @field:NotBlank
    val address: String,

    val email: String? = null,

    /**
     * 동의한 약관 목록. 필수 약관(SERVICE, PRIVACY)이 빠지면 가입되지 않는다.
     * 선택 약관(MARKETING)은 동의한 경우에만 넣는다.
     */
    @field:Valid
    val termsAgreements: List<TermsAgreementRequest> = emptyList()
)
