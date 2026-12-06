package com.moewadeul.content.image.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.ImageKind;
import com.moewadeul.content.image.domain.ImageMessages;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class ImageTransactionGuardTest {

    private static final ImageKind KIND = new ImageKind("test", ImageMessages.IMAGE, 3);

    @AfterEach
    void clearTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    @DisplayName("업로드 확인을 트랜잭션 안에서 부르면 저장소에 묻기 전에 거부한다")
    void confirmUploadRejectsTransaction() {
        ImageUploadService<AttachableImage> uploads = new ImageUploadService<>(KIND, null, null, null, null, null) {
            @Override
            protected AttachableImage newImage(
                    long memberId,
                    String objectKey,
                    String contentType,
                    long sizeBytes,
                    Instant now,
                    AttachableImage.Thumbnail thumbnail) {
                throw new UnsupportedOperationException();
            }
        };
        TransactionSynchronizationManager.setActualTransactionActive(true);

        assertThatThrownBy(() -> uploads.confirmUpload(1L, 3L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("트랜잭션 밖에서 불러야 합니다.");
    }

    @Test
    @DisplayName("정리 작업을 트랜잭션 안에서 부르면 행을 지우기 전에 거부한다")
    void cleanupRejectsTransaction() {
        ImageCleanupService cleanup = new ImageCleanupService(KIND, null, null, null) {};
        TransactionSynchronizationManager.setActualTransactionActive(true);

        assertThatThrownBy(cleanup::deleteExpiredObjectsThenRows)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("트랜잭션 밖에서 불러야 합니다.");
    }
}
