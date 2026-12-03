package com.moewadeul.content.review.domain;

import com.moewadeul.content.image.domain.AttachableImageRepository;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ReviewImageRepository extends Repository<ReviewImage, Long>, AttachableImageRepository<ReviewImage> {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM ReviewImage i WHERE i.id IN :ids ORDER BY i.id")
    List<ReviewImage> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    @Override
    @Query("SELECT i.id FROM ReviewImage i WHERE i.parentId = :reviewId ORDER BY i.displayOrder")
    List<Long> findIdsByParentId(@Param("reviewId") long reviewId);
}
