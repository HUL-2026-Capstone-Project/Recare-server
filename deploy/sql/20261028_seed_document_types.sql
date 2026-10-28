-- Seed the document types currently recommended by DiagnosisService.
-- INSERT IGNORE keeps this safe to rerun when a code has already been added.
INSERT IGNORE INTO document_types (code, name, required_for_stage, simple_description)
VALUES
    ('TEMPORARY_DISABILITY_CLAIM', '휴업급여청구서', 'BENEFIT', '휴업급여를 청구할 때 제출하는 서류입니다.'),
    ('CARE_APPROVAL_INFO', '요양 승인 정보', 'BENEFIT', '산재 요양 승인 여부를 확인할 수 있는 자료입니다.'),
    ('WORK_PERIOD_PROOF', '휴업 기간 확인 자료', 'BENEFIT', '휴업한 기간을 확인할 수 있는 자료입니다.'),
    ('MEDICAL_RECORD', '진료기록', 'TREATMENT', '병원 진료 내용과 치료 경과를 확인할 수 있는 기록입니다.'),
    ('MEDICAL_CERTIFICATE', '진단서', 'APPLICATION', '진단명과 부상 또는 질병 상태를 확인하는 서류입니다.'),
    ('EXAMINATION_RESULT', '검사자료', 'TREATMENT', '진단 및 치료와 관련된 검사 결과 자료입니다.'),
    ('CARE_BENEFIT_APPLICATION', '요양급여신청서', 'APPLICATION', '산재 요양급여를 신청할 때 작성하는 서류입니다.'),
    ('ACCIDENT_CIRCUMSTANCE', '사고 경위 자료', 'APPLICATION', '사고 또는 사건이 발생한 경위를 설명하는 자료입니다.'),
    ('JOB_DUTY_EVIDENCE', '업무 내용 자료', 'REVIEW', '업무 내용과 업무상 관련성을 확인할 수 있는 자료입니다.'),
    ('WORK_EXPOSURE_HISTORY', '반복작업 또는 노출 이력', 'REVIEW', '반복 작업이나 유해 요인 노출 이력을 확인할 수 있는 자료입니다.'),
    ('COUNSELING_RECORD', '상담기록', 'TREATMENT', '상담 및 치료 경과를 확인할 수 있는 기록입니다.'),
    ('RELATED_MATERIAL', '사고 또는 질병 관련 자료', 'DOCUMENT_PREP', '사고 또는 질병과 관련된 참고 자료입니다.');
