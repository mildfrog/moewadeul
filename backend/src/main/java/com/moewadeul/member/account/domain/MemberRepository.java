package com.moewadeul.member.account.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends Repository<Member, Long> {

    Member save(Member member);

    Optional<Member> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") long id);

    Optional<Member> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT COUNT(m) > 0 FROM Member m WHERE m.nickname = :#{#nickname.value()}")
    boolean existsByNickname(@Param("nickname") Nickname nickname);

    @Query("SELECT COUNT(m) > 0 FROM Member m WHERE m.nickname = :#{#nickname.value()} AND m.id <> :id")
    boolean existsByNicknameAndIdNot(@Param("nickname") Nickname nickname, @Param("id") Long id);

    void flush();
}
