package com.moewadeul.content.moderation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.content.memory.application.MemoryImageReader;
import com.moewadeul.content.memory.domain.MemoryStatus;
import com.moewadeul.content.moderation.infrastructure.AdminCommunityMapper;
import com.moewadeul.content.moderation.infrastructure.AdminMemoryMapper;
import com.moewadeul.content.post.application.CommunityImageReader;
import com.moewadeul.content.post.domain.CommunityPostStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AdminContentQueryServiceTest {

    private static final String ADMIN_STATUS_MESSAGE = "status는 PENDING_REVIEW 또는 HIDDEN이어야 해요.";

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "DELETED", "hidden", ""})
    @DisplayName("[F-33] 관리자 기록 목록은 PENDING_REVIEW와 HIDDEN 밖의 status를 INVALID_INPUT으로 거절한다")
    void adminMemoryListRejectsOtherStatus(String status) {
        AdminMemoryQueryService service =
                new AdminMemoryQueryService(mock(AdminMemoryMapper.class), mock(MemoryImageReader.class));

        assertThatThrownBy(() -> service.list(status, 0, 20))
                .satisfies(e -> assertInvalidInput(e, ADMIN_STATUS_MESSAGE));
    }

    @Test
    @DisplayName("[F-33] 관리자 기록 목록은 status를 생략하면 PENDING_REVIEW로 조회한다")
    void adminMemoryListDefaultsToPendingReview() {
        AdminMemoryMapper mapper = mock(AdminMemoryMapper.class);
        AdminMemoryQueryService service = new AdminMemoryQueryService(mapper, mock(MemoryImageReader.class));

        service.list(null, 0, 20);

        verify(mapper).selectMemories(MemoryStatus.PENDING_REVIEW, 0L, 21);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "DELETED", "hidden", ""})
    @DisplayName("관리자 커뮤니티 글과 댓글 목록은 PENDING_REVIEW와 HIDDEN 밖의 status를 INVALID_INPUT으로 거절한다")
    void adminCommunityListsRejectOtherStatus(String status) {
        AdminCommunityQueryService service =
                new AdminCommunityQueryService(mock(AdminCommunityMapper.class), mock(CommunityImageReader.class));

        assertThatThrownBy(() -> service.listPosts(status, 0, 20))
                .satisfies(e -> assertInvalidInput(e, ADMIN_STATUS_MESSAGE));
        assertThatThrownBy(() -> service.listComments(status, 0, 20))
                .satisfies(e -> assertInvalidInput(e, ADMIN_STATUS_MESSAGE));
    }

    @Test
    @DisplayName("관리자 커뮤니티 글 목록은 status를 생략하면 PENDING_REVIEW로 조회한다")
    void adminCommunityPostListDefaultsToPendingReview() {
        AdminCommunityMapper mapper = mock(AdminCommunityMapper.class);

        new AdminCommunityQueryService(mapper, mock(CommunityImageReader.class)).listPosts(null, 0, 20);

        verify(mapper).selectPosts(CommunityPostStatus.PENDING_REVIEW, 0L, 21);
    }

    private static void assertInvalidInput(Throwable thrown, String message) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT);
            assertThat(e.getMessage()).isEqualTo(message);
        });
    }
}
