package com.recare.auth.dto

/** 비밀번호 규칙: 8자 이상, 영문·숫자·특수문자 각 1자 이상. 가입/변경/재설정에서 공통으로 쓴다. */
object PasswordPolicy {
    const val REGEX = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$"
    const val MESSAGE = "비밀번호는 8자 이상이며 영문, 숫자, 특수문자를 각각 포함해야 합니다."
}
