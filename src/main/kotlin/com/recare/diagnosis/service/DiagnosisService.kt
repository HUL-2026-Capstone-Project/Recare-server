package com.recare.diagnosis.service

import com.recare.diagnosis.domain.DiagnosisAnswer
import com.recare.diagnosis.domain.DiagnosisSession
import com.recare.diagnosis.dto.CreateDiagnosisSessionRequest
import com.recare.diagnosis.dto.DiagnosisAnswerRequest
import com.recare.diagnosis.dto.DiagnosisAnswerResponse
import com.recare.diagnosis.dto.DiagnosisResultResponse
import com.recare.diagnosis.dto.DiagnosisSessionResponse
import com.recare.diagnosis.repository.DiagnosisAnswerRepository
import com.recare.diagnosis.repository.DiagnosisSessionRepository
import com.recare.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class DiagnosisService(
    private val diagnosisSessionRepository: DiagnosisSessionRepository,
    private val diagnosisAnswerRepository: DiagnosisAnswerRepository,
    private val userRepository: UserRepository
) {

    @Transactional
    fun createSession(
        userId: Long,
        request: CreateDiagnosisSessionRequest
    ): DiagnosisSessionResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { IllegalArgumentException("사용자를 찾을 수 없습니다.") }

        val session = DiagnosisSession(
            user = user,
            status = "IN_PROGRESS",
            entryPoint = request.entryPoint,
            purposeType = request.purposeType
        )

        val savedSession = diagnosisSessionRepository.save(session)

        return DiagnosisSessionResponse.from(savedSession)
    }

    @Transactional(readOnly = true)
    fun getSession(
        userId: Long,
        sessionId: Long
    ): DiagnosisSessionResponse {
        val session = getSessionOwnedByUser(userId, sessionId)

        return DiagnosisSessionResponse.from(session)
    }

    @Transactional(readOnly = true)
    fun getAnswers(
        userId: Long,
        sessionId: Long
    ): List<DiagnosisAnswerResponse> {
        getSessionOwnedByUser(userId, sessionId)

        return diagnosisAnswerRepository.findAllBySessionId(sessionId)
            .map { DiagnosisAnswerResponse.from(it) }
    }

    @Transactional
    fun saveAnswer(
        userId: Long,
        sessionId: Long,
        request: DiagnosisAnswerRequest
    ): DiagnosisAnswerResponse {
        val session = getSessionOwnedByUser(userId, sessionId)

        if (session.status != "IN_PROGRESS") {
            throw IllegalArgumentException("진행 중인 진단 세션이 아닙니다.")
        }

        val answer = DiagnosisAnswer(
            session = session,
            questionKey = request.questionKey,
            answerType = request.answerType,
            answerValue = request.answerValue
        )

        session.updatedAt = LocalDateTime.now()

        val savedAnswer = diagnosisAnswerRepository.save(answer)

        return DiagnosisAnswerResponse.from(savedAnswer)
    }

    @Transactional
    fun completeSession(
        userId: Long,
        sessionId: Long
    ): DiagnosisSessionResponse {
        val session = getSessionOwnedByUser(userId, sessionId)

        if (session.status != "IN_PROGRESS") {
            throw IllegalArgumentException("이미 완료된 진단 세션입니다.")
        }

        val answers = diagnosisAnswerRepository.findAllBySessionId(sessionId)

        val result = makeSimpleDiagnosisResult(answers)

        session.status = "COMPLETED"
        session.resultSummary = result.resultSummary
        session.recommendedAction = result.recommendedAction
        session.updatedAt = LocalDateTime.now()

        return DiagnosisSessionResponse.from(session)
    }

    @Transactional(readOnly = true)
    fun getResult(
        userId: Long,
        sessionId: Long
    ): DiagnosisResultResponse {
        val session = getSessionOwnedByUser(userId, sessionId)

        if (session.status == "IN_PROGRESS") {
            throw IllegalArgumentException("아직 완료되지 않은 진단 세션입니다.")
        }

        val answers = diagnosisAnswerRepository.findAllBySessionId(sessionId)

        return makeSimpleDiagnosisResult(answers).copy(
            sessionId = session.id,
            resultSummary = session.resultSummary ?: "진단 결과가 없습니다.",
            recommendedAction = session.recommendedAction ?: "추가 상담이 필요합니다."
        )
    }

    private fun getSessionOwnedByUser(
        userId: Long,
        sessionId: Long
    ): DiagnosisSession {
        return diagnosisSessionRepository.findByIdAndUserId(sessionId, userId)
            ?: throw IllegalArgumentException("진단 세션을 찾을 수 없습니다.")
    }

    private fun makeSimpleDiagnosisResult(
        answers: List<DiagnosisAnswer>
    ): DiagnosisResultResponse {
        val answerMap = answers.associateBy { it.questionKey }

        val purpose = answerMap["PURPOSE"]?.answerValue
        val injuryType = answerMap["INJURY_TYPE"]?.answerValue
        val approved = answerMap["APPROVED"]?.answerValue
        val stoppedWork = answerMap["STOPPED_WORK"]?.answerValue
        val treatmentEnded = answerMap["TREATMENT_ENDED"]?.answerValue

        return when {
            approved == "YES" && stoppedWork == "YES" -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "현재는 휴업급여 검토 단계입니다.",
                    recommendedAction = "휴업급여 청구 준비",
                    requiredDocuments = listOf(
                        "휴업급여청구서",
                        "요양 승인 정보",
                        "휴업 기간 확인 자료"
                    ),
                    nextActions = listOf(
                        "휴업급여 계산하기",
                        "내 사건 대시보드로 이동"
                    )
                )
            }

            treatmentEnded == "YES" -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "치료 종료 후 추가 절차 검토가 필요합니다.",
                    recommendedAction = "재요양·추가상병·장해급여 여부 확인",
                    requiredDocuments = listOf(
                        "의료기록지",
                        "진단서",
                        "검사자료"
                    ),
                    nextActions = listOf(
                        "추가 절차 확인하기",
                        "챗봇으로 상세 질문하기"
                    )
                )
            }

            purpose == "일하다 다쳤어요" || injuryType == "TRAUMA" -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "현재는 요양급여 신청 검토 단계입니다.",
                    recommendedAction = "요양급여 신청 준비",
                    requiredDocuments = listOf(
                        "요양급여신청서",
                        "병원 진료기록",
                        "사고경위 자료"
                    ),
                    nextActions = listOf(
                        "내 사건 만들기",
                        "산재 지정병원 찾기"
                    )
                )
            }

            injuryType == "OCCUPATIONAL_DISEASE" -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "업무상 질병 여부 검토가 필요합니다.",
                    recommendedAction = "업무 관련성 자료 준비",
                    requiredDocuments = listOf(
                        "진단서",
                        "업무 내용 자료",
                        "반복작업 또는 노출 이력"
                    ),
                    nextActions = listOf(
                        "필요 서류 확인하기",
                        "챗봇으로 추가 질문하기"
                    )
                )
            }

            injuryType == "MENTAL" -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "정신적 피해는 사건 경위와 진료기록 정리가 중요합니다.",
                    recommendedAction = "정신건강의학과 진료기록 및 사건자료 준비",
                    requiredDocuments = listOf(
                        "진료기록",
                        "상담기록",
                        "사건 경위 자료"
                    ),
                    nextActions = listOf(
                        "자료 정리하기",
                        "전문가 상담 검토"
                    )
                )
            }

            else -> {
                DiagnosisResultResponse(
                    sessionId = 0,
                    resultSummary = "입력된 정보만으로는 추가 확인이 필요합니다.",
                    recommendedAction = "기본 정보 추가 입력",
                    requiredDocuments = listOf(
                        "진단서",
                        "사고 또는 질병 관련 자료"
                    ),
                    nextActions = listOf(
                        "추가 질문 진행하기",
                        "챗봇으로 질문하기"
                    )
                )
            }
        }
    }
}