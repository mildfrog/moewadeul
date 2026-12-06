-- 붙이기 요청이 저장소에 이미지마다 HEAD를 보내지 않도록, 업로드가 끝났다는 확인을 업로드 시점에 한 번 하고 행에 남긴다.
-- 한 번이라도 붙은 이미지는 붙일 때 저장소 확인을 마쳤으므로 확인된 것으로 옮긴다.
ALTER TABLE community_image ADD COLUMN upload_confirmed BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE review_image ADD COLUMN upload_confirmed BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE memory_image ADD COLUMN upload_confirmed BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE community_image SET upload_confirmed = TRUE WHERE ever_attached;
UPDATE review_image SET upload_confirmed = TRUE WHERE ever_attached;
UPDATE memory_image SET upload_confirmed = TRUE WHERE ever_attached;
