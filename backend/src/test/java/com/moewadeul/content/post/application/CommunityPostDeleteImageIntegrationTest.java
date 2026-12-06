package com.moewadeul.content.post.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.TestImageStorage;
import com.moewadeul.content.image.application.ImageUploadCommand;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.moderation.application.ContentModerationFixture;
import com.moewadeul.content.post.domain.CommunityImage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;

@IntegrationTest
class CommunityPostDeleteImageIntegrationTest {

    private static final long IMAGE_SIZE = 1000L;

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private CommunityPostCommandService postCommandService;

    @Autowired
    private ContentModerationFixture moderationFixture;

    @Autowired
    private CommunityImageUploadService uploadService;

    @Autowired
    private CommunityImageCleanupService cleanupService;

    @Autowired
    private CommunityImageAttachments attachments;

    @Autowired
    private TestImageStorage storage;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private long authorId;

    @BeforeEach
    void setUp() {
        authorId = memberFixture.save().getId();
    }

    @Test
    @DisplayName("작성자가 이미지가 붙은 글을 지우면 이미지가 글에서 떨어지고, 24시간이 지난 뒤 정리 작업이 지운다")
    void authorDeleteDetachesImagesForCleanup() {
        // given
        List<Long> imageIds = uploadedImages(2);
        long postId = postCommandService.write(authorId, new CommunityPostWriteCommand("제목", "본문", null, imageIds));
        assertThat(attachedImageIds(postId)).containsExactlyElementsOf(imageIds);

        // when
        postCommandService.delete(authorId, postId);

        // then
        assertThat(attachedImageIds(postId)).isEmpty();
        assertThat(unattachedImageIds()).containsExactlyInAnyOrderElementsOf(imageIds);

        clock.advance(AttachableImage.UNATTACHED_RETENTION.plus(Duration.ofSeconds(1)));
        cleanupService.deleteExpiredObjectsThenRows();
        assertThat(unattachedImageIds()).isEmpty();
    }

    @Test
    @DisplayName("이미지 목록 교체를 트랜잭션 밖에서 부르면 거부하고 이미지를 글에 붙이지 않는다")
    void replaceOutsideTransactionIsRejected() {
        // given
        List<Long> imageIds = uploadedImages(1);
        long postId = postCommandService.write(authorId, new CommunityPostWriteCommand("제목", "본문", null, List.of()));

        // when & then
        assertThatThrownBy(() -> attachments.replace(authorId, postId, imageIds))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(attachedImageIds(postId)).isEmpty();
    }

    @Test
    @DisplayName("작성자가 사진을 붙인 글들을 지워 떨어진 이미지가 15장이어도 다음 업로드 URL 발급은 막히지 않는다")
    void detachedImagesDoNotCountTowardUploadLimit() {
        // given
        int perPost = CommunityImage.KIND.maxPerParent();
        int posts = CommunityImage.KIND.maxUnattachedPerMember() / perPost;
        for (int i = 0; i < posts; i++) {
            long postId = postCommandService.write(
                    authorId, new CommunityPostWriteCommand("제목", "본문", null, uploadedImages(perPost)));
            postCommandService.delete(authorId, postId);
        }
        assertThat(unattachedImageIds()).hasSize(CommunityImage.KIND.maxUnattachedPerMember());

        // when & then
        assertThatCode(() -> uploadService.issue(authorId, new ImageUploadCommand("image/jpeg", IMAGE_SIZE, null)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("관리자가 이미지가 붙은 글을 숨겨도 이미지는 글에 붙은 채로 남는다")
    void adminHideKeepsImagesAttached() {
        // given
        List<Long> imageIds = uploadedImages(2);
        long postId = postCommandService.write(authorId, new CommunityPostWriteCommand("제목", "본문", null, imageIds));
        long adminId = memberFixture.save().getId();

        // when
        moderationFixture.hidePost(postId, adminId);

        // then
        assertThat(attachedImageIds(postId)).containsExactlyElementsOf(imageIds);
    }

    private List<Long> attachedImageIds(long postId) {
        return jdbc.queryForList(
                "SELECT id FROM community_image WHERE post_id = ? ORDER BY display_order", Long.class, postId);
    }

    private List<Long> unattachedImageIds() {
        return jdbc.queryForList(
                "SELECT id FROM community_image WHERE member_id = ? AND post_id IS NULL", Long.class, authorId);
    }

    private List<Long> uploadedImages(int count) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long imageId = uploadService
                    .issue(authorId, new ImageUploadCommand("image/jpeg", IMAGE_SIZE, null))
                    .imageId();
            storage.markUploaded(
                    jdbc.queryForObject("SELECT object_key FROM community_image WHERE id = ?", String.class, imageId),
                    IMAGE_SIZE);
            uploadService.confirmUpload(authorId, imageId);
            ids.add(imageId);
        }
        return ids;
    }
}
