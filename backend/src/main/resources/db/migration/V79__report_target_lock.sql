-- 같은 대상의 신고가 줄을 서는 행이다. 신고 트랜잭션은 첫 문장으로 이 행을 INSERT … ON DUPLICATE KEY UPDATE로 잠근다.
-- 대상 행(장소·글·댓글·기록)을 잠그면 신고와 상관없는 쓰기(재판정 배치, 작성자 수정)와 부딪혀 신고가 잠금 대기 끝에 실패해서 따로 둔다.
-- 개수는 담지 않는다. 미검토 신고 수는 신고 표에서 센다. 잠근 뒤에야 스냅샷이 만들어지므로 앞서 커밋된 신고를 모두 센다.
-- target_type이 가리키는 표가 대상마다 달라 외래 키를 두지 않는다. 대상이 사라져도 행은 줄 서기에만 쓰이므로 남겨 둔다.
CREATE TABLE report_target_lock (
    target_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    PRIMARY KEY (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
