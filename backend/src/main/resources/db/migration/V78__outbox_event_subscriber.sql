-- 사건 하나를 구독한 모듈마다 행을 하나씩 둔다. 행마다 재시도 상태(status, attempt_count, locked_until)가 따로라서
-- 한 모듈의 정리가 실패해 다시 시도돼도 다른 모듈의 정리나 알림은 다시 실행되지 않는다.
-- subscriber는 처리기가 놓인 모듈 이름이고, 발행기는 (event_type, subscriber)로 처리기를 찾는다.
-- lane은 기록할 때 구독 처리기의 줄로 정한다. 한 사건을 메일 처리기와 일반 처리기가 함께 받으면 event_type으로는 줄을 가를 수 없다.
--
-- 기본값은 직전 버전으로 되돌렸을 때를 위한 것이다. 옛 코드는 두 열을 모르고 INSERT하므로 기본값이 없으면 이벤트를 기록하는 모든 쓰기가 실패한다.
ALTER TABLE outbox_event
    ADD COLUMN subscriber VARCHAR(30) NOT NULL DEFAULT '' AFTER aggregate_id,
    ADD COLUMN lane VARCHAR(10) NOT NULL DEFAULT 'DEFAULT' AFTER subscriber;

-- 지금까지의 행은 이미 소비자 하나당 행 하나였다. 그래서 이름만 사건 이름으로 바꾸고 구독 모듈을 채우면
-- 남은 시도 횟수와 다음 재시도 시각이 그대로 이어진다.
-- MySQL은 SET 절을 왼쪽부터 평가하고 앞에서 바꾼 값을 뒤에서 읽는다. 옛 이름으로 subscriber와 lane을 먼저 정하고 event_type을 마지막에 바꾼다.
-- PUBLISHED 행은 다시 처리하지 않고 보존 기간이 지나면 지워지므로 손대지 않는다.
-- 목록에 없는 이름은 subscriber가 빈 문자열로 남아, 지금처럼 처리기를 찾지 못해 실패로 끝난다.
-- subscriber = '' 조건이 있어 다시 돌려도 이미 옮긴 행은 건드리지 않는다. 직전 버전으로 되돌렸다가 다시 올리면
-- 그동안 옛 코드가 쓴 행만 이 UPDATE를 한 번 더 돌려 옮길 수 있다.
UPDATE outbox_event
SET subscriber = CASE
        WHEN event_type IN ('SANCTION_BASECAMP_CLEANUP', 'WITHDRAWAL_BASECAMP_CLEANUP') THEN 'basecamp'
        WHEN event_type IN ('SANCTION_PROGRAM_CLEANUP', 'WITHDRAWAL_PROGRAM_CLEANUP') THEN 'program'
        WHEN event_type = 'WITHDRAWAL_MEMORY_CLEANUP' THEN 'content'
        WHEN event_type IN ('MEMBER_SESSION_CLEANUP', 'PASSWORD_RESET_REQUESTED', 'EMAIL_VERIFICATION_REQUESTED')
            THEN 'member'
        WHEN event_type IN (
                'BASECAMP_APPLIED', 'BASECAMP_APPROVED', 'BASECAMP_REJECTED', 'BASECAMP_KICKED',
                'BASECAMP_MEMBER_CHANGED', 'BASECAMP_CONFIRMED', 'BASECAMP_CANCELED', 'BASECAMP_COMPLETED',
                'PROGRAM_APPLICATION_CONFIRMED', 'PROGRAM_APPLICATION_CANCELED', 'PROGRAM_APPLICATION_EXPIRED',
                'PROGRAM_SEAT_RELEASED', 'MEMBER_REPORT_RESOLVED', 'SANCTION_CONFIRMED')
            THEN 'notification'
        ELSE ''
    END,
    lane = CASE
        WHEN event_type IN ('PASSWORD_RESET_REQUESTED', 'EMAIL_VERIFICATION_REQUESTED') THEN 'MAIL'
        ELSE 'DEFAULT'
    END,
    event_type = CASE
        WHEN event_type IN ('SANCTION_BASECAMP_CLEANUP', 'SANCTION_PROGRAM_CLEANUP') THEN 'SUSPENSION_CONFIRMED'
        WHEN event_type IN ('WITHDRAWAL_BASECAMP_CLEANUP', 'WITHDRAWAL_PROGRAM_CLEANUP', 'WITHDRAWAL_MEMORY_CLEANUP')
            THEN 'MEMBER_WITHDRAWN'
        ELSE event_type
    END
WHERE status IN ('PENDING', 'FAILED')
  AND subscriber = '';

-- 발행기는 줄마다 PENDING 행을 id 순서로 집는다. (status, lane, id)면 두 등호 조건 뒤 id 순서로 읽어 정렬이 없고,
-- 일반 줄이 메일 행을 건너뛰며 읽지 않는다. (status, id)는 이 인덱스의 앞부분이 대신하므로 지운다.
-- outbox_event에는 외래 키가 없어 MySQL이 자동으로 만든 인덱스와 겹치지 않는다.
CREATE INDEX idx_outbox_event_status_lane_id ON outbox_event (status, lane, id);
DROP INDEX idx_outbox_event_status_id ON outbox_event;
