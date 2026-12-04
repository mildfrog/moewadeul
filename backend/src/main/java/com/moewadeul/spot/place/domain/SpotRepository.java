package com.moewadeul.spot.place.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface SpotRepository extends Repository<Spot, Long> {

    Spot save(Spot spot);

    Optional<Spot> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Spot s WHERE s.id = :id")
    Optional<Spot> findByIdForUpdate(@Param("id") long id);

    // 커밋 직전에 Hibernate가 version을 조건으로 건 UPDATE로 번호를 올린다. UPDATE는 커밋된 최신 행을 보므로, REPEATABLE READ에서도
    // 읽은 뒤 커밋된 다른 쓰기를 알아차린다.
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("SELECT s FROM Spot s WHERE s.id = :id")
    Optional<Spot> findByIdForVersionIncrement(@Param("id") long id);
}
