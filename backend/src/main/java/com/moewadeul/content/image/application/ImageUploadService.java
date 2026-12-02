package com.moewadeul.content.image.application;

import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.common.error.RateLimitedException;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.common.storage.ImageStorage.PresignedUpload;
import com.moewadeul.common.transaction.InsideTransaction;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.AttachableImage.Thumbnail;
import com.moewadeul.content.image.domain.AttachableImageRepository;
import com.moewadeul.content.image.domain.ImageKind;
import com.moewadeul.content.image.domain.ImageMessages;
import com.moewadeul.content.image.domain.ImageUpload;
import com.moewadeul.content.image.domain.ThumbnailedImage;
import com.moewadeul.content.image.infrastructure.AttachableImageMapper;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public abstract class ImageUploadService<T extends AttachableImage> {

    private static final String THUMBNAIL_KEY_SUFFIX = "_thumb.jpg";

    private final ImageKind kind;
    private final AttachableImageRepository<T> imageRepository;
    private final AttachableImageMapper imageMapper;
    private final ImageStorage imageStorage;
    private final Clock clock;

    protected ImageUploadService(
            ImageKind kind,
            AttachableImageRepository<T> imageRepository,
            AttachableImageMapper imageMapper,
            ImageStorage imageStorage,
            Clock clock) {
        this.kind = kind;
        this.imageRepository = imageRepository;
        this.imageMapper = imageMapper;
        this.imageStorage = imageStorage;
        this.clock = clock;
    }

    protected abstract T newImage(
            long memberId, String objectKey, String contentType, long sizeBytes, Instant now, Thumbnail thumbnail);

    @Transactional
    public ImageUpload issue(long memberId, ImageUploadCommand command) {
        InsideTransaction.require("회원 행을 잠근 채 세고 저장해야 발급 상한을 지킨다.");
        ImageMessages messages = kind.messages();
        String extension = AttachableImage.extensionOf(command.contentType())
                .orElseThrow(() -> new InvalidFieldException("contentType", messages.unsupportedType()));
        if (!AttachableImage.isAllowedSize(command.sizeBytes())) {
            throw new InvalidFieldException("sizeBytes", messages.sizeOutOfRange(AttachableImage.MAX_SIZE_BYTES));
        }
        if (command.hasThumbnail() && !ThumbnailedImage.isAllowedThumbnailSize(command.thumbnailSizeBytes())) {
            throw new InvalidFieldException("thumbnailSizeBytes", "썸네일 크기는 1바이트 이상 256KB 이하여야 해요.");
        }
        Instant now = clock.instant();
        requireUploadRoom(memberId, now);
        String baseKey = kind.keyPrefix() + "/" + memberId + "/" + UUID.randomUUID();
        String key = baseKey + "." + extension;
        Thumbnail thumbnail = command.hasThumbnail()
                ? new Thumbnail(baseKey + THUMBNAIL_KEY_SUFFIX, command.thumbnailSizeBytes())
                : null;
        T image = imageRepository.saveAndFlush(
                newImage(memberId, key, command.contentType(), command.sizeBytes(), now, thumbnail));
        PresignedUpload upload = imageStorage.presignUpload(key, command.contentType(), command.sizeBytes());
        ImageUpload.ThumbnailUpload thumbnailUpload =
                image.thumbnail().map(this::presignThumbnail).orElse(null);
        return new ImageUpload(image.getId(), upload.url(), upload.headers(), upload.expiresAt(), thumbnailUpload);
    }

    private void requireUploadRoom(long memberId, Instant now) {
        imageMapper.lockMember(memberId);
        int limit = kind.maxUnattachedPerMember();
        List<Instant> createdAts =
                imageMapper.selectUnattachedCreatedAtsAfter(memberId, now.minus(AttachableImage.ATTACHABLE_FOR), limit);
        if (createdAts.size() >= limit) {
            Instant oldestExpiresAt = createdAts.get(0).plus(AttachableImage.ATTACHABLE_FOR);
            throw new RateLimitedException(
                    CommonErrorCode.IMAGE_UPLOAD_LIMITED, Duration.between(now, oldestExpiresAt));
        }
    }

    private ImageUpload.ThumbnailUpload presignThumbnail(Thumbnail thumbnail) {
        PresignedUpload upload = imageStorage.presignUpload(
                thumbnail.objectKey(), ThumbnailedImage.THUMBNAIL_CONTENT_TYPE, thumbnail.sizeBytes());
        return new ImageUpload.ThumbnailUpload(upload.url(), upload.headers(), upload.expiresAt());
    }
}
