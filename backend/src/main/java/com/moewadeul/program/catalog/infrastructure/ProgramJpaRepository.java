package com.moewadeul.program.catalog.infrastructure;

import com.moewadeul.program.catalog.domain.Program;
import com.moewadeul.program.catalog.domain.ProgramRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProgramJpaRepository extends JpaRepository<Program, Long>, ProgramRepository {

    @Override
    Program saveAndFlush(Program program);

    @Override
    Optional<Program> findById(Long id);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Program p where p.id = :id")
    Optional<Program> findByIdForUpdate(@Param("id") Long id);

    @Override
    @Query(nativeQuery = true, value = "SELECT id FROM program WHERE id = :id FOR SHARE")
    Optional<Long> lockForShare(@Param("id") long id);
}
