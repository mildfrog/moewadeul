package com.moewadeul.common.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImageStoragePropertiesTest {

    private static final Duration TEN_MINUTES = Duration.ofMinutes(10);

    private static ImageStorageProperties properties(String storage, String bucket, Duration uploadTtl) {
        return new ImageStorageProperties(
                storage,
                bucket,
                "ap-northeast-2",
                uploadTtl,
                Duration.ofHours(1),
                Duration.ofMinutes(30),
                Duration.ofSeconds(2),
                Duration.ofSeconds(5));
    }

    @Test
    @DisplayName("저장소가 fake이면 버킷이 비어 있어도 앱이 시작한다")
    void fakeStorageDoesNotNeedBucket() {
        assertThat(properties("fake", null, TEN_MINUTES).bucket()).isEmpty();
    }

    @Test
    @DisplayName("저장소가 s3인데 버킷이 비었으면 설정 이름을 담은 예외로 시작을 막는다")
    void s3WithoutBucketFails() {
        assertThatThrownBy(() -> properties("s3", " ", TEN_MINUTES))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("moewadeul.image-storage.bucket");
    }

    @Test
    @DisplayName("저장소 값이 fake나 s3가 아니면 예외로 시작을 막는다")
    void unknownStorageFails() {
        assertThatThrownBy(() -> properties("gcs", "bucket", TEN_MINUTES))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("moewadeul.image-storage.storage");
    }

    @Test
    @DisplayName("제한 시간이 0이거나 음수이면 예외로 시작을 막는다")
    void nonPositiveDurationFails() {
        assertThatThrownBy(() -> properties("s3", "bucket", Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("uploadUrlTtl");
        assertThatThrownBy(() -> properties("s3", "bucket", Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("조회 URL 유효 시간과 서명 구간의 합이 S3 한도인 7일을 넘으면 예외로 시작을 막는다")
    void viewUrlValidityBeyondSevenDaysFails() {
        assertThatThrownBy(() -> new ImageStorageProperties(
                        "s3",
                        "bucket",
                        "ap-northeast-2",
                        TEN_MINUTES,
                        Duration.ofDays(7),
                        Duration.ofMinutes(1),
                        Duration.ofSeconds(2),
                        Duration.ofSeconds(5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("viewUrlTtl");
    }
}
