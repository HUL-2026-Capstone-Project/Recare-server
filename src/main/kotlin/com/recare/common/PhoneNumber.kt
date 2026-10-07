package com.recare.common

/**
 * 휴대폰 번호 표기를 하나로 맞춘다.
 *
 * 하이픈 유무에 따라 "010-1111-2222" 와 "01011112222" 가 서로 다른 값으로 저장되면
 * 같은 사람이 아이디 찾기나 비밀번호 재설정에서 계정을 못 찾게 된다.
 * 입력은 양쪽 다 받고, 저장과 조회는 숫자만 남긴 형태로 통일한다.
 */
object PhoneNumber {

    /** 입력 허용 형식. 하이픈은 있어도 되고 없어도 된다. */
    const val PATTERN = "^01[0-9]-?[0-9]{3,4}-?[0-9]{4}$"
    const val MESSAGE = "휴대폰 번호 형식이 올바르지 않습니다. 예: 01012345678"

    /** 숫자만 남긴다. */
    fun normalize(raw: String): String = raw.filter(Char::isDigit)
}
