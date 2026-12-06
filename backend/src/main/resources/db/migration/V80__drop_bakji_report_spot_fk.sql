-- 신고 행을 넣으면 InnoDB가 외래 키를 확인하려고 장소 행에 공유 잠금을 건다. 재판정·동기화 배치가 장소 행을 잡고 있으면 신고가
-- 그 잠금을 기다리다 실패하므로 외래 키를 지운다. 장소 행은 지우지 않고 신고 저장 전에 활성 박지인지 읽어 확인하므로 이 키가 막던 일은 없다.
-- spot_id로 거르는 조회는 uk_bakji_report_spot_id_reporter_id가 받으므로 인덱스는 그대로 둔다.
ALTER TABLE bakji_report DROP FOREIGN KEY fk_bakji_report_spot;
