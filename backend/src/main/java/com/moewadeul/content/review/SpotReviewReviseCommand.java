package com.moewadeul.content.review;

import java.util.List;

record SpotReviewReviseCommand(int rating, String content, List<Long> imageIds) {

    public SpotReviewReviseCommand(int rating, String content) {
        this(rating, content, null);
    }
}
