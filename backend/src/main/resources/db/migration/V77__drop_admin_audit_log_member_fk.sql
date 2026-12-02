-- 감사 로그(admin 모듈)가 회원 표(member 모듈)를 외래 키로 가리키면, 회원 쪽 관리자 기능이 감사 로그를 남기는 코드 의존(member -> admin)과
-- 스키마 의존(admin -> member)이 서로 반대가 된다. 회원은 지우지 않고 익명화하므로 이 외래 키가 막던 일은 없다. 외래 키만 지우고,
-- 관리자 id로 거르는 조회가 쓰는 admin_id 인덱스는 그대로 둔다.
ALTER TABLE admin_audit_log DROP FOREIGN KEY fk_admin_audit_log_admin;
