package com.moewadeul.content.image.application;

import com.moewadeul.common.error.InvalidFieldException;
import com.moewadeul.content.image.domain.AttachableImage;
import com.moewadeul.content.image.domain.AttachableImageRepository;
import com.moewadeul.content.image.domain.ImageKind;
import com.moewadeul.content.image.domain.ImageMessages;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public abstract class ImageAttachmentService<T extends AttachableImage> {

    public static final String FIELD = "imageIds";

    private final ImageKind kind;
    private final AttachableImageRepository<T> imageRepository;
    private final Clock clock;

    protected ImageAttachmentService(ImageKind kind, AttachableImageRepository<T> imageRepository, Clock clock) {
        this.kind = kind;
        this.imageRepository = imageRepository;
        this.clock = clock;
    }

    public void precheck(long memberId, Long parentId, List<Long> imageIds) {
        if (imageIds.isEmpty()) {
            return;
        }
        requireValidShape(imageIds);
        Map<Long, T> images = new HashMap<>();
        imageRepository.findAllById(imageIds).forEach(image -> images.put(image.getId(), image));
        for (Long imageId : imageIds) {
            requireAttachable(images.get(imageId), memberId, parentId);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean replace(long memberId, long parentId, List<Long> imageIds) {
        List<Long> currentIds = imageRepository.findIdsByParentId(parentId);
        if (currentIds.isEmpty() && imageIds.isEmpty()) {
            return false;
        }
        Set<Long> lockIds = new LinkedHashSet<>(imageIds);
        lockIds.addAll(currentIds);
        Map<Long, T> locked = lock(lockIds);
        List<T> next = new ArrayList<>();
        for (Long imageId : imageIds) {
            next.add(requireAttachable(locked.get(imageId), memberId, parentId));
        }
        for (Long currentId : currentIds) {
            if (!imageIds.contains(currentId)) {
                locked.get(currentId).detach();
            }
        }
        for (int order = 0; order < next.size(); order++) {
            next.get(order).attachTo(parentId, order);
        }
        return !currentIds.equals(imageIds);
    }

    private void requireValidShape(List<Long> imageIds) {
        ImageMessages messages = kind.messages();
        if (imageIds.size() > kind.maxPerParent()) {
            throw invalid(messages.tooMany(kind.maxPerParent()));
        }
        if (imageIds.stream().anyMatch(Objects::isNull)) {
            throw invalid(messages.unusable());
        }
        if (new HashSet<>(imageIds).size() != imageIds.size()) {
            throw invalid(messages.duplicated());
        }
    }

    private T requireAttachable(T image, long memberId, Long parentId) {
        boolean attachable =
                image != null && image.isUploadedBy(memberId) && image.isAttachableTo(parentId, clock.instant());
        if (!attachable) {
            throw unusable();
        }
        return image;
    }

    private Map<Long, T> lock(Collection<Long> ids) {
        Map<Long, T> locked = new HashMap<>();
        imageRepository.findAllByIdForUpdate(ids).forEach(image -> locked.put(image.getId(), image));
        return locked;
    }

    private InvalidFieldException unusable() {
        return invalid(kind.messages().unusable());
    }

    private static InvalidFieldException invalid(String reason) {
        return new InvalidFieldException(FIELD, reason);
    }
}
