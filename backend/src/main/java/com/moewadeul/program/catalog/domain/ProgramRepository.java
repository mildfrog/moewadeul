package com.moewadeul.program.catalog.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface ProgramRepository extends Repository<Program, Long> {

    Program saveAndFlush(Program program);

    Optional<Program> findById(Long id);

    // InnoDB REPEATABLE READ는 첫 일반 SELECT에서 스냅샷을 잡는다. 이 잠금 읽기가 트랜잭션의 첫 쿼리여야 뒤의 조회가 앞서 커밋된 행을 본다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Program p where p.id = :id")
    Optional<Program> findByIdForUpdate(@Param("id") Long id);

    @Query(nativeQuery = true, value = "SELECT id FROM program WHERE id = :id FOR SHARE")
    Optional<Long> lockForShare(@Param("id") long id);
}
