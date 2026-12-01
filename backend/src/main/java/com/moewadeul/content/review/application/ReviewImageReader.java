package com.moewadeul.content.review.application;

import com.moewadeul.common.image.application.ImageView;
import com.moewadeul.common.storage.ImageStorage;
import com.moewadeul.content.review.infrastructure.ReviewImageMapper;
import com.moewadeul.content.review.infrastructure.ReviewImageRow;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ReviewImageReader {

    private final ReviewImageMapper reviewImageMapper;
    private final ImageStorage imageStorage;

    Map<Long, List<ImageView>> readByReviewIds(Collection<Long> reviewIds) {
        Map<Long, List<ImageView>> imagesByReview = new HashMap<>();
        if (reviewIds.isEmpty()) {
            return imagesByReview;
        }
        for (ReviewImageRow row : reviewImageMapper.selectByReviewIds(reviewIds)) {
            imagesByReview
                    .computeIfAbsent(row.reviewId(), id -> new ArrayList<>())
                    .add(new ImageView(row.imageId(), imageStorage.presignView(row.thumbnailKey())));
        }
        return imagesByReview;
    }
}
