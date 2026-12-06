-- TS-046과 같은 모양의 글·댓글: 글 200,000(86% 활성), 댓글 548,915. 가장 최근 활성 글 다섯 개(첫 쪽)에 댓글 5,000개씩.
-- 장소 100만·회원 2,001명 첫 단계 시드(seed/seed.sh base) 위에 넣는다. 글이 없는 DB에만 넣는다(seed.sh가 확인한다).
SET SESSION cte_max_recursion_depth = 1000000;
SET foreign_key_checks = 0;
INSERT INTO community_post (member_id, title, content, spot_id, status, created_at, updated_at, view_count, like_count)
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 200000)
SELECT 1 + (i * 7919) % 2000,
       CONCAT('시드 글 ', i),
       REPEAT('야영지 후기와 길 안내 본문입니다. ', 8),
       IF(i % 10 = 0, 1 + (i * 104729) % 1000000, NULL),
       CASE WHEN i % 100 < 86 THEN 'ACTIVE' WHEN i % 100 < 93 THEN 'DELETED' WHEN i % 100 < 97 THEN 'HIDDEN' ELSE 'PENDING_REVIEW' END,
       TIMESTAMP('2025-01-01') + INTERVAL i MINUTE, TIMESTAMP('2025-01-01') + INTERVAL i MINUTE,
       i % 300, IF(i % 37 = 0, 5 + i % 20, i % 5)
FROM n;
CREATE TEMPORARY TABLE hot AS
SELECT ROW_NUMBER() OVER (ORDER BY id DESC) - 1 AS k, id FROM community_post WHERE status = 'ACTIVE' ORDER BY id DESC LIMIT 5;
INSERT INTO community_comment (post_id, member_id, parent_id, reply_to_comment_id, content, status, created_at, updated_at)
WITH RECURSIVE n(i) AS (SELECT 0 UNION ALL SELECT i + 1 FROM n WHERE i < 24999)
SELECT h.id, 1 + (i * 6007) % 2000, NULL, NULL, '댓글 본문입니다.', IF(i % 20 = 0, 'DELETED', 'ACTIVE'),
       TIMESTAMP('2025-06-01') + INTERVAL i SECOND, TIMESTAMP('2025-06-01') + INTERVAL i SECOND
FROM n JOIN hot h ON h.k = n.i % 5;
INSERT INTO community_comment (post_id, member_id, parent_id, reply_to_comment_id, content, status, created_at, updated_at)
WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 523915)
SELECT (SELECT MIN(id) FROM community_post) + (i * 48271) % 200000,
       1 + (i * 6007) % 2000, NULL, NULL, '댓글 본문입니다.',
       IF(i % 20 = 0, 'DELETED', 'ACTIVE'),
       TIMESTAMP('2025-07-01') + INTERVAL i SECOND, TIMESTAMP('2025-07-01') + INTERVAL i SECOND
FROM n;
SET foreign_key_checks = 1;
ANALYZE TABLE community_post, community_comment;
SELECT COUNT(*) posts, SUM(status = 'ACTIVE') active FROM community_post;
SELECT COUNT(*) comments FROM community_comment;
SELECT p.id, (SELECT COUNT(*) FROM community_comment c WHERE c.post_id = p.id) comments
FROM (SELECT id FROM community_post WHERE status = 'ACTIVE' ORDER BY id DESC LIMIT 20) p ORDER BY p.id DESC;
