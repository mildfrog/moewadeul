package com.moewadeul.content.post.domain;

import com.moewadeul.content.image.domain.AttachableImageRepository;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CommunityImageRepository
        extends Repository<CommunityImage, Long>, AttachableImageRepository<CommunityImage> {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM CommunityImage i WHERE i.id IN :ids ORDER BY i.id")
    List<CommunityImage> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    @Override
    @Query("SELECT i.id FROM CommunityImage i WHERE i.parentId = :postId ORDER BY i.displayOrder")
    List<Long> findIdsByParentId(@Param("postId") long postId);
}
