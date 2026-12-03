package com.moewadeul.content.memory.domain;

import com.moewadeul.content.image.domain.AttachableImageRepository;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MemoryImageRepository extends Repository<MemoryImage, Long>, AttachableImageRepository<MemoryImage> {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM MemoryImage i WHERE i.id IN :ids ORDER BY i.id")
    List<MemoryImage> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    @Override
    @Query("SELECT i.id FROM MemoryImage i WHERE i.parentId = :memoryId ORDER BY i.displayOrder")
    List<Long> findIdsByParentId(@Param("memoryId") long memoryId);
}
